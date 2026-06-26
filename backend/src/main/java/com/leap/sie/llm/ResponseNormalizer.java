package com.leap.sdi.llm;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Defensive normalizer applied to the gateway's {@code choices[0].message.content} BEFORE parsing.
 *
 * <p>The Qwen/vLLM gateway, when {@code response_format:json_object} is sent, returns clean JSON.
 * But reasoning models can still leak chain-of-thought — text, then a closing {@code </think>}
 * (often with NO opening {@code <think>}), then the real answer. This normalizer guarantees
 * downstream parsing always sees only the final answer regardless of leak shape:
 *
 * <ol>
 *   <li>If {@code </think>} is present, keep ONLY the substring AFTER the LAST {@code </think>}.</li>
 *   <li>Strip any remaining paired {@code <think>...</think>} blocks (DOTALL).</li>
 *   <li>Strip ```` ```json ```` / ```` ``` ```` code fences.</li>
 *   <li>Trim.</li>
 *   <li>For JSON ops, extract the outermost object (first {@code {} … matching last {@code }}).</li>
 * </ol>
 */
@Component
public class ResponseNormalizer {

    private static final String CLOSE_THINK = "</think>";
    private static final Pattern PAIRED_THINK =
            Pattern.compile("<think>.*?</think>", Pattern.DOTALL);
    // ```json ... ``` or ``` ... ``` fences — strip the fence markers, keep the inner content.
    private static final Pattern FENCE_OPEN = Pattern.compile("(?s)^\\s*```(?:json)?\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern FENCE_CLOSE = Pattern.compile("(?s)\\s*```\\s*$");

    /**
     * Normalize for a JSON op: strip reasoning + fences, then extract the outermost {@code {...}}.
     * Always returns only the final JSON object text for downstream Jackson parsing.
     */
    public String normalizeJson(String raw) {
        String cleaned = stripReasoningAndFences(raw);
        return extractOutermostObject(cleaned);
    }

    /** Strip reasoning leak and code fences; trim. Public for non-JSON / diagnostic use. */
    public String stripReasoningAndFences(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw;
        // (a) Keep only what follows the LAST </think> (handles the no-opening-tag leak shape).
        int lastClose = s.lastIndexOf(CLOSE_THINK);
        if (lastClose >= 0) {
            s = s.substring(lastClose + CLOSE_THINK.length());
        }
        // (b) Strip any remaining well-formed <think>...</think> pairs.
        s = PAIRED_THINK.matcher(s).replaceAll("");
        // (c) Strip surrounding ```json / ``` fences.
        s = FENCE_OPEN.matcher(s).replaceFirst("");
        s = FENCE_CLOSE.matcher(s).replaceFirst("");
        // (d) Trim.
        return s.trim();
    }

    /**
     * Extract the outermost JSON object: substring from the first {@code &#123;} to the matching
     * last {@code &#125;}. If no braces are present, returns the input unchanged (let the parser
     * surface a clear error).
     */
    private String extractOutermostObject(String s) {
        int first = s.indexOf('{');
        int last = s.lastIndexOf('}');
        if (first >= 0 && last > first) {
            return s.substring(first, last + 1);
        }
        return s;
    }
}
