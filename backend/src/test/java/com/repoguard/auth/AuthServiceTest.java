package com.repoguard.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repoguard.contract.Role;
import com.repoguard.user.UserDto;
import com.repoguard.user.UserEntity;
import com.repoguard.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {

    @Test
    void registersAndLogsInUser() {
        UserRepository userRepo = mock(UserRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        JwtService jwtService = mock(JwtService.class);
        AuthService authService = new AuthService(userRepo, encoder, jwtService);

        when(userRepo.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepo.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDto registered = authService.register(new RegisterRequestDto("alice@example.com", "password123", "Alice"));
        assertEquals("alice@example.com", registered.email());
        assertEquals(Role.USER, registered.role());

        UserEntity stored = new UserEntity("alice@example.com", encoder.encode("password123"), "Alice", Role.USER);
        when(userRepo.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(stored));
        when(jwtService.generateToken(stored)).thenReturn("jwt-token");
        when(jwtService.getExpiresInSeconds()).thenReturn(3600L);

        AuthResponseDto login = authService.login(new LoginRequestDto("alice@example.com", "password123"));
        assertEquals("jwt-token", login.accessToken());

        assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequestDto("alice@example.com", "wrong-password")));
    }
}
