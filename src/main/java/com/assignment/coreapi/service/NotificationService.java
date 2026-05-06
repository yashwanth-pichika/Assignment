package com.assignment.coreapi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final StringRedisTemplate redisTemplate;

    public NotificationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void handleBotInteraction(Long userId, String message) {
        String cooldownKey = "user:" + userId + ":notif_cooldown";
        Boolean inCooldown = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(inCooldown)) {
            redisTemplate.opsForList().leftPush(pendingListKey(userId), message);
            redisTemplate.opsForSet().add(pendingUsersSetKey(), userId.toString());
            return;
        }

        log.info("Push Notification Sent to User {}: {}", userId, message);
        redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofMinutes(15));
    }

    @Scheduled(fixedRate = 300000)
    public void sweepPendingNotifications() {
        Set<String> pendingUsers = redisTemplate.opsForSet().members(pendingUsersSetKey());
        if (pendingUsers == null || pendingUsers.isEmpty()) {
            return;
        }

        for (String userId : pendingUsers) {
            String pendingKey = pendingListKey(userId);
            Long size = redisTemplate.opsForList().size(pendingKey);
            if (size == null || size == 0) {
                redisTemplate.opsForSet().remove(pendingUsersSetKey(), userId);
                continue;
            }

            List<String> messages = redisTemplate.opsForList().rightPop(pendingKey, size);
            if (messages == null || messages.isEmpty()) {
                redisTemplate.opsForSet().remove(pendingUsersSetKey(), userId);
                continue;
            }

            String first = messages.get(0);
            int others = Math.max(0, messages.size() - 1);
            log.info("Summarized Push Notification for User {}: {} and [{}] others interacted with your posts.", userId, first, others);
            redisTemplate.delete(pendingKey);
            redisTemplate.opsForSet().remove(pendingUsersSetKey(), userId);
        }
    }

    private String pendingUsersSetKey() {
        return "pending_notif_users";
    }

    private String pendingListKey(Long userId) {
        return "user:" + userId + ":pending_notifs";
    }

    private String pendingListKey(String userId) {
        return "user:" + userId + ":pending_notifs";
    }
}
