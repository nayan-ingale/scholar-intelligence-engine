"use client";

/**
 * Role-aware top navigation (LLD §16/§17).
 * =============================================================================
 *  • Shows only the links the current role can reach:
 *      STUDENT    → Explore · Booking
 *      COUNSELLOR → Daily Brief · Workspace
 *  • Hidden entirely on /login and when unauthenticated.
 *  • The demo persona-switcher ("View As") lets a presenter flip STUDENT ⇄
 *    COUNSELLOR without re-login — but it renders ONLY in demo mode
 *    (NEXT_PUBLIC_DEMO_TOOLS=true). In the default production feel a logged-in
 *    user sees a real product: no "View As", no persona controls. Logout always
 *    shows.
 *
 * The switcher is a lightweight, dependency-free popover (useState + a
 * positioned panel) — no extra primitive needed.
 */

import * as React from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  Bookmark,
  Check,
  ChevronDown,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Sparkles,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { useExplore } from "@/lib/queries";
import { ROLE_HOME, SEEDED_USERS, useAuth } from "@/lib/auth";
import { DEMO_TOOLS_ENABLED } from "@/components/demo-bar";
import type { Role } from "@/lib/types";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";

type NavLink = { href: string; label: string };

const LINKS_BY_ROLE: Record<Role, NavLink[]> = {
  STUDENT: [
    { href: "/explore", label: "Explore" },
    { href: "/booking", label: "Booking" },
  ],
  COUNSELLOR: [
    { href: "/brief", label: "Daily Brief" },
    { href: "/workspace", label: "Workspace" },
  ],
};

const ROLE_LABEL: Record<Role, string> = {
  STUDENT: "Student",
  COUNSELLOR: "Counsellor",
};

function initials(name: string | null): string {
  if (!name) return "··";
  return name
    .split(" ")
    .map((p) => p[0])
    .filter(Boolean)
    .slice(0, 2)
    .join("")
    .toUpperCase();
}

export function TopNav() {
  const pathname = usePathname();
  const router = useRouter();
  const { isAuthenticated, role, name, logout, switchUser } = useAuth();

  // Never render the chrome on the login screen or before auth.
  if (pathname === "/login" || !isAuthenticated || !role) return null;

  const links = LINKS_BY_ROLE[role] ?? [];

  return (
    <header className="sticky top-0 z-40 border-b border-border/80 bg-card/85 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-7xl items-center gap-6 px-4 sm:px-6">
        {/* Brand */}
        <Link
          href={ROLE_HOME[role]}
          className="flex items-center gap-2.5 outline-none"
        >
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-primary text-primary-foreground shadow-soft-sm">
            <Sparkles className="h-5 w-5" />
          </span>
          <span className="flex flex-col leading-none">
            <span className="font-display text-[15px] font-semibold tracking-tight text-foreground">
              Scholar
            </span>
            <span className="text-[11px] font-medium uppercase tracking-[0.14em] text-muted-foreground">
              Decision Intelligence
            </span>
          </span>
        </Link>

        {/* Primary links */}
        <nav className="hidden items-center gap-1 md:flex">
          {links.map((link) => {
            const active =
              pathname === link.href ||
              (link.href !== "/" && pathname.startsWith(link.href));
            return (
              <Link
                key={link.href}
                href={link.href}
                className={cn(
                  "rounded-md px-3 py-2 text-sm font-medium transition-colors",
                  active
                    ? "bg-accent text-accent-foreground"
                    : "text-muted-foreground hover:bg-accent/60 hover:text-foreground",
                )}
              >
                {link.label}
              </Link>
            );
          })}
        </nav>

        {/* Right cluster: shortlist (students) + persona switcher (demo) + user */}
        <div className="ml-auto flex items-center gap-3">
          {/* Students get a quick jump to their saved universities, with a
              live count badge. Rendered only for STUDENT so the explore query
              never fires for counsellors. */}
          {role === "STUDENT" && <ShortlistNavButton />}

          {/* DEMO-ONLY: the "View As" persona switcher renders only when demo
              tools are enabled. In the default production feel a logged-in user
              sees a real product with no persona controls. */}
          {DEMO_TOOLS_ENABLED && (
            <RoleSwitcher
              currentRole={role}
              onPick={async (email) => {
                const next = await switchUser(email);
                router.push(ROLE_HOME[next.role]);
              }}
            />
          )}

          <div className="hidden items-center gap-2.5 sm:flex">
            <Avatar className="h-9 w-9 border border-border">
              <AvatarFallback className="bg-primary/10 text-primary">
                {initials(name)}
              </AvatarFallback>
            </Avatar>
            <div className="flex flex-col leading-tight">
              <span className="text-sm font-medium text-foreground">
                {name}
              </span>
              <span className="text-xs text-muted-foreground">
                {ROLE_LABEL[role]}
              </span>
            </div>
          </div>

          <Button
            variant="ghost"
            size="icon"
            aria-label="Log out"
            onClick={() => {
              logout();
              router.push("/login");
            }}
          >
            <LogOut className="h-4 w-4" />
          </Button>
        </div>
      </div>

      {/* Mobile links */}
      {links.length > 0 && (
        <nav className="flex items-center gap-1 overflow-x-auto px-4 pb-2 md:hidden">
          {links.map((link) => {
            const active =
              pathname === link.href ||
              (link.href !== "/" && pathname.startsWith(link.href));
            return (
              <Link
                key={link.href}
                href={link.href}
                className={cn(
                  "whitespace-nowrap rounded-md px-3 py-1.5 text-sm font-medium transition-colors",
                  active
                    ? "bg-accent text-accent-foreground"
                    : "text-muted-foreground hover:bg-accent/60",
                )}
              >
                {link.label}
              </Link>
            );
          })}
        </nav>
      )}
    </header>
  );
}

