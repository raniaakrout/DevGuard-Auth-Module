package net.devguard.auth.app.web;

import net.devguard.auth.app.security.SecurityConfig;
import net.devguard.auth.infra.Jwk;
import net.devguard.auth.infra.JwkSet;
import net.devguard.auth.service.api.CacheStatsService;
import net.devguard.auth.service.api.JwkService;
import net.devguard.auth.service.api.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the public JWKS discovery endpoint with the real security rules.
 */
@WebMvcTest(controllers = net.devguard.auth.ws.rest.JwkController.class)
@Import(SecurityConfig.class)
class JwkControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwkService jwkService;

    @MockBean
    private CacheStatsService cacheStatsService;

    @MockBean
    private TokenService tokenService;

    @Test
    void jwksIsPublicAndExposesOnlyPublicComponents() throws Exception {
        Jwk jwk = Jwk.builder()
                .kid("kid-1")
                .n("modulus-value")
                .e("AQAB")
                .build();
        when(jwkService.jwks()).thenReturn(JwkSet.builder().keys(List.of(jwk)).build());

        mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kid").value("kid-1"))
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].alg").value("RS256"))
                .andExpect(jsonPath("$.keys[0].use").value("sig"))
                .andExpect(jsonPath("$.keys[0].n").value("modulus-value"))
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }
}
