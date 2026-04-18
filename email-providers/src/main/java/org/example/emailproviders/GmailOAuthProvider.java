package org.example.emailproviders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartHeader;
import com.sun.net.httpserver.HttpServer;
import org.example.core.domain.EmailMessage;
import org.example.core.domain.EmailSource;
import org.example.core.port.EmailProvider;

import java.awt.*;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * EmailProvider backed by the Gmail API with OAuth2 browser consent flow.
 *
 * <p>The {@code configJson} field of the {@link EmailSource} must contain:
 * <pre>{"clientId": "...", "clientSecret": "..."}</pre>
 *
 * <p>Tokens are persisted under {@code tokenStorageDir/<safe-email>/} via
 * Google's {@link FileDataStoreFactory}, enabling automatic refresh on
 * subsequent calls without re-authorizing.
 */
public class GmailOAuthProvider implements EmailProvider {

    private static final String APPLICATION_NAME = "expense-tracker";
    private static final List<String> SCOPES = List.of(GmailScopes.GMAIL_READONLY);
    private static final GsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final int CALLBACK_PORT = 8765;
    private static final String REDIRECT_URI = "http://localhost:" + CALLBACK_PORT + "/callback";
    private static final int MAX_RESULTS_PER_PAGE = 500;
    private static final int AUTH_TIMEOUT_SECONDS = 120;

    private final EmailSource source;
    private final Path tokenStorageDir;
    private Gmail gmailService;

    public GmailOAuthProvider(EmailSource source, Path tokenStorageDir) {
        this.source = source;
        this.tokenStorageDir = tokenStorageDir;
    }

    // ── 7tk.1: OAuth2 browser consent flow + token persistence ───────────────

    /**
     * Builds and caches the Gmail service, running the browser consent flow
     * on first use and reusing persisted tokens on subsequent calls.
     */
    private Gmail buildGmailService() throws Exception {
        NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();
        GoogleClientSecrets clientSecrets = parseClientSecrets();

        // Each email address gets its own token subdirectory
        String safeEmail = source.getEmailAddress().replace("@", "_at_").replace(".", "_");
        Path tokenDir = tokenStorageDir.resolve(safeEmail);
        Files.createDirectories(tokenDir);

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                transport, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(tokenDir.toFile()))
                .setAccessType("offline")
                .build();

        Credential credential = flow.loadCredential(source.getEmailAddress());
        if (credential == null || credential.getAccessToken() == null) {
            credential = runBrowserConsentFlow(flow);
        }

        return new Gmail.Builder(transport, JSON_FACTORY, credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    /**
     * Starts a local HTTP server on {@value #CALLBACK_PORT}, opens the
     * authorization URL in the default browser, waits for the OAuth redirect,
     * exchanges the code for tokens, and persists them via the flow's DataStore.
     */
    private Credential runBrowserConsentFlow(GoogleAuthorizationCodeFlow flow) throws Exception {
        String authUrl = flow.newAuthorizationUrl()
                .setRedirectUri(REDIRECT_URI)
                .build();

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> codeRef = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress(CALLBACK_PORT), 0);
        server.createContext("/callback", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            codeRef.set(extractQueryParam(query, "code"));
            byte[] body = "<html><body>Authorization successful. You may close this window.</body></html>"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
            latch.countDown();
        });
        server.start();

        System.out.println("Opening browser for Gmail authorization...");
        System.out.println("If the browser does not open automatically, visit:\n  " + authUrl);
        openBrowser(authUrl);

        boolean completed = latch.await(AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        server.stop(0);

        if (!completed) {
            throw new RuntimeException(
                    "Timed out waiting for Gmail OAuth callback after " + AUTH_TIMEOUT_SECONDS + "s");
        }
        String code = codeRef.get();
        if (code == null || code.isBlank()) {
            throw new RuntimeException("No authorization code received in OAuth callback");
        }

        GoogleTokenResponse tokenResponse = flow.newTokenRequest(code)
                .setRedirectUri(REDIRECT_URI)
                .execute();
        return flow.createAndStoreCredential(tokenResponse, source.getEmailAddress());
    }

