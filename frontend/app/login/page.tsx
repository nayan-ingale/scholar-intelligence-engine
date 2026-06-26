"use client";

/**
 * Login (LLD §15/§17) — premium, role-aware entry.
 * =============================================================================
 * Sign in two ways:
 *   • A clean DROPDOWN of pre-login credentials (the seeded students +
 *     counsellors) for one-click demo login, grouped by persona.
 *   • The email sign-in field, for ad-hoc seeded logins.
 * Role-based redirect on success (STUDENT→/explore · COUNSELLOR→/brief). Login
 * is resilient — if the backend /auth/login isn't live yet it falls back to a
 * local demo session.
 *
 * Layout: a branded narrative panel (the "one interaction powers the org"
 * story) beside a clean sign-in card. Restrained motion via framer-motion.
 *
 * Note: the credentials dropdown is the demo ENTRY point and always shows here.
 * The in-app "View As" persona switch is separate and gated to demo mode.
 */

import * as React from "react";
import { useRouter } from "next/navigation";
import {
  ArrowRight,
  ChevronDown,
  GraduationCap,
  Headset,
  Loader2,
  Sparkles,
  UserRound,
} from "lucide-react";
import { toast } from "sonner";

import { cn } from "@/lib/utils";
import { ROLE_HOME, SEEDED_USERS, useAuth } from "@/lib/auth";
import type { Role, SeededUser } from "@/lib/types";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Separator } from "@/components/ui/separator";
import { FadeIn } from "@/components/motion";

const ROLE_META: Record<
  Role,
  { label: string; blurb: string; icon: React.ElementType }
> = {
  STUDENT: {
    label: "Student",
    blurb: "Explore universities & talk to the AI Advisor",
    icon: GraduationCap,
  },
  COUNSELLOR: {
    label: "Counsellor",
    blurb: "Daily brief, decision intelligence & AI Brief",
    icon: Headset,
  },
};

/** Persona groups, in display order, for the credentials dropdown. */
const GROUP_ORDER: Role[] = ["STUDENT", "COUNSELLOR"];

function initials(name: string): string {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() ?? "")
    .join("");
}

export default function LoginPage() {
  const router = useRouter();
  const { login, isAuthenticated, role, isLoading } = useAuth();
  const [email, setEmail] = React.useState("");
  const [pendingEmail, setPendingEmail] = React.useState<string | null>(null);

  // Already signed in → bounce to role home.
  React.useEffect(() => {
    if (!isLoading && isAuthenticated && role) {
      router.replace(ROLE_HOME[role]);
    }
  }, [isAuthenticated, isLoading, role, router]);

  const doLogin = React.useCallback(
    async (value: string) => {
      const target = value.trim();
      if (!target) {
        toast.error("Pick a profile or enter an email");
        return;
      }
      setPendingEmail(target);
      try {
        const session = await login(target);
        toast.success(`Welcome, ${session.name}`, {
          description: `Signed in as ${ROLE_META[session.role]?.label ?? session.role}`,
        });
        router.replace(ROLE_HOME[session.role]);
      } catch {
        toast.error("Couldn't sign in", {
          description:
            "Please try again — the service may be temporarily unavailable.",
        });
      } finally {
        setPendingEmail(null);
      }
    },
    [login, router],
  );

  const busy = !!pendingEmail;

  return (
    <div className="grid min-h-screen lg:grid-cols-[1.05fr_1fr]">
      {/* Brand / narrative panel */}
      <aside className="relative hidden flex-col justify-between overflow-hidden bg-primary p-10 text-primary-foreground lg:flex">
        <div
          aria-hidden
          className="pointer-events-none absolute inset-0 opacity-[0.12]"
          style={{
            backgroundImage:
              "radial-gradient(circle at 1px 1px, white 1px, transparent 0)",
            backgroundSize: "22px 22px",
          }}
        />
        <div className="relative flex items-center gap-2.5">
          <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-primary-foreground/15 ring-1 ring-inset ring-primary-foreground/20">
            <Sparkles className="h-5 w-5" />
          </span>
          <span className="font-display text-lg font-semibold tracking-tight">
            Scholar
          </span>
        </div>

        <FadeIn className="relative max-w-md" delay={0.05}>
          <p className="text-sm font-medium uppercase tracking-[0.18em] text-primary-foreground/70">
            Decision Intelligence
          </p>
          <h1 className="mt-3 font-display text-4xl font-semibold leading-[1.1] tracking-tight">
            One student conversation, intelligence across the org.
          </h1>
          <p className="mt-4 text-[15px] leading-relaxed text-primary-foreground/80">
            A student&apos;s AI-advisor chat becomes behavioural signals → a
            deterministic Decision Engine + Claude reasoning → an AI Brief for
            the counsellor → better decisions → the platform learns.
          </p>
        </FadeIn>

        <div className="relative flex items-center gap-6 text-xs text-primary-foreground/70">
          <span>Next.js 14</span>
          <Separator
            orientation="vertical"
            className="h-3 bg-primary-foreground/25"
          />
          <span>Deterministic engine</span>
          <Separator
            orientation="vertical"
            className="h-3 bg-primary-foreground/25"
          />
          <span>Live Claude reasoning</span>
        </div>
      </aside>

      {/* Sign-in card */}
      <div className="bg-brand-wash flex items-center justify-center px-6 py-12">
        <FadeIn className="w-full max-w-md">
          <div className="rounded-xl border border-border bg-card p-8 shadow-soft-lg">
            <div className="lg:hidden">
              <span className="mb-6 inline-flex h-10 w-10 items-center justify-center rounded-lg bg-primary text-primary-foreground">
                <Sparkles className="h-5 w-5" />
              </span>
            </div>
            <h2 className="font-display text-2xl font-semibold tracking-tight text-foreground">
              Sign in
            </h2>
            <p className="mt-1.5 text-sm text-muted-foreground">
              Choose a demo profile, or sign in with any email to start a fresh
              student journey.
            </p>

            {/* Credentials dropdown */}
            <div className="mt-6 space-y-1.5">
              <label className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Demo profiles
              </label>
              <CredentialsDropdown
                onPick={doLogin}
                pendingEmail={pendingEmail}
                disabled={busy}
              />
            </div>

            <div className="my-6 flex items-center gap-3">
              <Separator className="flex-1" />
              <span className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
                or
              </span>
              <Separator className="flex-1" />
            </div>

            {/* Email sign-in */}
            <form
              onSubmit={(e) => {
                e.preventDefault();
                doLogin(email);
              }}
              className="space-y-3"
            >
              <Input
                type="email"
                placeholder="you@leap.demo"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                autoComplete="email"
                aria-label="Seeded email"
              />
              <Button type="submit" size="lg" className="w-full" disabled={busy}>
                {pendingEmail && pendingEmail === email.trim() ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <>
                    Continue
                    <ArrowRight className="h-4 w-4" />
                  </>
                )}
              </Button>
            </form>

            <p className="mt-5 text-center text-xs text-muted-foreground">
              No password needed — a new email starts a fresh student journey.
            </p>
          </div>
        </FadeIn>
      </div>
    </div>
  );
}

