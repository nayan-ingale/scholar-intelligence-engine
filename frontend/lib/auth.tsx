"use client";

/**
 * Auth / session layer — small React context (LLD §18: "no Redux/Zustand").
 * =============================================================================
 * Holds `{ token, role, userId, name }`, persists to localStorage, and exposes:
 *   • login(email)        → POST /auth/login, persist session. RESILIENT: if the
 *                           backend isn't live yet (Wave 2), falls back to a
 *                           local demo session so the UI stays navigable.
 *   • logout()            → clear session + storage.
 *   • switchRole(role)    → demo role-switcher: jump to a seeded user of that role.
 *   • switchUser(email)   → demo role-switcher: log in as a specific seeded user.
 *
 * The role-switcher is the presenter's friend — flip STUDENT ⇄ COUNSELLOR
 * mid-demo without re-login (LLD §15/§17). It surfaces in-app ONLY in demo mode
 * (NEXT_PUBLIC_DEMO_TOOLS=true); in the default production feel it's hidden.
 */

import * as React from "react";
import {
  AUTH_STORAGE_KEY,
  ROLE_HOME,
  SEEDED_USERS,
} from "./auth-storage";
import { api, ApiError } from "./apiClient";
import type { AuthSession, LoginRequest, Role } from "./types";

interface AuthContextValue {
  session: AuthSession | null;
  token: string | null;
  role: Role | null;
  userId: string | null;
  name: string | null;
  isAuthenticated: boolean;
  /** True until the persisted session has been read from storage. */
  isLoading: boolean;
  /** Returns the resolved session (real or demo-fallback). Throws only on truly unexpected errors. */
  login: (email: string) => Promise<AuthSession>;
  logout: () => void;
  switchRole: (role: Role) => Promise<AuthSession | null>;
  switchUser: (email: string) => Promise<AuthSession>;
}

const AuthContext = React.createContext<AuthContextValue | undefined>(
  undefined,
);

/** Deterministic demo session — used when /auth/login is unreachable. */
function buildDemoSession(email: string): AuthSession {
  const seeded = SEEDED_USERS.find(
    (u) => u.email.toLowerCase() === email.toLowerCase(),
  );
  const role: Role = seeded?.role ?? "STUDENT";
  const name = seeded?.name ?? email.split("@")[0];
  const userId = `demo-${email.toLowerCase()}`;
  // Clearly-marked demo token so it's obvious this isn't a real JWT.
  const token = `demo.${btoa(`${userId}:${role}`)}.local`;
  return { token, role, userId, name };
}

function persist(session: AuthSession | null) {
  if (typeof window === "undefined") return;
  try {
    if (session) {
      window.localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session));
    } else {
      window.localStorage.removeItem(AUTH_STORAGE_KEY);
    }
  } catch {
    // storage unavailable (private mode) — session stays in memory only
  }
}

function readPersisted(): AuthSession | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<AuthSession>;
    if (parsed.token && parsed.role && parsed.userId) {
      return parsed as AuthSession;
    }
    return null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [session, setSession] = React.useState<AuthSession | null>(null);
  const [isLoading, setIsLoading] = React.useState(true);

  // Hydrate from storage on mount.
  React.useEffect(() => {
    setSession(readPersisted());
    setIsLoading(false);
  }, []);

  const apply = React.useCallback((next: AuthSession | null) => {
    setSession(next);
    persist(next);
  }, []);

  const login = React.useCallback(
    async (email: string): Promise<AuthSession> => {
      const trimmed = email.trim();
      try {
        const resolved = await api.post<AuthSession>(
          "/auth/login",
          { email: trimmed } satisfies LoginRequest,
          { token: null },
        );
        // Defensive: ensure the backend returned a usable shape.
        if (resolved?.token && resolved?.role) {
          apply(resolved);
          return resolved;
        }
        throw new ApiError(502, "Login response missing token/role", resolved);
      } catch (err) {
        // Resilience WITHOUT impersonation: only fall back to a local demo session for a KNOWN
        // seeded user (whose role we know). An UNKNOWN email must NEVER silently become a fake
        // student session (that's what surfaced another student's cached data) — the backend now
        // creates a real student for any email, so surface the error here if that didn't happen.
        const seeded = SEEDED_USERS.find(
          (u) => u.email.toLowerCase() === trimmed.toLowerCase(),
        );
        if (seeded) {
          const demo = buildDemoSession(trimmed);
          apply(demo);
          return demo;
        }
        throw err instanceof ApiError
          ? err
          : new ApiError(503, "Sign-in failed — the backend may be unreachable.");
      }
    },
    [apply],
  );

  const logout = React.useCallback(() => {
    apply(null);
  }, [apply]);

  const switchUser = React.useCallback(
    (email: string) => login(email),
    [login],
  );

  const switchRole = React.useCallback(
    async (role: Role): Promise<AuthSession | null> => {
      const seeded = SEEDED_USERS.find((u) => u.role === role);
      if (!seeded) return null;
      return login(seeded.email);
    },
    [login],
  );

  const value = React.useMemo<AuthContextValue>(
    () => ({
      session,
      token: session?.token ?? null,
      role: session?.role ?? null,
      userId: session?.userId ?? null,
      name: session?.name ?? null,
      isAuthenticated: !!session?.token,
      isLoading,
      login,
      logout,
      switchRole,
      switchUser,
    }),
    [session, isLoading, login, logout, switchRole, switchUser],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = React.useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within an <AuthProvider>");
  }
  return ctx;
}

export { ROLE_HOME, SEEDED_USERS };
