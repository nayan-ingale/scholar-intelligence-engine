package com.leap.sie.common;

import java.util.UUID;

/** ID generation utility. Entities assign a short unique String id in {@code @PrePersist}. */
public final class Ids {

    private Ids() {
    }

    /** A short, unique id (32-char UUID hex, no dashes). */
    public static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