/* ---------------------------------------------------------------------------
 * CredentialsDropdown — a clean, dependency-free popover of seeded logins
 * grouped by persona. One click signs in. Keyboard + outside-click aware.
 * ------------------------------------------------------------------------ */

function CredentialsDropdown({
  onPick,
  pendingEmail,
  disabled,
}: {
  onPick: (email: string) => void;
  pendingEmail: string | null;
  disabled: boolean;
}) {
  const [open, setOpen] = React.useState(false);
  const ref = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    if (!open) return;
    function onDocClick(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) {
        setOpen(false);
      }
    }
    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") setOpen(false);
    }
    document.addEventListener("mousedown", onDocClick);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("mousedown", onDocClick);
      document.removeEventListener("keydown", onKey);
    };
  }, [open]);

  const groups = GROUP_ORDER.map((r) => ({
    role: r,
    users: SEEDED_USERS.filter((u) => u.role === r),
  })).filter((g) => g.users.length > 0);

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        disabled={disabled}
        aria-haspopup="listbox"
        aria-expanded={open}
        className="flex w-full items-center gap-3 rounded-lg border border-border bg-card px-3.5 py-3 text-left transition-colors hover:border-primary/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:opacity-60"
      >
        <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-primary">
          <UserRound className="h-[18px] w-[18px]" />
        </span>
        <span className="flex flex-1 flex-col leading-tight">
          <span className="text-sm font-medium text-foreground">
            Select a profile
          </span>
          <span className="text-xs text-muted-foreground">
            One-click sign in as a student or counsellor
          </span>
        </span>
        <ChevronDown
          className={cn(
            "h-4 w-4 shrink-0 text-muted-foreground transition-transform",
            open && "rotate-180",
          )}
        />
      </button>

      {open && (
        <div
          role="listbox"
          className="absolute left-0 right-0 top-[calc(100%+8px)] z-50 overflow-hidden rounded-lg border border-border bg-popover p-1.5 shadow-soft-lg animate-in fade-in-0 zoom-in-95"
        >
          {groups.map((group, gi) => {
            const meta = ROLE_META[group.role];
            return (
              <div key={group.role}>
                {gi > 0 && <Separator className="my-1" />}
                <p className="px-2 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
                  {meta.label}s
                </p>
                {group.users.map((user) => (
                  <CredentialRow
                    key={user.email}
                    user={user}
                    isPending={pendingEmail === user.email}
                    onPick={() => {
                      setOpen(false);
                      onPick(user.email);
                    }}
                  />
                ))}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

function CredentialRow({
  user,
  isPending,
  onPick,
}: {
  user: SeededUser;
  isPending: boolean;
  onPick: () => void;
}) {
  return (
    <button
      type="button"
      role="option"
      aria-selected={false}
      onClick={onPick}
      className="group flex w-full items-center gap-3 rounded-md px-2 py-2 text-left transition-colors hover:bg-accent focus-visible:bg-accent focus-visible:outline-none"
    >
      <Avatar className="h-8 w-8">
        <AvatarFallback className="bg-primary/10 text-[11px] font-semibold text-primary">
          {initials(user.name)}
        </AvatarFallback>
      </Avatar>
      <span className="flex min-w-0 flex-1 flex-col leading-tight">
        <span className="truncate text-sm font-medium text-foreground">
          {user.name}
        </span>
        <span className="truncate text-xs text-muted-foreground">
          {user.email}
        </span>
      </span>
      {isPending ? (
        <Loader2 className="h-4 w-4 shrink-0 animate-spin text-primary" />
      ) : (
        <ArrowRight className="h-4 w-4 shrink-0 text-muted-foreground/50 transition-transform group-hover:translate-x-0.5 group-hover:text-primary" />
      )}
    </button>
  );
}
