"use client";

/**
 * AuthGuard — client-side route protection (LLD §15).
 * Redirects unauthenticated users to /login for everything except /login
 * itself. Renders a calm full-screen loader while the persisted session is
 * being read from storage (avoids a flash of redirect on refresh).
 *
 * This is intentionally lightweight client-side gating suited to the demo; the
 * real authorization boundary is the backend's JwtAuthFilter / SecurityConfig.
 */

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { Loader2 } from "lucide-react";

import { useAuth } from "@/lib/auth";

const PUBLIC_PATHS = new Set(["/login"]);

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { isAuthenticated, isLoading } = useAuth();

  const isPublic = PUBLIC_PATHS.has(pathname);

  React.useEffect(() => {
    if (isLoading) return;
    if (!isAuthenticated && !isPublic) {
      router.replace("/login");
    }
  }, [isAuthenticated, isLoading, isPublic, router]);

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-app-canvas">
        <Loader2 className="h-6 w-6 animate-spin text-primary" />
      </div>
    );
  }

  // Avoid rendering protected content for a frame before the redirect lands.
  if (!isAuthenticated && !isPublic) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-app-canvas">
        <Loader2 className="h-6 w-6 animate-spin text-primary" />
      </div>
    );
  }

  return <>{children}</>;
}
