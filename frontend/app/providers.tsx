"use client";

/**
 * App-wide client providers, composed once at the root (LLD §16/§18):
 *   QueryClientProvider (TanStack server state)
 *     └ ThemeProvider (next-themes — light by default; tokens support dark)
 *         └ AuthProvider (session + role-switcher)
 *             └ TooltipProvider (radix tooltips)
 *                 └ {app} + <Toaster/> (sonner)
 *
 * QueryClient is created lazily in state so it's stable per browser session
 * and never shared across requests on the server.
 */

import * as React from "react";
import {
  QueryClient,
  QueryClientProvider,
} from "@tanstack/react-query";
import { ThemeProvider } from "next-themes";

import { AuthProvider } from "@/lib/auth";
import { Toaster } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";

export function Providers({ children }: { children: React.ReactNode }) {
  const [queryClient] = React.useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 30_000,
            retry: 1,
            refetchOnWindowFocus: false,
          },
        },
      }),
  );

  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider
        attribute="class"
        defaultTheme="light"
        forcedTheme="light"
        enableSystem={false}
        disableTransitionOnChange
      >
        <AuthProvider>
          <TooltipProvider delayDuration={200}>
            {children}
            <Toaster position="top-right" richColors closeButton />
          </TooltipProvider>
        </AuthProvider>
      </ThemeProvider>
    </QueryClientProvider>
  );
}
