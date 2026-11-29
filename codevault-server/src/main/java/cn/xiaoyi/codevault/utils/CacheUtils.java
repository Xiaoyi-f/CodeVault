package cn.xiaoyi.codevault.utils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

// 缓存工具 带空值防穿透 互斥重建防击穿 过期加随机抖动防雪崩
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheUtils {

    private final StringRedisTemplate stringRedisTemplate;

    // 空值缓存时长 秒
    private static final long NULL_TTL_SECONDS = 60L;

    // 互斥锁时长 秒
    private static final long LOCK_TTL_SECONDS = 10L;

    public <T> T getObject(String key, Class<T> clazz) {
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, clazz);
        } catch (Exception e) {
            log.warn("缓存反序列化失败 key={}", key);
            return null;
        }
    }

    public <T> List<T> getList(String key, Class<T> clazz) {
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toList(json, clazz);
        } catch (Exception e) {
            log.warn("缓存列表反序列化失败 key={}", key);
            return null;
        }
    }

    // 写入并加随机抖动 过期时间不会集体撞点
    public void setJson(String key, Object value, long ttlSeconds) {
        long realTtl = ttlSeconds + RandomUtil.randomLong(0L, 10L);
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value), realTtl, TimeUnit.SECONDS);
    }

    // 列表缓存 未命中先抢锁重建 抢不到直接读库兜底
    public <T> List<T> getOrLoadList(String key, long ttlSeconds, Class<T> clazz, Supplier<List<T>> loader) {
        List<T> cached = getList(key, clazz);
        if (cached != null) {
            return cached;
        }
        String lockKey = "lock:" + key;
        Boolean locked = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", LOCK_TTL_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            return loader.get();
        }
        try {
            List<T> second = getList(key, clazz);
            if (second != null) {
                return second;
            }
            List<T> data = loader.get();
            if (CollUtil.isEmpty(data)) {
                setJson(key, data, NULL_TTL_SECONDS);
            } else {
                setJson(key, data, ttlSeconds);
            }
            return data;
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
    }

    // 对象缓存 未命中走加载器
    public <T> T getOrLoadObject(String key, long ttlSeconds, Class<T> clazz, Supplier<T> loader) {
        T cached = getObject(key, clazz);
        if (cached != null) {
            return cached;
        }
        T data = loader.get();
        if (data == null) {
            return null;
        }
        setJson(key, data, ttlSeconds);
        return data;
    }

    public void delete(String key) {
        stringRedisTemplate.delete(key);
    }
}
