package com.sheshbazar.service.notification;

/** Sends one e-mail. Implementations never throw: they report success or failure, so callers can fall back. */
public interface EmailSender {

    /** @return true when the provider accepted the message */
    boolean send(String toEmail, String subject, String textBody, String htmlBody);

    /** False when no provider is configured (the caller then uses the in-app notification instead). */
    boolean isEnabled();

    /** Used when no e-mail provider is configured. */
    EmailSender DISABLED = new EmailSender() {
        @Override
        public boolean send(String toEmail, String subject, String textBody, String htmlBody) {
            return false;
        }

        @Override
        public boolean isEnabled() {
            return false;
        }
    };
}
