package net.devguard.auth.ws.rest.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/auth/oauth2/google. */
public record GoogleLoginRequest(@NotBlank(message = "Code is required") String code) {}
