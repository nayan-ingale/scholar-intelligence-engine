/**
 * Security — Wave 2 (owned by another agent). LLD §5/§15:
 * JwtService · JwtAuthFilter · CurrentUser(role, principalId, name); role gates wired into
 * {@code config.SecurityConfig} (which currently permits all + enables CORS).
 *
 * <p>Foundation phase intentionally leaves this package empty (this marker only).
 */
package com.leap.sie.security;
