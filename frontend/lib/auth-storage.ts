import type { Role, SeededUser } from "./types";

/**
 * localStorage key for the persisted AuthSession. Kept in its own module so
 * apiClient.ts can read the token without importing auth.tsx (which itself
 * imports apiClient → would be a circular dependency).
 */
export const AUTH_STORAGE_KEY = "sdi.auth.session";

/**
 * Seeded demo logins — mirror the backend DataSeeder (a single counsellor,
 * plus seeded student logins). These power the login
 * dropdown and (in demo mode only) the in-app persona switcher so a presenter
 * can flip STUDENT ⇄ COUNSELLOR without re-logging-in. Emails are the login key
 * (no password — POST /auth/login takes `{email}`).
 *
 * The Manager persona was retired — its opportunity view now lives inside the
 * Counsellor Workspace "Insights" tab, so the operational hub is a single
 * surface rather than a separate role.
 *
 * When the backend is live these can be replaced by a fetched list; for now
 * they let the demo navigate end-to-end.
 */
export const SEEDED_USERS: SeededUser[] = [
  // Emails MUST match the backend DataSeeder (@sdi.demo). Every student is owned
  // by counsellor Neha Sharma, so the student→counsellor hand-off lands on her queue.
  {
    email: "aarav.student@sdi.demo",
    name: "Aarav Sharma",
    role: "STUDENT",
  },
  {
    email: "diya.student@sdi.demo",
    name: "Diya Patel",
    role: "STUDENT",
  },
  {
    email: "neha.counsellor@sdi.demo",
    name: "Neha Sharma",
    role: "COUNSELLOR",
  },
];

/** Where each role lands after login / role-switch (LLD §17 navigation). */
export const ROLE_HOME: Record<Role, string> = {
  STUDENT: "/explore",
  COUNSELLOR: "/brief",
};
