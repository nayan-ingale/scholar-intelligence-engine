package com.leap.sdi.engine;

import com.leap.sdi.common.enums.BlockerType;
import com.leap.sdi.common.enums.ReadinessBand;
import com.leap.sdi.common.enums.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Candidate next-best-actions (LLD §12), PURE. Maps {@code (stage, band, blocker)} to a small
 * set of candidate action strings; Claude {@code reason} selects + personalises the winner.
 * The first element is the engine's lead candidate (a sensible default if Claude is unavailable).
 */
public final class NbaCandidateGenerator {

    public List<String> candidates(Stage stage, ReadinessBand band, BlockerType blocker) {
        List<String> out = new ArrayList<>();

        switch (blocker) {
            case FINANCIAL -> {
                out.add("Book a finance counselling call; pre-qualify a loan and send the EMI/ROI explainer.");
                out.add("Share matched scholarships and a clear cost-vs-outcome breakdown.");
            }
            case FAMILY -> {
                out.add("Schedule a joint call including the parents to address conviction.");
                out.add("Share alumni outcomes + safety/ROI material the family can review.");
            }
            case COURSE_FIT -> {
                out.add("Send a refreshed shortlist variant tuned to the stated preferences.");
                out.add("Ask 2–3 clarifying questions on goals, then re-curate options.");
            }
            case DOCUMENTS -> {
                out.add("Send the document checklist with a 1-tap upload request for the missing items.");
                out.add("Walk through the SOP/visa timeline and unblock the next document.");
            }
            case DISENGAGEMENT -> {
                out.add("Trigger an AI re-engagement call (FOMO/deadline), then a human follow-up.");
                out.add("Send a short, personalised nudge referencing their last activity.");
            }
            case COUNTRY -> {
                out.add("Run a country-comparison call covering cost, jobs, and visa friction.");
                out.add("Share a side-by-side destination explainer tailored to the budget.");
            }
            case NONE -> {
                if (band == ReadinessBand.HOT) {
                    out.add("Push to start the application today; pre-fill from the shortlist.");
                    out.add("Lock the final list and collect remaining documents.");
                } else {
                    out.add("Re-engage with a concrete next step toward shortlisting/booking.");
                    out.add("Surface 2–3 strong-fit options to rebuild momentum.");
                }
            }
        }

        // Stage-aware closer.
        if (stage == Stage.APPLICATION && blocker != BlockerType.DOCUMENTS) {
            out.add("Identify the exact stuck step in the application and unblock it.");
        }
        return out;
    }
}
