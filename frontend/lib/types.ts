/**
 * Scholar Decision Intelligence — Frontend Type Contracts
 * =============================================================================
 * TypeScript mirrors of the backend DTOs (LLD §8 API contracts / §9 DTOs).
 * This file is the SOURCE OF TRUTH the Wave-2 page agents consume — they import
 * from here and must NOT edit lib/.
 *
 * Naming corrections applied vs the LLD (per CHANGELOG + brief):
 *   • The counsellor briefing artifact is `AiBrief` (NOT "MeetingPrep").
 *     Endpoint: GET /students/{id}/ai-brief.
 *   • UniversityCard carries `highlighted: boolean` + `rankReason: string`.
 *   • Roles are exactly: 'STUDENT' | 'COUNSELLOR'. (The Manager persona was
 *     merged into the Counsellor Workspace "Insights" tab — see app/manager.)
 *   • The expanded backend contract's `StudentProfile` (the AI-extracted
 *     academic profile the advisor builds) is modelled here as
 *     `AdvisorStudentProfile` to avoid colliding with the existing
 *     `StudentProfile` student-record DTO used by `StudentDetailResponse`.
 *
 * Field-level optionality leans permissive (many `?`) because the backend is
 * still being built in parallel; treat anything not yet contractually frozen as
 * possibly-absent so the UI degrades gracefully.
 */

/* ===========================================================================
 * Enums / unions (mirror com.leap.sdi.common.enums)
 * ======================================================================== */

export type Role = "STUDENT" | "COUNSELLOR";

export type DegreeLevel = "BACHELORS" | "MASTERS" | "PHD" | "DIPLOMA";

export type ReadinessBand = "HOT" | "WARM" | "COOL" | "AT_RISK";

export type BlockerType =
  | "FINANCIAL"
  | "FAMILY"
  | "COURSE_FIT"
  | "DOCUMENTS"
  | "DISENGAGEMENT"
  | "COUNTRY"
  | "NONE";

export type Owner = "COUNSELLOR" | "FINANCE_COUNSELLOR" | "AI_AGENT";

export type Channel = "CALL" | "WHATSAPP" | "AI_CALL" | "EMAIL";

export type OutcomeType =
  | "BLOCKER_CONFIRMED"
  | "BLOCKER_WRONG"
  | "BOOKED"
  | "PAID"
  | "DROPPED"
  | "NO_RESPONSE"
  | "RESCHEDULED";

export type AnswerConfidence = "HIGH" | "MEDIUM" | "LOW";

export type RecommendationStrength = "NONE" | "SOFT" | "STRONG";

export type ConcernLevel = "NONE" | "LOW" | "MED" | "HIGH";

export type ChatRole = "USER" | "ASSISTANT";

/** Explore behaviour action types (LLD §8 ExploreActionRequest). */
export type ExploreActionType =
  | "VIEW"
  | "LIKE"
  | "SHORTLIST"
  | "REMOVE"
  | "COMPARE"
  | "FILTER";

/** Signal types that can be injected via the demo control. */
export type SignalType =
  | "FINANCIAL_CONCERN"
  | "VISA_CONCERN"
  | "PLACEMENT_CONCERN"
  | "DISENGAGEMENT"
  | "DOCUMENT_PENDING"
  | "HIGH_INTENT";

/* ===========================================================================
 * Expanded backend contract — the AI-extracted understanding the advisor builds
 * =============================================================================
 * These ship on the `signals` digest (advisor/conversation responses) and on
 * the `AiBrief` (and StudentDetailResponse.aiBrief). They are the deep
 * intelligence the COUNSELLOR experience surfaces (profile, profile-fit,
 * alternatives, opportunities). All profile fields are nullable — `null` means
 * "Unknown / not shared yet" and the UI highlights those gracefully.
 * ======================================================================== */

/** English-proficiency test the student has taken (or intends to). */
export type EnglishTest = "IELTS" | "PTE" | "DET" | "NONE" | "UNKNOWN";

/**
 * The advisor-extracted academic/aspiration profile (backend `StudentProfile`).
 * Named `AdvisorStudentProfile` here to avoid colliding with the existing
 * student-record `StudentProfile` (used by StudentDetailResponse.profile).
 * Every field is nullable: `null` = Unknown (render a soft "Not shared yet").
 */
