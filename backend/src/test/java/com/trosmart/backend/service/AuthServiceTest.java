package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.LoginRequest;
import com.trosmart.backend.entity.Role;
import com.trosmart.backend.entity.User;
import com.trosmart.backend.repository.RoleRepository;
import com.trosmart.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    public void testLoginWithWrongPasswordThrowsException() {
        // Fetch a seeded role, e.g., 'tenant' or create/retrieve default
        Role role = roleRepository.findByName("tenant")
                .orElseGet(() -> roleRepository.save(Role.builder().name("tenant").description("Tenant Role").build()));

        // Create and save a user with an encrypted password
        String email = "test.login.wrong@example.com";
        String plainPassword = "correctPassword123";
        String wrongPassword = "wrongPassword123";

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(plainPassword))
                .fullName("Test User")
                .role(role)
                .build();
        userRepository.save(user);

        // Prepare request
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(wrongPassword);

        // Verify that authentication failure throws RuntimeException
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            authService.login(req);
        });

        assertEquals("Email hoặc mật khẩu không đúng", exception.getMessage());
    }

    @Test
    public void testLoginEmptyEmail() {
        LoginRequest req = new LoginRequest();
        req.setEmail(""); // Empty email
        req.setPassword("somePassword");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            authService.login(req);
        });
        assertTrue(exception.getMessage().contains("Email không được để trống") || exception.getMessage().contains("email required"));
    }

    @Test
    public void testLoginNullPassword() {
        LoginRequest req = new LoginRequest();
        req.setEmail("valid@example.com");
        req.setPassword(null); // Null password

        assertThrows(RuntimeException.class, () -> {
            authService.login(req);
        });
    }

    @Test
    public void testLoginWithValidCredentials() {
        // EP-AUTH-01: Valid credentials
        Role role = roleRepository.findByName("tenant")
                .orElseGet(() -> roleRepository.save(Role.builder().name("tenant").description("Tenant Role").build()));

        String email = "valid.user@example.com";
        String plainPassword = "correctPassword123";

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(plainPassword))
                .fullName("Valid Tenant")
                .role(role)
                .build();
        userRepository.save(user);

        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(plainPassword);

        com.trosmart.backend.dto.response.AuthResponse response = authService.login(req);
        assertNotNull(response);
        assertNotNull(response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(email, response.getUser().getEmail());
    }

    @Test
    public void testLoginWithNonExistentEmail() {
        // EP-AUTH-03: Non-existent email
        LoginRequest req = new LoginRequest();
        req.setEmail("nonexistent.user@example.com");
        req.setPassword("anyPassword");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            authService.login(req);
        });

        assertEquals("Email hoặc mật khẩu không đúng", exception.getMessage());
    }

    @Test
    public void testLoginWithMalformedEmail() {
        // EP-AUTH-04: Malformed email format
        LoginRequest req = new LoginRequest();
        req.setEmail("notanemail");
        req.setPassword("anyPassword");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            authService.login(req);
        });

        assertEquals("Email không đúng định dạng", exception.getMessage());
    }
}
