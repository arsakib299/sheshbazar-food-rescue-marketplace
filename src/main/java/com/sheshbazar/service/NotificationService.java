package com.sheshbazar.service;

import com.sheshbazar.model.Notification;
import com.sheshbazar.repository.NotificationRepository;

import java.util.List;

/** Reading side of the in-app notification centre (writing goes through the Notifier interface). */
public class NotificationService {
    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public List<Notification> recent(long userId) {
        return repository.findRecent(userId, 50);
    }

    public void markAllRead(long userId) {
        repository.markAllRead(userId);
    }
}
