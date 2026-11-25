package com.smartleave.backend;

import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.test.context.DynamicPropertyRegistry;

public final class TestJwtSecret {

    private TestJwtSecret() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        String encodedKey = Base64.getEncoder().encodeToString(key);
        registry.add("smartleave.jwt.secret", () -> encodedKey);
    }
}
