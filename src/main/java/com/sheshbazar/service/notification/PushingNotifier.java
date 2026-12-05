package com.sheshbazar.service.notification;

import com.sheshbazar.service.PushService;

/** Decorator: stores the in-app notification as before, then also pushes it to the user's phones and browsers. */
public class PushingNotifier implements Notifier {
    private final Notifier inner;
    private final PushService push;

    public PushingNotifier(Notifier inner, PushService push) {
        this.inner = inner;
        this.push = push;
    }

    @Override
    public void send(long userId, String messageKey, String link, Object... args) {
        inner.send(userId, messageKey, link, args);
        push.notify(userId, messageKey, link, args);
    }
}
