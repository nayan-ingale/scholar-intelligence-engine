import { redirect } from "next/navigation";

/**
 * /manager — retired.
 * =============================================================================
 * The Manager persona was merged into the Counsellor Workspace. Its
 * opportunity-first view now lives in the Workspace "Insights" tab, so this
 * route permanently redirects there rather than rendering a separate surface.
 */
export default function ManagerPage() {
  redirect("/workspace?tab=insights");
}
