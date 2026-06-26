/**
 * Counsellor components home (LLD §4/§16) — Wave-2 counsellor experience.
 * =============================================================================
 * The building blocks for app/brief and app/students/[id]. Each consumes data
 * ONLY from `@/lib/*` (hooks + types) — never fetch/apiClient directly.
 *
 *   Brief queue   : QueueCard
 *   Decision      : DecisionCard · ReadinessGauge · ContributionBreakdown ·
 *                   WhatsAppDraft
 *   AI Brief      : AiBriefCard  (the briefing — was "MeetingPrep")
 *   Detail chrome : ProfileSummary · JourneyStepper · Timeline · OutcomeForm
 *   Shared        : MetaChip · SectionLabel · MarkerList · state surfaces ·
 *                   the display vocabulary in ./format
 */

export { BriefView } from "./brief-view";
export { StudentDetailView } from "./student-detail-view";
export { CounsellorWorkspace } from "./counsellor-workspace";
export { StudentsGrid } from "./students-grid";
export { ReadinessGauge } from "./readiness-gauge";
export { QueueCard } from "./queue-card";
export { OvernightInsights } from "./overnight-insights";
export { ContributionBreakdown, RankingTransparency } from "./contribution-breakdown";
export { DecisionCard } from "./decision-card";
export { AiBriefCard } from "./ai-brief-card";
export { AdvisorProfileCard } from "./advisor-profile-card";
export { ProfileFitCard } from "./profile-fit-card";
export { AlternativeUniCard } from "./alternative-uni-card";
export { OpportunitiesPanel } from "./opportunities-panel";
export { LearningLoopPanel } from "./learning-loop-panel";
export { WhatsAppDraft } from "./whatsapp-draft";
export { JourneyStepper } from "./journey-stepper";
export { Timeline } from "./timeline";
export { OutcomeForm } from "./outcome-form";
export { ProfileSummary } from "./profile-summary";
export { MetaChip } from "./meta-chip";
export { SectionLabel, MarkerList } from "./section";
export {
  StateMessage,
  EmptyState,
  ErrorState,
  QueueSkeleton,
  StudentDetailSkeleton,
  AiBriefPreparing,
} from "./state-view";

export * from "./format";
export * from "./interpret";
export * from "./intelligence";
