"use client";

/**
 * AppShell — the persistent chrome wrapping every authenticated page:
 *   [ DemoBar (hidden unless NEXT_PUBLIC_DEMO_TOOLS=true) ]
 *   [ TopNav  (role-aware; hidden on /login & when logged out) ]
 *   [ <main> page content on the warm app canvas ]
 *
 * On /login the chrome self-hides (TopNav returns null) so the login screen
 * renders edge-to-edge. AuthGuard handles redirecting the unauthenticated.
 */

import * as React from "react";
import { usePathname } from "next/navigation";

import { cn } from "@/lib/utils";
import { AuthGuard } from "@/components/auth-guard";
import { DemoBar } from "@/components/demo-bar";
import { TopNav } from "@/components/top-nav";

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const isLogin = pathname === "/login";

  return (
    <AuthGuard>
      <div className="flex min-h-screen flex-col bg-app-canvas">
        {!isLogin && <DemoBar />}
        <TopNav />
        <main className={cn("flex-1", !isLogin && "mx-auto w-full max-w-7xl")}>
          {children}
        </main>
      </div>
    </AuthGuard>
  );
}
