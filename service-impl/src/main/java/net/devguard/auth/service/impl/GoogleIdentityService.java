package net.devguard.auth.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.infra.exception.AuthException;
import net.devguard.auth.service.api.GoogleAuthService;
import net.devguard.auth.service.api.GoogleConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * Verifies a Google authorization code through Google's own token endpoints.
 *
 * Google proves the identity; this class never creates a JWT. The JWT is
 * issued afterwards by AuthServiceImpl, with auth_guard's own private key.
 */
@Component
@Slf4j
public class GoogleIdentityService implements GoogleAuthService {

    public record GoogleIdentity(String sub, String email) {}

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.google.client-id:}")
    private String clientId;

    @Value("${app.google.client-secret:}")
    private String clientSecret;

    @Value("${app.google.redirect-uri:http://100.79.192.55:4201/oauth2/callback}")
    private String redirectUri;

    @Override
    public GoogleConfig config() {
        return new GoogleConfig(clientId(), redirectUri, isConfigured());
    }

    /** The front uses this to build the Google URL, and must use the same redirect URI. */
    public boolean isConfigured() {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }

    public String clientId() {
        return clientId == null ? "" : clientId;
    }

    public String redirectUri() {
        return redirectUri;
    }

    /** Exchange the code and return the verified Google identity. */
    public GoogleIdentity verify(String code) {
        if (!isConfigured()) {
            throw new AuthException("Google sign-in is not configured", "GOOGLE_NOT_CONFIGURED");
        }
        if (code == null || code.isBlank()) {
            throw new AuthException("Missing Google authorization code", "GOOGLE_CODE_MISSING");
        }

        String idToken = exchangeCodeForIdToken(code);
        return readVerifiedIdentity(idToken);
    }

    private String exchangeCodeForIdToken(String code) {
        String form = "code=" + enc(code)
                + "&client_id=" + enc(clientId)
                + "&client_secret=" + enc(clientSecret)
                + "&redirect_uri=" + enc(redirectUri)
                + "&grant_type=authorization_code";

        HttpRequest request = HttpRequest.newBuilder(URI.create("https://oauth2.googleapis.com/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        HttpResponse<String> response = send(request);
        if (response.statusCode() != 200) {
            log.warn("Google token exchange failed with status {}", response.statusCode());
            throw new AuthException("Google token exchange failed", "GOOGLE_TOKEN_EXCHANGE_FAILED");
        }

        String idToken = parse(response.body()).path("id_token").asText(null);
        if (idToken == null || idToken.isBlank()) {
            throw new AuthException("Google did not return an id_token", "GOOGLE_TOKEN_EXCHANGE_FAILED");
        }
        return idToken;
    }

    /**
     * tokeninfo is called by Google over HTTPS: Google verifies the signature,
     * expiry and issuer. We still check the audience and email verification
     * ourselves, because those must match OUR OAuth client.
     */
    private GoogleIdentity readVerifiedIdentity(String idToken) {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + enc(idToken)))
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        if (response.statusCode() != 200) {
            log.warn("Google id_token verification failed with status {}", response.statusCode());
            throw new AuthException("Google id_token is invalid", "GOOGLE_TOKEN_INVALID");
        }

        JsonNode claims = parse(response.body());
        String audience = claims.path("aud").asText("");
        if (!clientId.equals(audience)) {
            throw new AuthException("Google token audience mismatch", "GOOGLE_TOKEN_INVALID");
        }
        if (!Boolean.parseBoolean(claims.path("email_verified").asText("false"))) {
            throw new AuthException("Google email is not verified", "GOOGLE_TOKEN_INVALID");
        }

        String email = claims.path("email").asText("");
        String sub = claims.path("sub").asText("");
        if (email.isBlank() || sub.isBlank()) {
            throw new AuthException("Google token is missing email or sub", "GOOGLE_TOKEN_INVALID");
        }
        return new GoogleIdentity(sub, email);
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new AuthException("Google service is unreachable", "GOOGLE_UNAVAILABLE", e);
        }
    }

    private JsonNode parse(String body) {
        try {
            return mapper.readTree(body);
        } catch (IOException e) {
            throw new AuthException("Invalid Google response", "GOOGLE_RESPONSE_INVALID", e);
        }
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
