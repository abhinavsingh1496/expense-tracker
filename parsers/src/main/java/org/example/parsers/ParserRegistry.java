package org.example.parsers;

import org.example.core.port.TransactionParser;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class ParserRegistry {

    private final Map<String, TransactionParser> senderToParser = new HashMap<>();

    /**
     * Registers a parser. Each sender address reported by {@link TransactionParser#canParse}
     * is probed by testing known senders; instead we rely on canParse at look-up time.
     */
    public void register(TransactionParser parser) {
        // Store by identity; look up via canParse at query time.
        senderToParser.put(parser.getClass().getName(), parser);
    }

    public Optional<TransactionParser> findParser(String senderEmail) {
        String lower = senderEmail.toLowerCase();
        return senderToParser.values().stream()
                .filter(p -> p.canParse(lower))
                .findFirst();
    }
}
