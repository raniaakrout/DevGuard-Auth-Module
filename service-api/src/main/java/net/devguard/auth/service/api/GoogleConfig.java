package net.devguard.auth.service.api;

/**
 * Public information the front needs to build the Google sign-in URL.
 * Never contains the client secret.
 */
public record GoogleConfig(String clientId, String redirectUri, boolean configured) {}
