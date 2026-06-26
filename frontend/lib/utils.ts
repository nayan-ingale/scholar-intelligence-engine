import { type ClassValue, clsx } from "clsx";
import { twMerge } from "tailwind-merge";

/**
 * cn — merge conditional class names and de-dupe Tailwind utility conflicts.
 * The single styling helper every component (shadcn + custom) routes through.
 */
export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}
