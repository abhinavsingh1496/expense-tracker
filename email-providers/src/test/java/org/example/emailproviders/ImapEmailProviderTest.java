package org.example.emailproviders;

import org.example.core.domain.EmailSource;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for ImapEmailProvider.
 *
 * <p>Live IMAP connections are not exercised in unit tests; we verify
 * construction and close() are safe to call without a real server.
 */
class ImapEmailProviderTest {

    private static final EmailSource SOURCE = new EmailSource(
            EmailSource.Provider.IMAP, "user@example.com", "Test");

    private static Properties imapProps(String host, String port, String user, String pass) {
        Properties p = new Properties();
        p.setProperty("host", host);
        p.setProperty("port", port);
        p.setProperty("username", user);
        p.setProperty("password", pass);
        return p;
    }

    @Test
    void constructsWithoutConnecting() {
        // ImapEmailProvider should not open a connection in the constructor.
        assertDoesNotThrow(() -> {
            ImapEmailProvider provider = new ImapEmailProvider(SOURCE, imapProps("imap.example.com", "993", "u", "p"));
            provider.close(); // close before connecting — must be a no-op
        });
    }

    @Test
    void closeIsIdempotentBeforeConnect() throws Exception {
        ImapEmailProvider provider = new ImapEmailProvider(SOURCE, imapProps("imap.example.com", "993", "u", "p"));
        provider.close();
        provider.close(); // second close must not throw
    }

    @Test
    void fetchSinceThrowsRuntimeExceptionOnConnectionFailure() {
        ImapEmailProvider provider = new ImapEmailProvider(SOURCE,
                imapProps("nonexistent.host.invalid", "993", "u", "p"));

        assertThrows(RuntimeException.class,
                () -> provider.fetchSince(java.time.Instant.now(), "alerts@bank.com").toList());
    }
}
