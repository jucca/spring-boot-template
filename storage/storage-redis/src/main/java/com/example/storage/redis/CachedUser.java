package com.example.storage.redis;

import java.time.Instant;
import java.util.UUID;

/**
 * Redis-only DTO. Typed via {@link org.springframework.data.redis.serializer.JacksonJsonRedisSerializer}
 * with no polymorphic type id — safe against gadget payloads in untrusted Redis values.
 */
record CachedUser(UUID id, String email, String displayName, Instant createdAt) {}
