package com.leap.sdi.llm;

import com.leap.sdi.config.AiGatewayConfig;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.engine.DeterministicDecision;
import com.leap.sdi.dto.engine.SignalContribution;
import com.leap.sdi.dto.llm.AdvisorTurnResult;
import com.leap.sdi.dto.llm.AiBrief;
import com.leap.sdi.dto.llm.DecisionReasoning;
import com.leap.sdi.common.enums.BlockerType;
import com.leap.sdi.common.enums.Channel;
import com.leap.sdi.common.enums.Owner;
import com.leap.sdi.common.enums.ReadinessBand;
import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.LlmInteraction;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.University;
import com.leap.sdi.repository.LlmInteractionRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * LIVE probe (tag {@code probe}) for ALL THREE ops against the real AI Gateway. Builds the REAL
 * prompt via {@link PromptBuilder} and calls {@link AiGatewayService}; asserts each normalized
 * response deserializes into its record (AdvisorTurnResult / DecisionReasoning / AiBrief).
 *
 * <p>Excluded from the normal {@code ./mvnw test} run (surefire {@code excludedGroups=probe}); run
 * with {@code ./mvnw test -Dtest=AiGatewayLiveProbeTest -Dgroups=probe}. Does NOT start a web
 * server (webEnvironment=NONE) and loads only the transport beans (no JPA/DB, no DataSeeder) — the
 * {@code LlmInteractionRepository} is stubbed. Gateway config is read from the {@code AI_*} env vars.
 */
@Tag("probe")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@TestPropertySource(properties = {
        "ai.gateway.base-url=${AI_BASE_URL:}",
        "ai.gateway.api-key=${AI_API_KEY:}",
        "ai.gateway.model=${AI_MODEL:}",
        "ai.gateway.temperature=0",
        "ai.gateway.max-tokens=4096",
        "ai.gateway.timeout-seconds=60",
        "ai.gateway.max-retries=2",
        "ai.gateway.json-mode=true",
        "ai.gateway.disable-reasoning=false"
})
class AiGatewayLiveProbeTest {

    /**
     * Minimal context: Jackson autoconfig (provides the {@code ObjectMapper} PromptBuilder needs) +
     * the project JacksonConfig + the transport beans + a mock repo. No JPA / no web / no seeder.
     */
    @SpringBootConfiguration
    @Import({
            org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration.class,
            com.leap.sdi.config.JacksonConfig.class,
            AiGatewayConfig.class, PromptBuilder.class, ResponseNormalizer.class, AiGatewayService.class
    })
    static class ProbeContext {
        @Bean
        LlmInteractionRepository llmInteractionRepository() {
            // No DB in the probe — a mock accepts saves. Logging must never break the call.
            LlmInteractionRepository repo = org.mockito.Mockito.mock(LlmInteractionRepository.class);
            org.mockito.Mockito.when(repo.save(org.mockito.ArgumentMatchers.any()))
                    .thenAnswer(inv -> inv.getArgument(0));
            return repo;
        }
    }

    @Autowired
    AiGateway gateway;

    @Test
    void allThreeOpsDeserializeIntoTheirRecords() {
        Assertions.assertTrue(gateway.isAvailable(),
                "AI Gateway must be configured (AI_BASE_URL + AI_API_KEY + AI_MODEL) for the live probe.");

        // ---------- OP 1: advisorTurn ----------
        List<ChatMessage> history = List.of(
                msg("USER", "Hi, I'm exploring a Masters in Computer Science abroad."),
                msg("ASSISTANT", "Great! Tell me about your budget and which countries interest you."));
        List<University> context = List.of(
                uni("University of Toronto", "Canada", "Toronto", 21, 40.0, "IELTS", 6),
                uni("TU Munich", "Germany", "Munich", 50, 0.0, "IELTS", 6));
        AdvisorTurnResult advisor = gateway.advisorTurn(history, null, context, List.of(),
                "My budget is about 30 LPA and I have an 8.2 CGPA. Which country fits best?");
        System.out.println("\n=== PROBE 1/3 advisorTurn -> AdvisorTurnResult (PARSED) ===\n" + advisor);
        Assertions.assertNotNull(advisor, "advisorTurn parsed result is null");
        Assertions.assertNotNull(advisor.reply(), "advisorTurn.reply is null");
        Assertions.assertFalse(advisor.reply().isBlank(), "advisorTurn.reply is blank");

        // ---------- OP 2: decisionReasoning ----------
        DeterministicDecision det = new DeterministicDecision(
                62,
                ReadinessBand.WARM,
                List.of(new SignalContribution("shortlist_built", 20),
                        new SignalContribution("engagement", 15),
                        new SignalContribution("financial_concern", -8)),
                BlockerType.FINANCIAL,
                "Student raised budget concerns twice and has not started financing.",
                Owner.FINANCE_COUNSELLOR,
                Channel.CALL,
                40, 35, 0);
        DecisionContext dctx = new DecisionContext(
                "stu_probe_1", LocalDate.now(), Stage.SHORTLISTING, null,
                3, 5, 1, 0, 0, false, false, false,
                List.of(), Map.of(),
                0, List.of(), List.of());
        DecisionReasoning reasoning = gateway.decisionReasoning(dctx, det);
        System.out.println("\n=== PROBE 2/3 decisionReasoning -> DecisionReasoning (PARSED) ===\n" + reasoning);
        Assertions.assertNotNull(reasoning, "decisionReasoning parsed result is null");
        Assertions.assertNotNull(reasoning.primaryBlocker(), "decisionReasoning.primaryBlocker is null");
        Assertions.assertNotNull(reasoning.nextBestAction(), "decisionReasoning.nextBestAction is null");

        // ---------- OP 3: aiBriefPreparation ----------
        Student student = new Student();
        student.setName("Aarav Sharma");
        student.setTargetCountry("Canada");
        student.setTargetCourse("MS Computer Science");
        student.setBudgetLpa(30.0);
        student.setStage(Stage.SHORTLISTING);
        MeetingContext mctx = new MeetingContext(
                student, history, null, det, reasoning,
                null, null, List.of(), List.of());
        AiBrief brief = gateway.aiBriefPreparation(mctx);
        System.out.println("\n=== PROBE 3/3 aiBriefPreparation -> AiBrief (PARSED) ===\n" + brief);
        Assertions.assertNotNull(brief, "aiBriefPreparation parsed result is null");
        Assertions.assertNotNull(brief.conversationSummary(), "aiBrief.conversationSummary is null");
        Assertions.assertFalse(brief.conversationSummary().isBlank(), "aiBrief.conversationSummary is blank");

        System.out.println("\n=== ALL THREE OPS PARSED OK ===");
    }

    private static ChatMessage msg(String role, String content) {
        ChatMessage m = new ChatMessage();
        m.setRole(role);
        m.setContent(content);
        return m;
    }

    private static University uni(String name, String country, String city, Integer ranking,
                                  Double tuitionLpa, String requiredExam, Integer minScore) {
        University u = new University();
        u.setName(name);
        u.setCountry(country);
        u.setCity(city);
        u.setRanking(ranking);
        u.setTuitionLpa(tuitionLpa);
        u.setRequiredExam(requiredExam);
        u.setMinScore(minScore);
        return u;
    }
}