export interface AdvisorStudentProfile {
  graduationYear: number | null;
  degree: string | null;
  percentageOrCgpa: string | null;
  backlogs: number | null;
  educationGapYears: number | null;
  budgetLpa: number | null;
  countryPreference: string | null;
  preferredCourse: string | null;
  intake: string | null;
  careerGoal: string | null;
  motivation: string | null;
  /** Proficiency test; the contract widens this to free strings, so allow both. */
  englishTest: EnglishTest | string | null;
  englishTestScore: string | null;
  flexibility: string | null;
  dreamUniversity: string | null;
}

/** A Leap product / next-step the engine recommends surfacing to the student. */
export interface ProductOpportunity {
  type: string;
  title: string;
  reason: string;
  productUrl: string;
  relevance: string;
}

/** How far the student's expectations sit from a realistic fit. */
export interface ExpectationGap {
  level: "HIGH" | "MEDIUM" | "LOW";
  explanation: string;
}

/** A rich alternative university decision card (counsellor-only). */
export interface AlternativeUni {
  name: string;
  country?: string;
  course?: string;
  reason: string;
  /** "High" | "Medium" | "Low" — overall profile alignment */
  profileFit?: string;
  /** "High" | "Medium" | "Low" — estimated admit probability */
  admitChance?: string;
  /** "Within budget" | "Slightly over" | "Over budget" */
  budgetMatch?: string;
  tuitionLpa?: number;
  scholarshipAvailable?: boolean;
  backlogCompatible?: boolean;
  englishTestCompatible?: boolean;
  /** "Excellent" | "Good" | "Fair" */
  roi?: string;
  /** "Strong" | "Good" | "Moderate" */
  placementQuality?: string;
  counsellorRecommendation?: string;
}

/**
 * The optional AI-extracted conversation signals digest attached to advisor /
 * conversation responses. The expanded contract adds `profile`, `missingFields`
 * and `recommendedOpportunity` alongside the original conversation reads.
 */
export interface AdvisorSignalsDigest {
  primaryConcern?: string;
  interestLevel?: number;
  trustLevel?: number;
  behaviourSummary?: string;
  financialConcern?: string;
  countryPreference?: string;
  coursePreference?: string;
  /** Expanded contract: the academic profile extracted so far (null = unknown). */
  profile?: AdvisorStudentProfile | null;
  /** Expanded contract: profile keys still unknown — e.g. ["budgetLpa", "intake"]. */
  missingFields?: string[];
  /** Expanded contract: the single best product nudge for this student. */
  recommendedOpportunity?: ProductOpportunity | null;
}

/* ===========================================================================
 * Auth (POST /auth/login)
 * ======================================================================== */

export interface LoginRequest {
  email: string;
}

export interface AuthSession {
  token: string;
  role: Role;
  userId: string;
  name: string;
}

/** A seeded demo user surfaced on the login screen / role-switcher. */
export interface SeededUser {
  email: string;
  name: string;
  role: Role;
}

/* ===========================================================================
 * Student — Explore (GET /explore, POST /explore/action)
 * ======================================================================== */

export interface University {
  id: string;
  name: string;
  country: string;
  /** City / region label, if provided. */
  location?: string;
  ranking?: number;
  logoUrl?: string;
}

export interface Course {
  id: string;
  universityId: string;
  name: string;
  degreeLevel: DegreeLevel;
  /** Annual tuition in the university's currency (number for formatting). */
  tuitionPerYear?: number;
  currency?: string;
  durationMonths?: number;
  intake?: string;
}

/**
 * The card shown in the Explore grid. Per the brief it carries display hints
 * the Decision layer produces: `highlighted` (engine-favoured) + `rankReason`
 * (the one-line "why this is a fit" string).
 */
export interface UniversityCard {
  id: string;
  university: University;
  /** Representative / matched course for this card, when applicable. */
  course?: Course;
  /** True when the engine flags this as a notable match — render a highlight. */
  highlighted: boolean;
  /** Short human-readable reason this card is ranked/surfaced where it is. */
  rankReason: string;
  /** Whether the student has liked this card. */
  liked?: boolean;
  /** Whether the card is in the student's shortlist. */
  shortlisted?: boolean;
  /** Whether the card is currently in the compare tray. */
  inCompareTray?: boolean;
  matchScore?: number;
}

export interface ExploreFilters {
  country?: string;
  budget?: number;
  course?: string;
  degree?: DegreeLevel;
  intake?: string;
}

export interface ExploreResponse {
  filters: ExploreFilters;
  universities: UniversityCard[];
  shortlist: UniversityCard[];
  compareTray: UniversityCard[];
}

