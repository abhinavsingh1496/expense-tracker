package org.example.emailproviders;

import org.example.core.domain.EmailSource;
import org.example.core.repository.EmailSourceRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * File-backed EmailSourceRepository that persists sources as a simple JSON array.
 * Uses hand-rolled JSON to avoid external dependencies; config_json is stored as
 * a raw embedded value (it is always a valid JSON object or null).
 */
public class JsonFileEmailSourceRepository implements EmailSourceRepository {

    private final Path filePath;

    public JsonFileEmailSourceRepository(Path filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<EmailSource> findAll() {
        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }
        try {
            String content = Files.readString(filePath, StandardCharsets.UTF_8).trim();
            if (content.isEmpty() || content.equals("[]")) {
                return new ArrayList<>();
            }
            return parse(content);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + filePath, e);
        }
    }

    @Override
    public void save(EmailSource source) {
        List<EmailSource> existing = findAll();
        existing.add(source);
        try {
            Files.createDirectories(filePath.getParent());
            Files.writeString(filePath, serialize(existing), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write " + filePath, e);
        }
    }

    @Override
    public Optional<EmailSource> findByEmail(String emailAddress) {
        return findAll().stream()
                .filter(s -> s.getEmailAddress().equalsIgnoreCase(emailAddress))
                .findFirst();
    }

    // --- serialization ---

    private String serialize(List<EmailSource> sources) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < sources.size(); i++) {
            sb.append("  ").append(serializeOne(sources.get(i)));
            if (i < sources.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]");
        return sb.toString();
    }

    private String serializeOne(EmailSource s) {
        String configJson = s.getConfigJson();
        String configJsonField = configJson == null ? "null" : configJson;
        return "{"
                + "\"id\":\"" + s.getId() + "\","
                + "\"provider\":\"" + s.getProvider().name() + "\","
                + "\"emailAddress\":\"" + escape(s.getEmailAddress()) + "\","
                + "\"displayName\":" + (s.getDisplayName() == null ? "null" : "\"" + escape(s.getDisplayName()) + "\"") + ","
                + "\"configJson\":" + configJsonField
                + "}";
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // --- parsing ---

    private List<EmailSource> parse(String json) {
        List<EmailSource> result = new ArrayList<>();
        // Strip outer array brackets
        String inner = json.trim();
        if (inner.startsWith("[")) inner = inner.substring(1);
        if (inner.endsWith("]")) inner = inner.substring(0, inner.length() - 1);
        inner = inner.trim();
        if (inner.isEmpty()) return result;

        for (String obj : splitObjects(inner)) {
            result.add(parseOne(obj.trim()));
        }
        return result;
    }

    /**
     * Splits a comma-separated list of JSON objects at the top level.
     */
    private List<String> splitObjects(String s) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) {
                    parts.add(s.substring(start, i + 1));
                    // skip comma and whitespace
                    while (i + 1 < s.length() && (s.charAt(i + 1) == ',' || s.charAt(i + 1) == '\n' || s.charAt(i + 1) == ' '))
                        i++;
                    start = i + 1;
                }
            }
        }
        return parts;
    }

    private EmailSource parseOne(String obj) {
        UUID id = UUID.fromString(extractString(obj, "id"));
        EmailSource.Provider provider = EmailSource.Provider.valueOf(extractString(obj, "provider"));
        String emailAddress = extractString(obj, "emailAddress");
        String displayName = extractNullableString(obj, "displayName");
        String configJson = extractConfigJson(obj);

        return new EmailSource(id, provider, emailAddress, displayName, configJson);
    }

    private String extractString(String obj, String key) {
        String search = "\"" + key + "\":\"";
        int start = obj.indexOf(search);
        if (start < 0) throw new IllegalArgumentException("Key not found: " + key);
        start += search.length();
        int end = obj.indexOf("\"", start);
        return obj.substring(start, end);
    }

    private String extractNullableString(String obj, String key) {
        String nullSearch = "\"" + key + "\":null";
        if (obj.contains(nullSearch)) return null;
        return extractString(obj, key);
    }

    private String extractConfigJson(String obj) {
        String key = "\"configJson\":";
        int start = obj.indexOf(key);
        if (start < 0) return null;
        start += key.length();
        String rest = obj.substring(start).trim();
        if (rest.startsWith("null")) return null;
        // configJson is a JSON object — find matching braces
        if (!rest.startsWith("{")) return null;
        int depth = 0;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return rest.substring(0, i + 1);
            }
        }
        return null;
    }
}
