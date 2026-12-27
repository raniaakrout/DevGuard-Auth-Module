package net.devguard.auth.ws.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.devguard.auth.infra.User;
import net.devguard.auth.infra.UserLookupResult;
import net.devguard.auth.service.api.UserLookupService;
import net.devguard.auth.ws.rest.dto.UserLookupRequest;
import net.devguard.auth.ws.rest.dto.UserLookupResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Batch email lookup for other modules (AMI 1): verifies that a member
 * exists in the login module before it is added to a team/project.
 *
 * Any authenticated caller can use it (no ADMIN role); the endpoint is
 * rate limited and capped at 50 emails per call.
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "User Lookup API", description = "Check which emails own an account")
public class UserController {

    private final UserLookupService userLookupService;

    @Operation(
            summary = "Check which of the given emails exist",
            description = "Case-insensitive, trimmed, duplicates deduplicated. "
                    + "200 even when nothing matches; 400 for an empty list or more than 50 emails; "
                    + "429 when the rate limit is exceeded.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/lookup")
    public ResponseEntity<UserLookupResponse> lookup(@Valid @RequestBody UserLookupRequest request) {
        UserLookupResult result = userLookupService.lookupByEmails(request.emails());
        List<UserLookupResponse.UserSummary> users = result.users().stream()
                .map(this::toSummary)
                .toList();
        return ResponseEntity.ok(new UserLookupResponse(users, result.notFound()));
    }

    private UserLookupResponse.UserSummary toSummary(User user) {
        return new UserLookupResponse.UserSummary(
                user.getId(), user.getEmail(), user.getUsername(), user.isEnabled());
    }
}