export interface ExploreActionRequest {
  type: ExploreActionType;
  /** Free-form payload — universityId, courseId, filter values, etc. */
  payload: Record<string, unknown>;
}

export interface ExploreActionResponse {
  insightUpdated: true;
}

/* ===========================================================================
 * Student — AI Advisor (GET /advisor/conversation, POST /advisor/{id}/message)
 * ======================================================================== */

export interface ChatMessage {
  id: string;
  role: ChatRole;
  content: string;
  /** ISO timestamp. */
  at: string;
  /** Assistant-only per-turn controls (absent on user rows). */
  answerConfidence?: AnswerConfidence;
  recommendCounsellor?: boolean;
  recommendationStrength?: RecommendationStrength;
}

export interface ConversationResponse {
  conversationId: string;
  messages: ChatMessage[];
  /** OPTIONAL AI-extracted conversation signals digest (server seam; absent → panel shimmers). */
  signals?: AdvisorSignalsDigest;
}

export interface AdvisorMessageRequest {
  text: string;
}

/** FE-facing advisor turn result — reply + CTA, plus an OPTIONAL AI signals digest. */
export interface AdvisorTurnResponse {
  reply: string;
  recommendCounsellor: boolean;
  recommendationStrength: RecommendationStrength;
  /** OPTIONAL AI-extracted conversation signals digest (server seam; absent → panel shimmers). */
  signals?: AdvisorSignalsDigest;
  /** Expanded contract: top-level "Learn with Leap" nudge for this turn. */
  recommendedOpportunity?: ProductOpportunity | null;
}

/* ===========================================================================
 * Student — Booking (POST /booking) → the hand-off
 * ======================================================================== */

export interface BookingRequest {
  /** ISO instant for the chosen slot. */
  slot: string;
  type: string;
}

export interface AppointmentEvent {
  id: string;
  studentId: string;
  slot: string;
  type: string;
  booked: boolean;
}

/** The hand-off payload: booking fires a fresh decision + AI Brief. */
export interface BookingResponse {
  appointment: AppointmentEvent;
  decision: DecisionResponse;
  aiBrief: AiBrief;
}

/* ===========================================================================
 * Decision Engine outputs (deterministic) + Claude reasoning
 * ======================================================================== */

export interface SignalContribution {
  /** Human-readable signal label, e.g. "AI chat engagement". */
  signal: string;
  /** Signed point contribution to the readiness score (+/-). */
  points: number;
}

export interface DecisionReasoning {
  primaryBlocker: BlockerType;
  blockerEvidence: string;
  recommendedOwner: Owner;
  recommendedChannel: Channel;
  talkingPoints: string[];
  nextBestAction: string;
  whatsappDraft: string;
  expectedMilestone: string;
  reasoning: string;
  /** 0–100 model confidence in the reasoning. */
  confidence: number;
}

/**
 * A persisted decision snapshot for a student on a given date. The 0–100
 * `readiness` is ALWAYS engine-computed; `reasoning` is the Claude layer.
 */
export interface DecisionResponse {
  studentId: string;
  forDate: string;
  readiness: number;
  band: ReadinessBand;
  contributions: SignalContribution[];
  reasoning: DecisionReasoning;
  /** ISO timestamp the snapshot was computed. */
  computedAt?: string;
}

/** Compact decision used in lists (e.g. the brief queue). */
export interface DecisionSummary {
  studentId: string;
  studentName: string;
  readiness: number;
  band: ReadinessBand;
  primaryBlocker: BlockerType;
  nextBestAction: string;
  recommendedOwner: Owner;
}

/* ===========================================================================
 * Counsellor — AI Brief (GET /students/{id}/ai-brief)   [was "MeetingPrep"]
 * ======================================================================== */

export interface AiBrief {
  conversationSummary: string;
  studentGoals: string[];
  mainConcerns: string[];
  behaviourSummary: string;
  questionsAlreadyAsked: string[];
  recommendedOpening: string;
  thingsNotToRepeat: string[];
  talkingPoints: string[];
  nextBestAction: string;
  /** ISO timestamp; present when served from a persisted snapshot. */
  preparedAt?: string;
  /* --- Expanded backend contract (all optional; UI self-hides when absent) --- */
  /** A one-line "who this student is right now" snapshot. */
  studentSnapshot?: string;
  /** The advisor-extracted academic profile (null = not enough signal yet). */
  profile?: AdvisorStudentProfile | null;
  /** How far expectations sit from a realistic fit (drives the Profile Fit card). */
  expectationGap?: ExpectationGap | null;
  /** Suggested alternative universities, each with a reason. */
  alternativeUniversities?: AlternativeUni[];
  /** Product / next-step opportunities relevant to this student. */
  opportunities?: ProductOpportunity[];
}

