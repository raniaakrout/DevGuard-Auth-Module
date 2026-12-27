package net.devguard.auth.service.impl;

import net.devguard.auth.dal.api.PasswordResetTokenRepository;
import net.devguard.auth.dal.api.RefreshTokenRepository;
import net.devguard.auth.dal.api.UserRepository;
import net.devguard.auth.infra.RegisterRequest;
import net.devguard.auth.infra.Role;
import net.devguard.auth.infra.User;
import net.devguard.auth.service.api.NotificationService;
import net.devguard.auth.service.api.TokenService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AuthServiceImplTest {

    @Test
    void logoutRevokesRefreshTokensWithoutTouchingAnyCache() {
        UserRepository users = mock(UserRepository.class);
        RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
        TokenService tokenService = mock(TokenService.class);
        PasswordResetTokenRepository resetTokens = mock(PasswordResetTokenRepository.class);
        NotificationService notifications = mock(NotificationService.class);
        GoogleIdentityService google = mock(GoogleIdentityService.class);
        AuthServiceImpl service = new AuthServiceImpl(
                users, refreshTokens, resetTokens, tokenService, notifications, google);

        service.logout(7L);

        verify(refreshTokens).deleteByUserId(7L);
        verifyNoInteractions(tokenService);
    }

    @Test
    void registrationAlwaysCreatesAUserRole() {
        UserRepository users = mock(UserRepository.class);
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthServiceImpl service = new AuthServiceImpl(
                users,
                mock(RefreshTokenRepository.class),
                mock(PasswordResetTokenRepository.class),
                mock(TokenService.class),
                mock(NotificationService.class),
                mock(GoogleIdentityService.class));

        User created = service.register(RegisterRequest.builder()
                .email("alice@devguard.test")
                .username("alice")
                .password("password123")
                .build());

        assertEquals(Role.USER, created.getRole());
    }

    @Test
    void passwordResetForUnknownEmailSendsNothing() {
        UserRepository users = mock(UserRepository.class);
        when(users.findByEmail("unknown@devguard.test")).thenReturn(Optional.empty());
        NotificationService notifications = mock(NotificationService.class);

        AuthServiceImpl service = new AuthServiceImpl(
                users,
                mock(RefreshTokenRepository.class),
                mock(PasswordResetTokenRepository.class),
                mock(TokenService.class),
                notifications,
                mock(GoogleIdentityService.class));

        service.requestPasswordReset("unknown@devguard.test");

        verifyNoInteractions(notifications);
    }
}
