package com.assignment.coreapi.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class ViralityService {

    private final StringRedisTemplate redisTemplate;

    public ViralityService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void incrementBotReplyScore(Long postId) {
        redisTemplate.opsForValue().increment(scoreKey(postId), 1);
    }

    public void incrementHumanLikeScore(Long postId) {
        redisTemplate.opsForValue().increment(scoreKey(postId), 20);
    }

    public void incrementHumanCommentScore(Long postId) {
        redisTemplate.opsForValue().increment(scoreKey(postId), 50);
    }

    private String scoreKey(Long postId) {
        return "post:" + postId + ":virality_score";
    }
}
