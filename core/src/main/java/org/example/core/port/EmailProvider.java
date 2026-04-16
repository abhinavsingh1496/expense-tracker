package org.example.core.port;

import org.example.core.domain.EmailMessage;

import java.time.Instant;
import java.util.stream.Stream;

public interface EmailProvider extends AutoCloseable {
    /**
     * Returns a lazy stream of messages received on or after {@code since}
     * whose From header matches {@code senderEmail}.
     */
    Stream<EmailMessage> fetchSince(Instant since, String senderEmail);

    @Override
    void close() throws Exception;
}
