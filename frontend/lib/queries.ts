"use client";

/**
 * TanStack Query hooks — the server-state contract (LLD §18).
 * =============================================================================
 * One hook per documented endpoint (LLD §8) so Wave-2 pages ONLY consume hooks
 * and never touch fetch/apiClient directly. Mutations invalidate the right
 * query keys so dependent UI refreshes for free.
 *
 * Exposed:
 *   Queries    : useExplore · useConversation · useBrief · useStudent ·
 *                useAiBrief · useManagerOpportunities
 *   Mutations  : useSendMessage · useExploreAction · useBook ·
 *                useRecordOutcome · useAdvanceDay · useInject
 *
 * (`useConversation` is the persistent advisor thread; `useBrief` is the
 *  counsellor queue. Naming follows the brief's required hook list.)
 */

import {
  useMutation,
  useQuery,
  useQueryClient,
  type UseMutationOptions,
  type UseQueryOptions,
} from "@tanstack/react-query";

import { api } from "./apiClient";
import type {
  AdvanceDayResponse,
  AdvisorMessageRequest,
  AdvisorTurnResponse,
  AiBrief,
  BookingRequest,
  BookingResponse,
  BriefResponse,
  ConversationResponse,
  ExploreActionRequest,
  ExploreActionResponse,
  ExploreFilters,
  ExploreResponse,
  InjectRequest,
  InjectResponse,
  ManagerOpportunityResponse,
  OutcomeRequest,
  RecordOutcomeResponse,
  StudentDetailResponse,
} from "./types";

/* ===========================================================================
 * Query keys — central registry so invalidation stays consistent.
 * ======================================================================== */

export const queryKeys = {
  explore: (filters?: ExploreFilters) => ["explore", filters ?? {}] as const,
  conversation: () => ["advisor", "conversation"] as const,
  brief: (date?: string) => ["brief", date ?? "today"] as const,
  student: (id: string) => ["student", id] as const,
  aiBrief: (id: string) => ["student", id, "ai-brief"] as const,
  managerOpportunities: (date?: string) =>
    ["manager", "opportunities", date ?? "today"] as const,
};

/* ===========================================================================
 * STUDENT — Explore
 * ======================================================================== */

/** GET /explore — filtered universities + shortlist + compare tray. */
export function useExplore(
  filters?: ExploreFilters,
  options?: Partial<UseQueryOptions<ExploreResponse>>,
) {
  return useQuery({
    queryKey: queryKeys.explore(filters),
    queryFn: () =>
      api.get<ExploreResponse>("/explore", {
        params: {
          country: filters?.country,
          budget: filters?.budget,
          course: filters?.course,
          degree: filters?.degree,
          intake: filters?.intake,
        },
      }),
    ...options,
  });
}

/** POST /explore/action — record VIEW/LIKE/SHORTLIST/REMOVE/COMPARE/FILTER. */
export function useExploreAction(
  options?: UseMutationOptions<
    ExploreActionResponse,
    Error,
    ExploreActionRequest
  >,
) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: ExploreActionRequest) =>
      api.post<ExploreActionResponse>("/explore/action", body),
    ...options,
    onSuccess: (...args) => {
      // Behaviour changed → explore listing (shortlist/compare) may shift.
      qc.invalidateQueries({ queryKey: ["explore"] });
      options?.onSuccess?.(...args);
    },
  });
}

/* ===========================================================================
 * STUDENT — AI Advisor
 * ======================================================================== */

/** GET /advisor/conversation — the one persistent thread + its messages. */
export function useConversation(
  options?: Partial<UseQueryOptions<ConversationResponse>>,
) {
  return useQuery({
    queryKey: queryKeys.conversation(),
    queryFn: () => api.get<ConversationResponse>("/advisor/conversation"),
    ...options,
  });
}

/** POST /advisor/{conversationId}/message — send a turn, get the reply. */
export function useSendMessage(
  options?: UseMutationOptions<
    AdvisorTurnResponse,
    Error,
    { conversationId: string; text: string }
  >,
) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      conversationId,
      text,
    }: {
      conversationId: string;
      text: string;
    }) =>
      api.post<AdvisorTurnResponse>(
        `/advisor/${conversationId}/message`,
        { text } satisfies AdvisorMessageRequest,
      ),
    ...options,
    onSuccess: (...args) => {
      // New turn persisted → refetch the thread (and signals downstream).
      qc.invalidateQueries({ queryKey: queryKeys.conversation() });
      options?.onSuccess?.(...args);
    },
  });
}

/* ===========================================================================
 * STUDENT — Booking (the hand-off)
 * ======================================================================== */

