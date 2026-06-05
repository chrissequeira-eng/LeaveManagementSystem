package com.leavemanagementsystem.employeeservice.domain.repository;

import com.leavemanagementsystem.employeeservice.dto.ApprovalChainResponse;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ApprovalChainCacheRepository {

    private static final String KEY_PREFIX = "approval-chain:";

    private final RedisTemplate<String, ApprovalChainResponse> approvalChainRedisTemplate;

    public ApprovalChainCacheRepository(RedisTemplate<String, ApprovalChainResponse> approvalChainRedisTemplate) {
        this.approvalChainRedisTemplate = approvalChainRedisTemplate;
    }

    public Optional<ApprovalChainResponse> findByEmployeeId(UUID employeeId) {
        ApprovalChainResponse cached = approvalChainRedisTemplate.opsForValue().get(key(employeeId));
        return Optional.ofNullable(cached);
    }

    public void save(UUID employeeId, ApprovalChainResponse response, Duration ttl) {
        approvalChainRedisTemplate.opsForValue().set(key(employeeId), response, ttl);
    }

    public void delete(UUID employeeId) {
        approvalChainRedisTemplate.delete(key(employeeId));
    }

    private static String key(UUID employeeId) {
        return KEY_PREFIX + employeeId;
    }
}
