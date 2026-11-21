package com.sheshbazar.service;

import com.sheshbazar.model.Notification;
import com.sheshbazar.model.NotificationFilter;
import com.sheshbazar.repository.NotificationRepository;

import java.util.List;

/** Reading side of the in-app notification centre (writing goes through the Notifier interface). */
public class NotificationService {
    static final int PAGE_SIZE = 50;
    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public List<Notification> recent(long userId) {
        return repository.findRecent(userId, PAGE_SIZE);
    }

    public List<Notification> recent(long userId, NotificationFilter filter) {
        return repository.findRecent(userId, filter, PAGE_SIZE);
    }

    /** The latest few, for a summary panel such as the seller's My Shop page. */
    public List<Notification> latest(long userId, int limit) {
        return repository.findRecent(userId, NotificationFilter.ALL, limit);
    }

    public long unreadCount(long userId) {
        return repository.countUnread(userId);
    }

    public boolean markRead(long userId, long notificationId) {
        return repository.markRead(userId, notificationId);
    }

    public void markAllRead(long userId) {
        repository.markAllRead(userId);
    }
}
