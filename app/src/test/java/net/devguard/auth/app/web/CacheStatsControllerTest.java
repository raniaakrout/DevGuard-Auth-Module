package net.devguard.auth.app.web;

import net.devguard.auth.app.security.SecurityConfig;
import net.devguard.auth.infra.CacheStatsSnapshot;
import net.devguard.auth.service.api.CacheStatsService;
import net.devguard.auth.service.api.JwkService;
import net.devguard.auth.service.api.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that JWK cache statistics are restricted to administrators.
 */
@WebMvcTest(controllers = net.devguard.auth.ws.rest.CacheStatsController.class)
@Import(SecurityConfig.class)
class CacheStatsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CacheStatsService cacheStatsService;

    @MockBean
    private JwkService jwkService;

    @MockBean
    private TokenService tokenService;

    @Test
    void anonymousRequestIsRejected() throws Exception {
        mockMvc.perform(get("/admin/cache/jwk/stats"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void regularUserIsForbidden() throws Exception {
        mockMvc.perform(get("/admin/cache/jwk/stats"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminReadsStats() throws Exception {
        when(cacheStatsService.snapshot()).thenReturn(CacheStatsSnapshot.builder()
                .hitCount(3)
                .missCount(1)
                .hitRate(0.75)
                .loadCount(1)
                .evictionCount(0)
                .estimatedSize(1)
                .build());

        mockMvc.perform(get("/admin/cache/jwk/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hitCount").value(3))
                .andExpect(jsonPath("$.missCount").value(1))
                .andExpect(jsonPath("$.hitRate").value(0.75))
                .andExpect(jsonPath("$.loadCount").value(1))
                .andExpect(jsonPath("$.estimatedSize").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminClearsCache() throws Exception {
        mockMvc.perform(post("/admin/cache/jwk/clear"))
                .andExpect(status().isNoContent());

        verify(cacheStatsService).clear();
    }
}
