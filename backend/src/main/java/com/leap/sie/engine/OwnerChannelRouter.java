package com.leap.sie.engine;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.Channel;
import com.leap.sie.common.enums.Owner;

/**
 * Owner + channel routing heuristics (LLD §12), PURE:
 * <ul>
 *   <li>financial → FINANCE_COUNSELLOR + CALL</li>
 *   <li>disengagement + low readiness → AI_AGENT + AI_CALL (re-engage), then human</li>
 *   <li>high readiness → COUNSELLOR + CALL</li>
 *   <li>documents / course-fit → COUNSELLOR + WHATSAPP</li>
 * </ul>
 * Claude {@code reason} may override with justification, but stays within the enums.
 */
public final class OwnerChannelRouter {

    public record Routing(Owner owner, Channel channel) {
    }

    public Routing route(BlockerType blocker, int readiness) {
        if (blocker == BlockerType.FINANCIAL) {
            return new Routing(Owner.FINANCE_COUNSELLOR, Channel.CALL);
        }
        if (blocker == BlockerType.DISENGAGEMENT) {
            // Low + disengaged → AI re-engagement call first; warmer-but-disengaged → human call.
            return readiness < 40
                    ? new Routing(Owner.AI_AGENT, Channel.AI_CALL)
                    : new Routing(Owner.COUNSELLOR, Channel.CALL);
        }
        if (blocker == BlockerType.DOCUMENTS || blocker == BlockerType.COURSE_FIT) {
            return new Routing(Owner.COUNSELLOR, Channel.WHATSAPP);
        }
        if (blocker == BlockerType.FAMILY || blocker == BlockerType.COUNTRY) {
            // Conversations that need a human, persuasive touch.
            return new Routing(Owner.COUNSELLOR, Channel.CALL);
        }
        // NONE / default — high readiness gets a human push, otherwise a lighter nudge.
        return readiness >= 60
                ? new Routing(Owner.COUNSELLOR, Channel.CALL)
                : new Routing(Owner.COUNSELLOR, Channel.WHATSAPP);
    }
}
