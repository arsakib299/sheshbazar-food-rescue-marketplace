package com.sheshbazar.repository;

import com.sheshbazar.model.Notification;

import java.util.List;

public interface NotificationRepository {

    long insert(Notification notification);

    List<Notification> findRecent(long userId, int limit);

    long countUnread(long userId);

    void markAllRead(long userId);
}
