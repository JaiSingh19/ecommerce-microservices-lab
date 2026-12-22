package com.learning.notification;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class NotificationStore {
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<String>> notifications =
            new ConcurrentHashMap<>();

    public void add(Long userId, String message) {
        notifications.computeIfAbsent(userId, key -> new CopyOnWriteArrayList<>()).add(message);
    }

    public List<String> forUser(Long userId) {
        List<String> userNotifications = notifications.get(userId);
        return userNotifications == null ? Collections.emptyList() : userNotifications;
    }
}