/** Bookmark icon → /shortlist, with a live count badge (STUDENT only). */
function ShortlistNavButton() {
  const pathname = usePathname();
  const explore = useExplore({});
  const count = explore.data?.shortlist?.length ?? 0;
  const active = pathname.startsWith("/shortlist");

  return (
    <Link
      href="/shortlist"
      aria-label={count > 0 ? `Your shortlist (${count})` : "Your shortlist"}
      className={cn(
        "relative inline-flex h-9 w-9 items-center justify-center rounded-md transition-colors",
        active
          ? "bg-accent text-accent-foreground"
          : "text-muted-foreground hover:bg-accent/60 hover:text-foreground",
      )}
    >
      <Bookmark className={cn("h-[18px] w-[18px]", active && "fill-current")} />
      {count > 0 && (
        <span className="absolute -right-1 -top-1 inline-flex h-4 min-w-4 items-center justify-center rounded-full bg-primary px-1 text-[10px] font-semibold tabular-nums text-primary-foreground">
          {count}
        </span>
      )}
    </Link>
  );
}

function RoleSwitcher({
  currentRole,
  onPick,
}: {
  currentRole: Role;
  onPick: (email: string) => void | Promise<void>;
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
    document.addEventListener("mousedown", onDocClick);
    return () => document.removeEventListener("mousedown", onDocClick);
  }, [open]);

  return (
    <div ref={ref} className="relative">
      <Button
        variant="outline"
        size="sm"
        className="gap-1.5"
        onClick={() => setOpen((v) => !v)}
        aria-haspopup="menu"
        aria-expanded={open}
      >
        <LayoutDashboard className="h-3.5 w-3.5" />
        <span className="hidden sm:inline">View as</span>
        <Badge variant="secondary" className="px-1.5 py-0 text-[10px]">
          {ROLE_LABEL[currentRole]}
        </Badge>
        <ChevronDown
          className={cn(
            "h-3.5 w-3.5 transition-transform",
            open && "rotate-180",
          )}
        />
      </Button>

      {open && (
        <div
          role="menu"
          className="absolute right-0 top-[calc(100%+8px)] z-50 w-64 overflow-hidden rounded-lg border border-border bg-popover p-1.5 shadow-soft-lg animate-in fade-in-0 zoom-in-95"
        >
          <p className="flex items-center gap-1.5 px-2 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
            <GraduationCap className="h-3.5 w-3.5" />
            Switch demo persona
          </p>
          {SEEDED_USERS.map((user) => {
            const active = user.role === currentRole;
            return (
              <button
                key={user.email}
                role="menuitem"
                onClick={() => {
                  setOpen(false);
                  void onPick(user.email);
                }}
                className={cn(
                  "flex w-full items-center gap-2.5 rounded-md px-2 py-2 text-left text-sm transition-colors hover:bg-accent",
                  active && "bg-accent/60",
                )}
              >
                <Avatar className="h-7 w-7">
                  <AvatarFallback className="bg-secondary text-[11px]">
                    {initials(user.name)}
                  </AvatarFallback>
                </Avatar>
                <span className="flex flex-1 flex-col leading-tight">
                  <span className="font-medium text-foreground">
                    {user.name}
                  </span>
                  <span className="text-xs text-muted-foreground">
                    {ROLE_LABEL[user.role]}
                  </span>
                </span>
                {active && <Check className="h-4 w-4 text-primary" />}
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
