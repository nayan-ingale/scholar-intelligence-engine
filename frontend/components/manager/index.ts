/**
 * Manager components home (LLD §4/§16).
 * The opportunity-first executive view: leads with calm premium cards
 * (revenue/intent/conversion), not vanity analytics. Wave-4 refocus replaced
 * the chart library with clean CSS bar/segment treatments so the page reads as
 * executive cards, not a dashboard of charts. All panels consume data only from
 * `@/lib/*` (the `useManagerOpportunities` hook) — lib/ is never edited here.
 *
 *   ManagerDashboard          orchestrates the hook + loading/empty/error
 *   ExpectedConversion        hero stat row — "same CAC, more revenue"
 *   HighestIntentStudents     ranked DecisionSummary cards → /students/{id}
 *   HighestRevenueOpportunity revenue at stake, ranked cards → /students/{id}
 *   ConcernDistribution       clean horizontal segment bars of concerns
 *   CounsellorLoad            clean load bars — active + emphasised hot subset
 *   DropoffReasons            tidy ranked list — where the funnel leaks
 */
export { ManagerDashboard, OpportunityInsights } from "./manager-dashboard";
export { ExpectedConversion } from "./expected-conversion";
export { HighestIntentStudents } from "./highest-intent-students";
export { HighestRevenueOpportunity } from "./highest-revenue-opportunity";
export { ConcernDistribution } from "./concern-distribution";
export { CounsellorLoad } from "./counsellor-load";
export { DropoffReasons } from "./dropoff-reasons";
