package com.sheshbazar.service.notification;

/**
 * Interface: delivery channel for user messages. Only {@link InAppNotifier} exists today;
 * SMS or e-mail can be added later without touching the services that send messages.
 */
public interface Notifier {

    /**
     * @param messageKey i18n key rendered in the reader's language
     * @param link       optional relative link (may be null)
     * @param args       message arguments
     */
    void send(long userId, String messageKey, String link, Object... args);
}
