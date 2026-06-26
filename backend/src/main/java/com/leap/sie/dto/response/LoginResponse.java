package com.leap.sie.dto.response;

import com.leap.sie.common.enums.Role;

/** Auth result (LLD §8): {token, role, userId, name}. Mirrors the FE {@code AuthSession}. */
public record LoginResponse(
        String token,
        Role role,
        String userId,
        String name
) {
}
