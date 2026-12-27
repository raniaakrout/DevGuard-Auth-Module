package net.devguard.auth.app.web;

import net.devguard.auth.app.security.SecurityConfig;
import net.devguard.auth.infra.Role;
import net.devguard.auth.infra.User;
import net.devguard.auth.service.api.AuthService;
import net.devguard.auth.service.api.CacheStatsService;
import net.devguard.auth.service.api.GoogleAuthService;
import net.devguard.auth.service.api.JwkService;
import net.devguard.auth.service.api.TokenService;
import net.devguard.auth.ws.rest.AuthController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Guards the single-validation rule: the access token is verified exactly
 * once per request, by the security filter. Controllers must reuse the
 * principal it produces instead of parsing the Authorization header again.
 */
@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, AuthController.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TokenService tokenService;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwkService jwkService;

    @MockBean
    private CacheStatsService cacheStatsService;

    @MockBean
    private GoogleAuthService googleAuthService;

    @Test
    void accessTokenIsVerifiedExactlyOncePerRequest() throws Exception {
        when(tokenService.extractTokenFromHeader("Bearer jwt")).thenReturn("jwt");
        when(tokenService.validateAccessToken("jwt")).thenReturn(User.builder()
                .id(7L)
                .email("alice@devguard.test")
                .username("alice")
                .role(Role.USER)
                .enabled(true)
                .build());

        mockMvc.perform(get("/auth/me").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));

        verify(tokenService, times(1)).validateAccessToken(anyString());
    }

    @Test
    void logoutUsesTheAuthenticatedPrincipalWithoutReValidating() throws Exception {
        when(tokenService.extractTokenFromHeader("Bearer jwt")).thenReturn("jwt");
        when(tokenService.validateAccessToken("jwt")).thenReturn(User.builder()
                .id(7L)
                .email("alice@devguard.test")
                .username("alice")
                .role(Role.USER)
                .enabled(true)
                .build());

        mockMvc.perform(post("/auth/logout").header("Authorization", "Bearer jwt"))
                .andExpect(status().isNoContent());

        verify(tokenService, times(1)).validateAccessToken(anyString());
        verify(authService).logout(7L);
    }
}
