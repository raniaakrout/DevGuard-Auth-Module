package net.devguard.auth.app.web;

import net.devguard.auth.app.exception.GlobalExceptionHandler;
import net.devguard.auth.app.security.SecurityConfig;
import net.devguard.auth.infra.User;
import net.devguard.auth.infra.UserLookupResult;
import net.devguard.auth.infra.exception.RateLimitedException;
import net.devguard.auth.service.api.CacheStatsService;
import net.devguard.auth.service.api.JwkService;
import net.devguard.auth.service.api.TokenService;
import net.devguard.auth.service.api.UserLookupService;
import net.devguard.auth.ws.rest.UserController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * REST contract of POST /api/users/lookup, as agreed with AMI 1:
 * 200 even when nothing matches, 400 for empty/>50/malformed, 401 without a
 * JWT, 429 above the rate limit.
 */
@WebMvcTest(controllers = UserController.class)
@Import({SecurityConfig.class, UserController.class, GlobalExceptionHandler.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TokenService tokenService;

    @MockBean
    private UserLookupService userLookupService;

    @MockBean
    private JwkService jwkService;

    @MockBean
    private CacheStatsService cacheStatsService;

    private static User user(long id, String email) {
        return User.builder()
                .id(id)
                .email(email)
                .username("alice")
                .enabled(true)
                .build();
    }

    @Test
    void anonymousRequestIsRejected() throws Exception {
        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":[\"alice@devguard.test\"]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void returnsFoundAccountsAndEchoesNotFound() throws Exception {
        when(userLookupService.lookupByEmails(List.of("alice@devguard.test", "ghost@devguard.test")))
                .thenReturn(new UserLookupResult(
                        List.of(user(12L, "alice@devguard.test")),
                        List.of("ghost@devguard.test")));

        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":[\"alice@devguard.test\",\"ghost@devguard.test\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users[0].id").value(12))
                .andExpect(jsonPath("$.users[0].email").value("alice@devguard.test"))
                .andExpect(jsonPath("$.users[0].username").value("alice"))
                .andExpect(jsonPath("$.users[0].enabled").value(true))
                .andExpect(jsonPath("$.notFound[0]").value("ghost@devguard.test"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void noMatchStillReturnsOk() throws Exception {
        when(userLookupService.lookupByEmails(List.of("ghost@devguard.test")))
                .thenReturn(new UserLookupResult(List.of(), List.of("ghost@devguard.test")));

        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":[\"ghost@devguard.test\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users").isEmpty())
                .andExpect(jsonPath("$.notFound[0]").value("ghost@devguard.test"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void emptyEmailListIsRejected() throws Exception {
        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "USER")
    void moreThanFiftyEmailsIsRejected() throws Exception {
        StringBuilder emails = new StringBuilder();
        for (int i = 0; i < 51; i++) {
            if (i > 0) {
                emails.append(',');
            }
            emails.append("\"user").append(i).append("@devguard.test\"");
        }

        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":[" + emails + "]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "USER")
    void malformedJsonIsRejected() throws Exception {
        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":["))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "USER")
    void rateLimitAnswers429WithRetryAfter() throws Exception {
        when(userLookupService.lookupByEmails(anyList()))
                .thenThrow(new RateLimitedException("Rate limit exceeded for user lookup", 60));

        mockMvc.perform(post("/users/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emails\":[\"alice@devguard.test\"]}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.errorCode").value("RATE_LIMITED"));
    }
}
