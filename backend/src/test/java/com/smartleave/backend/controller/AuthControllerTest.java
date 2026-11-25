package com.smartleave.backend.controller;

import com.smartleave.backend.TestJwtSecret;
import com.smartleave.backend.config.SecurityConfig;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartleave.backend.dto.AuthResponse;
import com.smartleave.backend.dto.EmployeeResponse;
import com.smartleave.backend.dto.LoginRequest;
import com.smartleave.backend.dto.RegisterRequest;
import com.smartleave.backend.model.Role;
import com.smartleave.backend.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;
import org.springframework.context.annotation.Import;

@WebMvcTest(AuthController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class AuthControllerTest {

    private final String testPassword = UUID.randomUUID().toString();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @DynamicPropertySource
    static void configureJwtSecret(DynamicPropertyRegistry registry) {
        TestJwtSecret.register(registry);
    }

    @Test
    void registrationDoesNotAcceptManagerRoleFromRequest() throws Exception {
        when(authService.register(org.mockito.ArgumentMatchers.any(RegisterRequest.class)))
                .thenReturn(new EmployeeResponse(
                        1L,
                        "Alex Rivera",
                        "alex@example.com",
                        "Engineering",
                        Role.EMPLOYEE,
                        15,
                        10,
                        5,
                        null
                ));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alex Rivera",
                                  "email": "alex@example.com",
                                  "department": "Engineering",
                                  "password": "%s",
                                  "role": "MANAGER"
                                }
                                """.formatted(testPassword)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginEndpointReturnsBearerTokenResponse() throws Exception {
        when(authService.login(new LoginRequest("alex@example.com", testPassword)))
                .thenReturn(new AuthResponse(
                        "test-access-token",
                        "Bearer",
                        3600,
                        1L,
                        "alex@example.com",
                        Role.EMPLOYEE
                ));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alex@example.com",
                                  "password": "%s"
                                }
                                """.formatted(testPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("test-access-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void onlyPostLoginAndRegistrationRoutesArePublic() throws Exception {
        mockMvc.perform(get("/api/auth/login"))
                .andExpect(status().isUnauthorized());
    }
}
