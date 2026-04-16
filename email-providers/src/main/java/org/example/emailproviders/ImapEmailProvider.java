package org.example.emailproviders;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.search.AndTerm;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.FromStringTerm;
import jakarta.mail.search.ReceivedDateTerm;
import jakarta.mail.search.SearchTerm;
import org.example.core.domain.EmailMessage;
import org.example.core.domain.EmailSource;
import org.example.core.port.EmailProvider;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * EmailProvider backed by an IMAP/IMAPS mailbox using Jakarta Mail.
 *
 * <p>Connection properties expected in {@code imapProps}:
 * <ul>
 *   <li>{@code host}     – IMAP server hostname</li>
 *   <li>{@code port}     – IMAP port (default 993)</li>
 *   <li>{@code username} – login user</li>
 *   <li>{@code password} – login password</li>
 * </ul>
 */
public class ImapEmailProvider implements EmailProvider {

    private final EmailSource source;
    private final Properties imapProps;
    private Store store;
    private Folder inbox;

    public ImapEmailProvider(EmailSource source, Properties imapProps) {
        this.source = source;
        this.imapProps = imapProps;
    }

    private void connect() throws MessagingException {
        String host = imapProps.getProperty("host");
        int port = Integer.parseInt(imapProps.getProperty("port", "993"));
        String username = imapProps.getProperty("username");
        String password = imapProps.getProperty("password");

        Properties sessionProps = new Properties();
        sessionProps.put("mail.store.protocol", "imaps");
        sessionProps.put("mail.imaps.host", host);
        sessionProps.put("mail.imaps.port", port);
        sessionProps.put("mail.imaps.ssl.enable", "true");

        Session session = Session.getInstance(sessionProps);
        store = session.getStore("imaps");
        store.connect(host, port, username, password);

        inbox = store.getFolder("INBOX");
        inbox.open(Folder.READ_ONLY);
    }

    @Override
    public Stream<EmailMessage> fetchSince(Instant since, String senderEmail) {
        try {
            if (store == null || !store.isConnected()) {
                connect();
            }

            SearchTerm dateTerm = new ReceivedDateTerm(ComparisonTerm.GE, Date.from(since));
            SearchTerm fromTerm = new FromStringTerm(senderEmail);
            SearchTerm combined = new AndTerm(dateTerm, fromTerm);

            Message[] messages = inbox.search(combined);

            return Arrays.stream(messages)
                    .map(this::toEmailMessage)
                    .filter(m -> m != null);

        } catch (MessagingException e) {
            throw new RuntimeException("IMAP search failed for sender=" + senderEmail, e);
        }
    }

    private EmailMessage toEmailMessage(Message msg) {
        try {
            String messageId = ((MimeMessage) msg).getMessageID();
            String from = "";
            Address[] fromAddrs = msg.getFrom();
            if (fromAddrs != null && fromAddrs.length > 0) {
                from = ((InternetAddress) fromAddrs[0]).getAddress();
            }
            String subject = msg.getSubject() != null ? msg.getSubject() : "";
            String body = extractText(msg);
            Instant receivedAt = msg.getReceivedDate() != null
                    ? msg.getReceivedDate().toInstant()
                    : msg.getSentDate() != null ? msg.getSentDate().toInstant() : Instant.now();

            return EmailMessage.builder()
                    .messageId(messageId != null ? messageId : from + receivedAt.toEpochMilli())
                    .sender(from)
                    .subject(subject)
                    .body(body)
                    .receivedAt(receivedAt)
                    .emailSource(source)
                    .build();
        } catch (MessagingException | IOException e) {
            return null;
        }
    }

    private String extractText(Part part) throws MessagingException, IOException {
        if (part.isMimeType("text/plain")) {
            return (String) part.getContent();
        }
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            // Prefer plain text parts
            for (int i = 0; i < mp.getCount(); i++) {
                String text = extractText(mp.getBodyPart(i));
                if (text != null) return text;
            }
        }
        return "";
    }

    @Override
    public void close() throws Exception {
        if (inbox != null && inbox.isOpen()) {
            inbox.close(false);
        }
        if (store != null && store.isConnected()) {
            store.close();
        }
    }
}
