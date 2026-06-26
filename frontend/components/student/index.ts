/**
 * Student components home (LLD §4/§16) — Wave-2.
 * Consumed by app/explore and app/booking. Every component imports data only
 * from `@/lib/*` (types/queries/auth); none edit lib or hardcode demo data.
 */

export {
  COUNTRY_OPTIONS,
  COURSE_OPTIONS,
  DEGREE_OPTIONS,
  INTAKE_OPTIONS,
  BUDGET_OPTIONS,
  DEGREE_LABEL,
  formatTuition,
  formatRank,
  formatDuration,
  formatMessageTime,
  initialsFromName,
} from "./student-utils";

export { ChatBubble, TypingIndicator, AdvisorAvatar, ADVISOR_NAME } from "./chat-bubble";
export type { ChatBubbleProps } from "./chat-bubble";

export { BookCounsellorCTA } from "./book-counsellor-cta";
export type { BookCounsellorCTAProps } from "./book-counsellor-cta";

export { AdvisorPanel } from "./advisor-panel";
export type { AdvisorPanelProps } from "./advisor-panel";

export { LiveIntelligencePanel } from "./live-intelligence-panel";
export type { LiveIntelligencePanelProps } from "./live-intelligence-panel";

export { LearnWithLeapCard } from "./learn-with-leap-card";
export type { LearnWithLeapCardProps } from "./learn-with-leap-card";

export { AdvisorSheet } from "./advisor-sheet";
export type { AdvisorSheetProps } from "./advisor-sheet";

export {
  deriveIntelligence,
  interestValue,
  trustValue,
  compareNames,
  readSignals,
  readOpportunity,
} from "./signals";
export type {
  AdvisorSignals,
  IntelligenceField,
  IntelligenceFieldKey,
} from "./signals";

export { FilterBar } from "./filter-bar";
export type { FilterBarProps } from "./filter-bar";

export { UniversityCard } from "./university-card";
export type { UniversityCardProps, CardAction } from "./university-card";

export { CompareTray } from "./compare-tray";
export type { CompareTrayProps } from "./compare-tray";

export { SlotPicker } from "./slot-picker";
export type { SlotPickerProps, Slot } from "./slot-picker";

export { HandoffConfirmation } from "./handoff-confirmation";
export type { HandoffConfirmationProps } from "./handoff-confirmation";
