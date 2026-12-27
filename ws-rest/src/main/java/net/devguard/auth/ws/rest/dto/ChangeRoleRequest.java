package net.devguard.auth.ws.rest.dto;

import jakarta.validation.constraints.NotNull;
import net.devguard.auth.infra.Role;

/** Body of PATCH /api/admin/users/{id}/role. */
public record ChangeRoleRequest(@NotNull(message = "Role is required") Role role) {}
