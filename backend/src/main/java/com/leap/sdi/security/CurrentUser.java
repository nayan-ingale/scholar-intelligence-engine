package com.leap.sdi.security;

import com.leap.sdi.common.enums.Role;

/**
 * The authenticated principal (LLD §5): the role, the principal id (student/counsellor/manager id),
 * and a display name. Stored as the {@code Authentication} principal by {@link JwtAuthFilter}.
 */
public record CurrentUser(Role role, String principalId, String name) {
}
