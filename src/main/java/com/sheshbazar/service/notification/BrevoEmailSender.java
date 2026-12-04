package com.sheshbazar.service.notification;

import com.sheshbazar.util.Json;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Transactional e-mail through Brevo's HTTPS API (free plan: 300 e-mails a day). HTTPS on port 443 is used because
 * free hosting such as Render blocks outgoing SMTP ports. The API key comes from the environment, never the code.
 */
public class BrevoEmailSender implements EmailSender {
    private static final Logger LOG = Logger.getLogger(BrevoEmailSender.class.getName());
    static final URI ENDPOINT = URI.create("https://api.brevo.com/v3/smtp/email");

    private final String apiKey;
    private final String fromEmail;
    private final String fromName;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public BrevoEmailSender(String apiKey, String fromEmail, String fromName) {
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        this.fromName = fromName;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean send(String toEmail, String subject, String textBody, String htmlBody) {
        HttpRequest request = HttpRequest.newBuilder(ENDPOINT)
                .timeout(Duration.ofSeconds(10))
                .header("api-key", apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body(toEmail, subject, textBody, htmlBody)))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 == 2) {
                return true;
            }
            // The response body explains the problem (e.g. sender not verified); it never contains the API key.
            LOG.warning("Brevo rejected an e-mail: HTTP " + response.statusCode() + " " + abbreviate(response.body()));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Brevo e-mail failed: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    /** The JSON request of Brevo's "send a transactional email" call. */
    String body(String toEmail, String subject, String textBody, String htmlBody) {
        return "{\"sender\":{\"name\":" + Json.str(fromName) + ",\"email\":" + Json.str(fromEmail) + "},"
                + "\"to\":[{\"email\":" + Json.str(toEmail) + "}],"
                + "\"subject\":" + Json.str(subject) + ","
                + "\"textContent\":" + Json.str(textBody) + ","
                + "\"htmlContent\":" + Json.str(htmlBody) + "}";
    }

    private static String abbreviate(String s) {
        return s == null ? "" : s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
