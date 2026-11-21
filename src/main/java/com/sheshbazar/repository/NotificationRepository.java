package com.sheshbazar.repository;

import com.sheshbazar.model.Notification;
import com.sheshbazar.model.NotificationFilter;

import java.util.List;

public interface NotificationRepository {

    long insert(Notification notification);

    List<Notification> findRecent(long userId, int limit);

    /** Newest first, narrowed to one tab of the notification centre. */
    List<Notification> findRecent(long userId, NotificationFilter filter, int limit);

    long countUnread(long userId);

    /** Marks one notification read; only the owner's row can change. Returns true if a row changed. */
    boolean markRead(long userId, long notificationId);

    void markAllRead(long userId);
}
