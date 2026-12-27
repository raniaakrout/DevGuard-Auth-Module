package net.devguard.auth.service.impl;

import net.devguard.auth.dal.api.UserRepository;
import net.devguard.auth.infra.User;
import net.devguard.auth.infra.UserLookupResult;
import net.devguard.auth.infra.exception.AuthException;
import net.devguard.auth.infra.exception.RateLimitedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Contract of the batch email lookup used by AMI 1 before adding a member.
 */
@ExtendWith(MockitoExtension.class)
class UserLookupServiceImplTest {

    @Mock
    private UserRepository userRepository;

    private UserLookupServiceImpl service(long limit, long periodSeconds) {
        return new UserLookupServiceImpl(userRepository, limit, periodSeconds);
    }

    private static User user(long id, String email) {
        return User.builder()
                .id(id)
                .email(email)
                .username("user" + id)
                .enabled(true)
                .build();
    }

    @Test
    void foundAccountsAreReturnedInRequestOrder() {
        when(userRepository.findAllByEmailIn(anyCollection())).thenReturn(
                List.of(user(12L, "alice@devguard.test"), user(7L, "bob@devguard.test")));

        UserLookupResult result = service(30, 60).lookupByEmails(
                List.of("bob@devguard.test", "alice@devguard.test", "ghost@devguard.test"));

        assertEquals(List.of("bob@devguard.test", "alice@devguard.test", "ghost@devguard.test"),
                List.of(result.users().get(0).getEmail(), result.users().get(1).getEmail(),
                        result.notFound().get(0)));
        assertEquals(7L, result.users().get(0).getId());
        assertEquals(12L, result.users().get(1).getId());
        assertEquals(List.of("ghost@devguard.test"), result.notFound());
    }

    @Test
    void matchingIsCaseInsensitiveAndTrimmed() {
        when(userRepository.findAllByEmailIn(List.of("alice@devguard.test")))
                .thenReturn(List.of(user(12L, "Alice@DevGuard.test")));

        UserLookupResult result = service(30, 60).lookupByEmails(
                List.of("  ALICE@devguard.test  "));

        assertEquals(1, result.users().size());
        assertEquals(12L, result.users().get(0).getId());
        assertTrue(result.notFound().isEmpty());
        verify(userRepository).findAllByEmailIn(List.of("alice@devguard.test"));
    }

    @Test
    void duplicatesAreQueriedAndAnsweredOnce() {
        when(userRepository.findAllByEmailIn(List.of("alice@devguard.test")))
                .thenReturn(List.of(user(12L, "alice@devguard.test")));

        UserLookupResult result = service(30, 60).lookupByEmails(
                List.of("Alice@devguard.test", "alice@DEVGUARD.test", "alice@devguard.test"));

        assertEquals(1, result.users().size());
        assertTrue(result.notFound().isEmpty());
        verify(userRepository).findAllByEmailIn(List.of("alice@devguard.test"));
    }

    @Test
    void unknownEmailsAreEchoedAsSubmitted() {
        when(userRepository.findAllByEmailIn(anyCollection())).thenReturn(List.of());

        UserLookupResult result = service(30, 60).lookupByEmails(
                List.of("ghost@devguard.test", "   ", "nobody@devguard.test"));

        assertTrue(result.users().isEmpty());
        // Every submitted value (trimmed, deduplicated) appears exactly once.
        assertEquals(List.of("ghost@devguard.test", "", "nobody@devguard.test"), result.notFound());
    }

    @Test
    void emptyListIsRejected() {
        AuthException e = assertThrows(AuthException.class,
                () -> service(30, 60).lookupByEmails(List.of()));
        assertEquals("EMPTY_EMAILS", e.getErrorCode());
    }

    @Test
    void moreThanFiftyEmailsIsRejected() {
        List<String> emails = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            emails.add("user" + i + "@devguard.test");
        }

        AuthException e = assertThrows(AuthException.class,
                () -> service(30, 60).lookupByEmails(emails));
        assertEquals("TOO_MANY_EMAILS", e.getErrorCode());
    }

    @Test
    void excessCallsAreRateLimited() {
        when(userRepository.findAllByEmailIn(anyCollection())).thenReturn(List.of());
        UserLookupServiceImpl limited = service(2, 60);

        limited.lookupByEmails(List.of("a@devguard.test"));
        limited.lookupByEmails(List.of("b@devguard.test"));

        RateLimitedException e = assertThrows(RateLimitedException.class,
                () -> limited.lookupByEmails(List.of("c@devguard.test")));
        assertEquals("RATE_LIMITED", e.getErrorCode());
        assertEquals(60, e.getRetryAfterSeconds());
    }
}
