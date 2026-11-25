package com.smartleave.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.Role;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class JwtTokenServiceTest {

    @Test
    void createsSignedTokenWithIdentityRoleAndExpiry() {
        byte[] secretBytes = new byte[32];
        new SecureRandom().nextBytes(secretBytes);
        SecretKey key = new SecretKeySpec(secretBytes, "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtTokenService tokenService = new JwtTokenService(encoder);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("smartleave"));

        Employee employee = new Employee(
                "Manager",
                "manager@example.com",
                "Engineering",
                Role.MANAGER,
                15,
                10,
                5
        );
        employee.setId(7L);

        Jwt decoded = decoder.decode(tokenService.createToken(employee));

        assertEquals("manager@example.com", decoded.getSubject());
        assertEquals("7", decoded.getClaimAsString("employeeId"));
        assertEquals("MANAGER", decoded.getClaimAsString("role"));
        assertTrue(decoded.getExpiresAt().isAfter(decoded.getIssuedAt()));
    }
}
