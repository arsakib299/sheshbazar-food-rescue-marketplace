package com.sheshbazar.service.notification;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends e-mail from the site's own Gmail account through the Gmail API (HTTPS, free, about 500 messages a day).
 * Free hosting such as Render blocks SMTP, and HTTPS on port 443 is not blocked. Authorisation is OAuth 2.0: a
 * refresh token for the {@code gmail.send} scope (it can only send, never read the mailbox) is exchanged for
 * short-lived access tokens. Client id, secret and refresh token come from the environment, never the code.
 */
public class GmailApiEmailSender implements EmailSender {
    private static final Logger LOG = Logger.getLogger(GmailApiEmailSender.class.getName());
    static final URI TOKEN_ENDPOINT = URI.create("https://oauth2.googleapis.com/token");
    static final URI SEND_ENDPOINT = URI.create("https://gmail.googleapis.com/gmail/v1/users/me/messages/send");
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern EXPIRES_IN = Pattern.compile("\"expires_in\"\\s*:\\s*(\\d+)");

    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String fromEmail;
    private final String fromName;
    private final Clock clock;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private String accessToken;
    private Instant accessTokenExpires = Instant.EPOCH;

    public GmailApiEmailSender(String clientId, String clientSecret, String refreshToken,
                               String fromEmail, String fromName, Clock clock) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.fromEmail = fromEmail;
        this.fromName = fromName;
        this.clock = clock;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean send(String toEmail, String subject, String textBody, String htmlBody) {
        try {
            String token = accessToken();
            if (token == null) {
                return false;
            }
            String raw = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mime(toEmail, subject, textBody, htmlBody).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(SEND_ENDPOINT)
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"raw\":\"" + raw + "\"}"))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 == 2) {
                return true;
            }
            if (response.statusCode() == 401) {
                invalidateToken();
            }
            LOG.warning("Gmail API rejected an e-mail: HTTP " + response.statusCode() + " " + abbreviate(response.body()));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Gmail API e-mail failed: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    /** A cached access token, refreshed a minute before it expires; null when Google refuses the refresh token. */
    private synchronized String accessToken() throws IOException, InterruptedException {
        Instant now = clock.instant();
        if (accessToken != null && now.isBefore(accessTokenExpires.minusSeconds(60))) {
            return accessToken;
        }
        String form = "client_id=" + enc(clientId) + "&client_secret=" + enc(clientSecret)
                + "&refresh_token=" + enc(refreshToken) + "&grant_type=refresh_token";
        HttpRequest request = HttpRequest.newBuilder(TOKEN_ENDPOINT)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        Matcher token = ACCESS_TOKEN.matcher(response.body() == null ? "" : response.body());
        if (response.statusCode() != 200 || !token.find()) {
            // e.g. "invalid_grant" when the refresh token was revoked or expired; the body holds no secrets.
            LOG.warning("Gmail API token refresh failed: HTTP " + response.statusCode() + " " + abbreviate(response.body()));
            return null;
        }
        Matcher expires = EXPIRES_IN.matcher(response.body());
        accessToken = token.group(1);
        accessTokenExpires = now.plusSeconds(expires.find() ? Long.parseLong(expires.group(1)) : 3000);
        return accessToken;
    }

    private synchronized void invalidateToken() {
        accessToken = null;
    }

    /** RFC 2822 / MIME message: plain text and HTML alternatives, UTF-8 (Bangla) in headers and bodies. */
    String mime(String toEmail, String subject, String textBody, String htmlBody) {
        String boundary = "sb-" + Long.toHexString(Double.doubleToLongBits(Math.random()));
        Base64.Encoder b64 = Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII));
        return "From: " + header(fromName) + " <" + fromEmail + ">\r\n"
                + "To: <" + toEmail + ">\r\n"
                + "Subject: " + header(subject) + "\r\n"
                + "MIME-Version: 1.0\r\n"
                + "Content-Type: multipart/alternative; boundary=\"" + boundary + "\"\r\n\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n"
                + b64.encodeToString(textBody.getBytes(StandardCharsets.UTF_8)) + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Type: text/html; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n"
                + b64.encodeToString(htmlBody.getBytes(StandardCharsets.UTF_8)) + "\r\n"
                + "--" + boundary + "--\r\n";
    }

    /** RFC 2047 encoded word, so non-ASCII text (Bangla) survives in headers. */
    static String header(String value) {
        return "=?UTF-8?B?" + Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)) + "?=";
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String abbreviate(String s) {
        return s == null ? "" : s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