    private void openBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                return;
            }
        } catch (Exception ignored) {
        }
        // Fallback for headless or unsupported environments
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else if (os.contains("linux")) {
                new ProcessBuilder("xdg-open", url).start();
            } else if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            }
        } catch (IOException ignored) {
        }
    }

    private String extractQueryParam(String query, String name) {
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) return kv[1];
        }
        return null;
    }

    private GoogleClientSecrets parseClientSecrets() {
        String configJson = source.getConfigJson();
        if (configJson == null || configJson.isBlank()) {
            throw new IllegalStateException(
                    "EmailSource.configJson must contain {\"clientId\":\"...\",\"clientSecret\":\"...\"}");
        }
        try {
            JsonNode node = new ObjectMapper().readTree(configJson);
            String clientId = node.path("clientId").asText("");
            String clientSecret = node.path("clientSecret").asText("");
            if (clientId.isEmpty() || clientSecret.isEmpty()) {
                throw new IllegalStateException("configJson is missing clientId or clientSecret");
            }
            return new GoogleClientSecrets()
                    .setInstalled(new GoogleClientSecrets.Details()
                            .setClientId(clientId)
                            .setClientSecret(clientSecret));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to parse EmailSource configJson", e);
        }
    }

    // ── 7tk.2: token refresh + Gmail API fetchSince ───────────────────────────

    /**
     * Fetches all messages received on or after {@code since} whose From header
     * matches {@code senderEmail}.  The underlying {@link Credential} is refreshed
     * automatically by the Google client library when the access token expires.
     *
     * <p>Results are paged internally; the returned stream contains fully hydrated
     * {@link EmailMessage} objects.
     */
    @Override
    public Stream<EmailMessage> fetchSince(Instant since, String senderEmail) {
        try {
            ensureConnected();
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to Gmail for " + source.getEmailAddress(), e);
        }

        // Gmail query syntax: from:<address> after:<unix-epoch-seconds>
        String query = "from:" + senderEmail + " after:" + since.getEpochSecond();
        List<EmailMessage> results = new ArrayList<>();
        String pageToken = null;

        try {
            do {
                Gmail.Users.Messages.List request = gmailService.users().messages()
                        .list("me")
                        .setQ(query)
                        .setMaxResults((long) MAX_RESULTS_PER_PAGE);
                if (pageToken != null) {
                    request.setPageToken(pageToken);
                }
                ListMessagesResponse response = request.execute();
                List<Message> stubs = response.getMessages();
                if (stubs != null) {
                    for (Message stub : stubs) {
                        Message full = gmailService.users().messages()
                                .get("me", stub.getId())
                                .setFormat("full")
                                .execute();
                        EmailMessage em = toEmailMessage(full);
                        if (em != null) results.add(em);
                    }
                }
                pageToken = response.getNextPageToken();
            } while (pageToken != null);
        } catch (IOException e) {
            throw new RuntimeException("Gmail fetch failed for sender=" + senderEmail, e);
        }

        return results.stream();
    }

    private void ensureConnected() throws Exception {
        if (gmailService == null) {
            gmailService = buildGmailService();
        }
    }

    private EmailMessage toEmailMessage(Message message) {
        if (message.getPayload() == null) return null;
        List<MessagePartHeader> headers = message.getPayload().getHeaders();
        if (headers == null) return null;

        String messageId = headerValue(headers, "Message-ID");
        if (messageId == null || messageId.isBlank()) {
            messageId = message.getId();  // fall back to Gmail internal ID
        }
        String from = headerValue(headers, "From");
        if (from == null || from.isBlank()) return null;

        String subject = headerValue(headers, "Subject");
        Instant receivedAt = message.getInternalDate() != null
                ? Instant.ofEpochMilli(message.getInternalDate())
                : Instant.now();
        String body = extractBody(message.getPayload());

        return EmailMessage.builder()
                .messageId(messageId)
                .sender(from)
                .subject(subject != null ? subject : "")
                .body(body)
                .receivedAt(receivedAt)
                .emailSource(source)
                .build();
    }

    private String headerValue(List<MessagePartHeader> headers, String name) {
        return headers.stream()
                .filter(h -> name.equalsIgnoreCase(h.getName()))
                .map(MessagePartHeader::getValue)
                .findFirst()
                .orElse(null);
    }

    private String extractBody(MessagePart part) {
        if (part == null) return "";

        String mimeType = part.getMimeType() != null ? part.getMimeType().toLowerCase() : "";

        // Prefer plain text
        if (mimeType.equals("text/plain")) {
            String text = decodeBase64(part.getBody() != null ? part.getBody().getData() : null);
            if (!text.isBlank()) return text;
        }

        // Recurse into multipart children, collecting both plain and html candidates
        if (part.getParts() != null) {
            String htmlFallback = "";
            for (MessagePart child : part.getParts()) {
                String childMime = child.getMimeType() != null ? child.getMimeType().toLowerCase() : "";
                if (childMime.equals("text/plain")) {
                    String text = decodeBase64(child.getBody() != null ? child.getBody().getData() : null);
                    if (!text.isBlank()) return text;
                } else if (childMime.equals("text/html") && htmlFallback.isEmpty()) {
                    String html = decodeBase64(child.getBody() != null ? child.getBody().getData() : null);
                    if (!html.isBlank()) htmlFallback = stripHtml(html);
                } else {
                    String nested = extractBody(child);
                    if (!nested.isBlank()) return nested;
                }
            }
            if (!htmlFallback.isEmpty()) return htmlFallback;
        }

        // Last resort: this part itself is HTML
        if (mimeType.equals("text/html")) {
            String html = decodeBase64(part.getBody() != null ? part.getBody().getData() : null);
            if (!html.isBlank()) return stripHtml(html);
        }

        return "";
    }

    /** Strips HTML tags and decodes common entities to plain text. */
    private String stripHtml(String html) {
        return html
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)<p[^>]*>", "\n")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

    private String decodeBase64(String data) {
        if (data == null || data.isBlank()) return "";
        try {
            return new String(Base64.getUrlDecoder().decode(data), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    @Override
    public void close() {
        gmailService = null;
    }
}