/* ===========================================================================
 * Counsellor — Brief queue (GET /brief?date=)
 * ======================================================================== */

export interface BriefResponse {
  date: string;
  counsellorName: string;
  /** "Interacted yesterday" headline count. */
  interactedYesterday: number;
  /** Ranked, flagged students for today. */
  queue: DecisionSummary[];
}

/* ===========================================================================
 * Counsellor — Student detail (GET /students/{id})
 * ======================================================================== */

export interface TimelineItem {
  /** e.g. "CHAT", "BOOKING", "LIKE", "SHORTLIST", "FILTER", "OUTCOME". */
  type: string;
  label: string;
  /** ISO timestamp. */
  at: string;
}

export interface StudentProfile {
  id: string;
  name: string;
  email?: string;
  country?: string;
  budgetLpa?: number;
  preferredCourse?: string;
  degreeLevel?: DegreeLevel;
  intake?: string;
  counsellorId?: string;
}

export interface SignalsSummary {
  scholarshipInterest?: boolean;
  financialConcern?: ConcernLevel;
  roiConcern?: ConcernLevel;
  visaConcern?: ConcernLevel;
  placementConcern?: ConcernLevel;
  countryConcern?: ConcernLevel;
  courseFitConcern?: ConcernLevel;
  countryPreference?: string;
  coursePreference?: string;
  trustLevel?: number;
  confidenceLevel?: number;
  engagementLevel?: number;
  conversationSummary?: string;
}

export interface Outcome {
  id: string;
  type: OutcomeType;
  note?: string;
  /** ISO timestamp. */
  at: string;
}

export interface StudentDetailResponse {
  profile: StudentProfile;
  currentStage: string;
  journey: string[];
  /** Computed union of typed signals + chat turns + booking, time-ordered. */
  timeline: TimelineItem[];
  signalsSummary: SignalsSummary;
  decision: DecisionResponse;
  aiBrief: AiBrief;
  previousOutcomes: Outcome[];
}

/* ===========================================================================
 * Counsellor — Outcome (POST /students/{id}/outcome)
 * ======================================================================== */

export interface OutcomeRequest {
  type: OutcomeType;
  note?: string;
}

export interface RecordOutcomeResponse {
  outcome: Outcome;
  updatedDecision: DecisionResponse;
}

/* ===========================================================================
 * Manager — Opportunity view (GET /manager/opportunities?date=)
 * ======================================================================== */

export interface RevenueOpportunityItem {
  studentId: string;
  studentName: string;
  /** Expected revenue contribution (currency-agnostic number). */
  expectedRevenue: number;
  band: ReadinessBand;
  primaryBlocker: BlockerType;
}

export interface ConcernDistributionItem {
  concern: string;
  count: number;
  /** Percentage 0–100. */
  share: number;
}

export interface CounsellorLoadItem {
  counsellorId: string;
  counsellorName: string;
  activeStudents: number;
  hotStudents: number;
}

export interface DropoffReasonItem {
  reason: string;
  count: number;
}

export interface ManagerOpportunityResponse {
  highestIntent: DecisionSummary[];
  highestRevenueOpportunity: RevenueOpportunityItem[];
  financialConcernDistribution: ConcernDistributionItem[];
  counsellorLoad: CounsellorLoadItem[];
  dropoffReasons: DropoffReasonItem[];
  expectedConversion: {
    /** Number of students expected to convert. */
    count: number;
    /** Probability-weighted conversion rate 0–100. */
    rate: number;
    /** Expected revenue at current pipeline state. */
    expectedRevenue?: number;
  };
}

/* ===========================================================================
 * Demo controls (POST /sim/advance-day, POST /sim/inject)
 * ======================================================================== */

export interface AdvanceDayResponse {
  /** New "today" after advancing the demo clock (ISO date). */
  newDate: string;
}

export interface InjectRequest {
  studentId: string;
  signalType: SignalType;
}

export interface InjectResponse {
  createdSignal: string;
  updatedDecision: DecisionResponse;
}
