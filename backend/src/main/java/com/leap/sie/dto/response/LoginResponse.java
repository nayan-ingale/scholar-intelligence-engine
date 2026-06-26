package com.leap.sdi.dto.response;

import com.leap.sdi.common.enums.Role;

/** Auth result (LLD §8): {token, role, userId, name}. Mirrors the FE {@code AuthSession}. */
public record LoginResponse(
        String token,
        Role role,
        String userId,
        String name
) {
}
