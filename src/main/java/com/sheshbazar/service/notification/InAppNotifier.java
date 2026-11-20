package com.sheshbazar.service.notification;

import com.sheshbazar.model.Notification;
import com.sheshbazar.repository.NotificationRepository;

import java.time.Clock;

/** Polymorphism: a {@link Notifier} that stores messages for the in-app notification centre. */
public class InAppNotifier implements Notifier {
    private final NotificationRepository repository;
    private final Clock clock;

    public InAppNotifier(NotificationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void send(long userId, String messageKey, String link, Object... args) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setMessageKey(messageKey);
        n.setArgs(args.length == 0 ? null : Notification.joinArgs(args));
        n.setLink(link);
        n.setCreatedAt(clock.instant());
        repository.insert(n);
    }
}
