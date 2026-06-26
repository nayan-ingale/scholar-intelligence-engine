package com.leap.sie.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Seeded login — email only, no password (LLD §15). */
public record LoginRequest(
        @NotBlank @Email String email
) {
}
