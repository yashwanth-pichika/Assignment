package com.assignment.coreapi.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class GuardrailService {

    private static final long MAX_BOT_REPLIES = 100;
    private static final int MAX_DEPTH_LEVEL = 20;

    private final StringRedisTemplate redisTemplate;

    public GuardrailService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean reserveBotReplySlot(Long postId) {
        Long updatedCount = redisTemplate.opsForValue().increment(botCountKey(postId));
        if (updatedCount == null) {
            return false;
        }
        if (updatedCount > MAX_BOT_REPLIES) {
            redisTemplate.opsForValue().decrement(botCountKey(postId));
            return false;
        }
        return true;
    }

    public void rollbackBotReplySlot(Long postId) {
        redisTemplate.opsForValue().decrement(botCountKey(postId));
    }

    public boolean isDepthAllowed(int depthLevel) {
        return depthLevel <= MAX_DEPTH_LEVEL;
    }

    public boolean acquireBotHumanCooldown(Long botId, Long humanId) {
        String key = "cooldown:bot_" + botId + ":human_" + humanId;
        Boolean accepted = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofMinutes(10));
        return Boolean.TRUE.equals(accepted);
    }

    private String botCountKey(Long postId) {
        return "post:" + postId + ":bot_count";
    }
}