/** POST /booking — book a counsellor; returns {appointment, decision, aiBrief}. */
export function useBook(
  options?: UseMutationOptions<BookingResponse, Error, BookingRequest>,
) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: BookingRequest) =>
      api.post<BookingResponse>("/booking", body),
    ...options,
    onSuccess: (...args) => {
      // Hand-off produced a fresh decision + AI brief for this student.
      const [data] = args;
      const id = data?.appointment?.studentId;
      if (id) {
        qc.invalidateQueries({ queryKey: queryKeys.student(id) });
        qc.invalidateQueries({ queryKey: queryKeys.aiBrief(id) });
      }
      qc.invalidateQueries({ queryKey: ["brief"] });
      options?.onSuccess?.(...args);
    },
  });
}

/* ===========================================================================
 * COUNSELLOR — Brief queue
 * ======================================================================== */

/** GET /brief?date= — morning queue: counts + ranked flagged students. */
export function useBrief(
  date?: string,
  options?: Partial<UseQueryOptions<BriefResponse>>,
) {
  return useQuery({
    queryKey: queryKeys.brief(date),
    queryFn: () => api.get<BriefResponse>("/brief", { params: { date } }),
    ...options,
  });
}

/* ===========================================================================
 * COUNSELLOR — Student detail + AI Brief + Outcome
 * ======================================================================== */

/** GET /students/{id} — full detail incl. decision + aiBrief + timeline. */
export function useStudent(
  id: string,
  options?: Partial<UseQueryOptions<StudentDetailResponse>>,
) {
  return useQuery({
    queryKey: queryKeys.student(id),
    queryFn: () => api.get<StudentDetailResponse>(`/students/${id}`),
    enabled: !!id,
    ...options,
  });
}

/** GET /students/{id}/ai-brief — the counsellor briefing (was MeetingPrep). */
export function useAiBrief(
  id: string,
  options?: Partial<UseQueryOptions<AiBrief>>,
) {
  return useQuery({
    queryKey: queryKeys.aiBrief(id),
    queryFn: () => api.get<AiBrief>(`/students/${id}/ai-brief`),
    enabled: !!id,
    ...options,
  });
}

/** POST /students/{id}/outcome — record an outcome → learning loop re-scores. */
export function useRecordOutcome(
  studentId: string,
  options?: UseMutationOptions<RecordOutcomeResponse, Error, OutcomeRequest>,
) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: OutcomeRequest) =>
      api.post<RecordOutcomeResponse>(`/students/${studentId}/outcome`, body),
    ...options,
    onSuccess: (...args) => {
      // Outcome nudges weights → decision + brief change.
      qc.invalidateQueries({ queryKey: queryKeys.student(studentId) });
      qc.invalidateQueries({ queryKey: ["brief"] });
      qc.invalidateQueries({ queryKey: ["manager"] });
      options?.onSuccess?.(...args);
    },
  });
}

/* ===========================================================================
 * MANAGER — Opportunity view
 * ======================================================================== */

/** GET /manager/opportunities?date= — the 6 opportunity-first aggregates. */
export function useManagerOpportunities(
  date?: string,
  options?: Partial<UseQueryOptions<ManagerOpportunityResponse>>,
) {
  return useQuery({
    queryKey: queryKeys.managerOpportunities(date),
    queryFn: () =>
      api.get<ManagerOpportunityResponse>("/manager/opportunities", {
        params: { date },
      }),
    ...options,
  });
}

/* ===========================================================================
 * DEMO controls
 * ======================================================================== */

/** POST /sim/advance-day — advance the demo clock; everything re-derives. */
export function useAdvanceDay(
  options?: UseMutationOptions<AdvanceDayResponse, Error, void>,
) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => api.post<AdvanceDayResponse>("/sim/advance-day"),
    ...options,
    onSuccess: (...args) => {
      // A new "today" invalidates everything date-dependent.
      qc.invalidateQueries();
      options?.onSuccess?.(...args);
    },
  });
}

/** POST /sim/inject — inject a signal for a student (optional demo control). */
export function useInject(
  options?: UseMutationOptions<InjectResponse, Error, InjectRequest>,
) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: InjectRequest) =>
      api.post<InjectResponse>("/sim/inject", body),
    ...options,
    onSuccess: (...args) => {
      const [, vars] = args;
      qc.invalidateQueries({ queryKey: queryKeys.student(vars.studentId) });
      qc.invalidateQueries({ queryKey: ["brief"] });
      qc.invalidateQueries({ queryKey: ["manager"] });
      options?.onSuccess?.(...args);
    },
  });
}
