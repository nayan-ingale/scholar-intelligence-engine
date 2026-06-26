"use client";

/**
 * Shared motion primitives (framer-motion) — the single source of tasteful,
 * restrained animation for the whole app. Wave-2 pages compose these instead
 * of hand-rolling transitions, so motion stays consistent and premium:
 *   • <PageTransition>  page-level fade + gentle slide-up
 *   • <FadeIn>          one element fades/slides in (optional delay)
 *   • <Stagger>/<StaggerItem>  list entrance with a staggered cascade
 *   • <AnimatedNumber>  smoothly tweens a number (gauges, metrics)
 *
 * Easing is a soft cubic-bezier; durations are short (200–450ms). Respects
 * prefers-reduced-motion via framer-motion's built-in reduced-motion handling.
 */

import * as React from "react";
import {
  motion,
  useMotionValue,
  useTransform,
  animate,
  type Variants,
  type HTMLMotionProps,
} from "framer-motion";

const EASE = [0.22, 1, 0.36, 1] as const;

export const pageVariants: Variants = {
  hidden: { opacity: 0, y: 10 },
  visible: {
    opacity: 1,
    y: 0,
    transition: { duration: 0.45, ease: EASE, when: "beforeChildren" },
  },
};

export const fadeInVariants: Variants = {
  hidden: { opacity: 0, y: 8 },
  visible: { opacity: 1, y: 0, transition: { duration: 0.35, ease: EASE } },
};

export const staggerVariants: Variants = {
  hidden: { opacity: 0 },
  visible: {
    opacity: 1,
    transition: { staggerChildren: 0.06, delayChildren: 0.04 },
  },
};

export const staggerItemVariants: Variants = {
  hidden: { opacity: 0, y: 12 },
  visible: { opacity: 1, y: 0, transition: { duration: 0.4, ease: EASE } },
};

/** Wrap a page body for a consistent enter animation. */
export function PageTransition({
  children,
  className,
  ...props
}: HTMLMotionProps<"div">) {
  return (
    <motion.div
      initial="hidden"
      animate="visible"
      variants={pageVariants}
      className={className}
      {...props}
    >
      {children}
    </motion.div>
  );
}

/** Single element fade/slide-in, with an optional delay (seconds). */
export function FadeIn({
  children,
  delay = 0,
  className,
  ...props
}: HTMLMotionProps<"div"> & { delay?: number }) {
  return (
    <motion.div
      initial="hidden"
      animate="visible"
      variants={fadeInVariants}
      transition={{ duration: 0.35, ease: EASE, delay }}
      className={className}
      {...props}
    >
      {children}
    </motion.div>
  );
}

/** Container that staggers its <StaggerItem> children on entrance. */
export function Stagger({
  children,
  className,
  ...props
}: HTMLMotionProps<"div">) {
  return (
    <motion.div
      initial="hidden"
      animate="visible"
      variants={staggerVariants}
      className={className}
      {...props}
    >
      {children}
    </motion.div>
  );
}

export function StaggerItem({
  children,
  className,
  ...props
}: HTMLMotionProps<"div">) {
  return (
    <motion.div
      variants={staggerItemVariants}
      className={className}
      {...props}
    >
      {children}
    </motion.div>
  );
}

/**
 * Tween a number from its previous value to `value` (e.g. readiness gauge,
 * revenue counters). Renders a <span> with tabular figures.
 */
export function AnimatedNumber({
  value,
  duration = 1,
  format = (n) => Math.round(n).toString(),
  className,
}: {
  value: number;
  duration?: number;
  format?: (n: number) => string;
  className?: string;
}) {
  const mv = useMotionValue(0);
  const rounded = useTransform(mv, (latest) => format(latest));
  const [display, setDisplay] = React.useState(() => format(0));

  React.useEffect(() => {
    const controls = animate(mv, value, { duration, ease: EASE });
    const unsub = rounded.on("change", (v) => setDisplay(v));
    return () => {
      controls.stop();
      unsub();
    };
  }, [value, duration, mv, rounded]);

  return <span className={className}>{display}</span>;
}
