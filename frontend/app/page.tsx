"use client";

/**
 * Root index — a thin router. Authenticated users go to their role home
 * (LLD §17); everyone else lands on /login. Renders a calm loader during the
 * brief redirect so there's never a blank flash.
 */

import * as React from "react";
import { useRouter } from "next/navigation";
import { Loader2 } from "lucide-react";

import { ROLE_HOME, useAuth } from "@/lib/auth";

export default function IndexPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading, role } = useAuth();

  React.useEffect(() => {
    if (isLoading) return;
    if (isAuthenticated && role) {
      router.replace(ROLE_HOME[role]);
    } else {
      router.replace("/login");
    }
  }, [isAuthenticated, isLoading, role, router]);

  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <Loader2 className="h-6 w-6 animate-spin text-primary" />
    </div>
  );
}
