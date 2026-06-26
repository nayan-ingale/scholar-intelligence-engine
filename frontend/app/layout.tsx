import type { Metadata, Viewport } from "next";
import { Sora, Plus_Jakarta_Sans, JetBrains_Mono } from "next/font/google";
import "./globals.css";

import { Providers } from "./providers";
import { AppShell } from "@/components/app-shell";

/**
 * Typography (premium, deliberately NOT Inter-as-default):
 *   • Display / headings — "Sora": a confident geometric grotesk.
 *   • Body              — "Plus Jakarta Sans": clean, readable, modern.
 *   • Mono              — "JetBrains Mono": for tokens / metrics / code.
 * Exposed as CSS vars consumed by tailwind.config.ts fontFamily.
 */
const display = Sora({
  subsets: ["latin"],
  variable: "--font-display",
  weight: ["500", "600", "700"],
  display: "swap",
});

const body = Plus_Jakarta_Sans({
  subsets: ["latin"],
  variable: "--font-sans",
  weight: ["400", "500", "600", "700"],
  display: "swap",
});

const mono = JetBrains_Mono({
  subsets: ["latin"],
  variable: "--font-mono",
  weight: ["400", "500"],
  display: "swap",
});

export const metadata: Metadata = {
  title: {
    default: "Scholar Decision Intelligence",
    template: "%s · Scholar Decision Intelligence",
  },
  description:
    "An AI decision layer for the Leap student funnel — one student conversation powers intelligence across the org.",
};

export const viewport: Viewport = {
  themeColor: "#0E766E",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html
      lang="en"
      suppressHydrationWarning
      className={`${display.variable} ${body.variable} ${mono.variable}`}
    >
      <body className="font-sans">
        <Providers>
          <AppShell>{children}</AppShell>
        </Providers>
      </body>
    </html>
  );
}
