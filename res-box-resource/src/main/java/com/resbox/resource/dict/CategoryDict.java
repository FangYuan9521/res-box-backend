package com.resbox.resource.dict;

import com.resbox.resource.entity.Category;
import com.resbox.resource.mapper.CategoryMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 分类本地字典：categoryId -> {名称, 状态}。
 *
 * <p>查询资源时不再为了分类名称回表，而是由本字典回填。一致性分三层保证：
 * <ol>
 *     <li>启动时全量加载，首次访问未命中还会按 id 回源一次；</li>
 *     <li>本实例分类增删改后写穿字典（{@link #put}），当前进程立即生效，不等待任何刷新周期；</li>
 *     <li>多实例/直连数据库的改动：写操作 INCR Redis 版本号，读取方每秒最多比对一次版本，
 *     版本不一致即整表重载，保证最终一致。Redis 不可用时降级为纯本地字典（只保证本实例写入可见）。</li>
 * </ol>
 * 快照不可变、整体替换，读路径无锁；分类数量在百级，copy-on-write 的写入成本可以忽略。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CategoryDict {

    /** 分类数据版本号，任何一次分类变更都会 +1 */
    private static final String VERSION_KEY = "dict:category:version";
    /** 版本比对的最小间隔，避免每个请求都访问 Redis */
    private static final long CHECK_INTERVAL_MS = 1000L;

    private final CategoryMapper categoryMapper;
    private final StringRedisTemplate redisTemplate;

    private volatile Map<String, Entry> snapshot = Map.of();
    /** 本实例快照对应的远端版本；-1 表示尚未与 Redis 对齐 */
    private volatile long localVersion = -1L;
    private volatile long lastVersionCheckAt = 0L;
    /** 是否成功加载过；启动时数据库不可用时，首次访问会补一次加载 */
    private volatile boolean loaded = false;
    /** 写入（写穿/重置/重载）互斥，避免 copy-on-write 互相覆盖；读路径不加锁 */
    private final ReentrantLock writeLock = new ReentrantLock();

    /** 字典值：只保留回填需要的字段，避免把可变实体放进共享结构 */
    public record Entry(String name, Integer status) {
    }

    @PostConstruct
    public void init() {
        reload();
    }

    /**
     * 取分类名称。id 为空返回 null，由调用方决定兜底文案（前端目前显示“未分类”）。
     */
    public String nameOf(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        if (!loaded) {
            // 启动时数据库/Redis 不可用，这里补一次加载
            reload();
        }
        ensureFresh();
        Entry entry = snapshot.get(categoryId);
        if (entry != null) {
            return entry.name();
        }
        return loadOne(categoryId);
    }

    /** 分类新增/改名/启停后写穿，当前实例立即生效 */
    public void put(Category category) {
        if (category == null || category.getId() == null) {
            return;
        }
        writeLock.lock();
        try {
            Map<String, Entry> copy = new HashMap<>(snapshot);
            copy.put(category.getId(), new Entry(category.getCategoryName(), category.getStatus()));
            snapshot = Map.copyOf(copy);
        } finally {
            writeLock.unlock();
        }
    }

    /** 用一次真实查询结果整体重置快照：listCategory 顺带同步，零额外查询 */
    public void reset(Collection<Category> rows) {
        Map<String, Entry> fresh = new HashMap<>();
        if (rows != null) {
            for (Category category : rows) {
                if (category != null && category.getId() != null) {
                    fresh.put(category.getId(), new Entry(category.getCategoryName(), category.getStatus()));
                }
            }
        }
        writeLock.lock();
        try {
            snapshot = Map.copyOf(fresh);
            loaded = true;
            // 本次查询与写入可能交叉，标脏让下一次访问重新比对版本，必要时再重载一次
            localVersion = -1L;
            lastVersionCheckAt = 0L;
        } finally {
            writeLock.unlock();
        }
    }

    /** 分类变更落库后调用：版本号 +1，通知其他实例重载 */
    public void markChanged() {
        try {
            Long version = redisTemplate.opsForValue().increment(VERSION_KEY);
            if (version != null) {
                localVersion = version;
            }
        } catch (Exception e) {
            log.warn("分类字典版本号写入失败，跨实例同步降级: {}", e.getMessage());
        }
    }

    /** 未命中回源一次：字典冷启动或外实例新增后本实例尚未重载时的兜底 */
    private String loadOne(String categoryId) {
        try {
            Category category = categoryMapper.selectById(categoryId);
            if (category == null) {
                return null;
            }
            put(category);
            return category.getCategoryName();
        } catch (Exception e) {
            log.warn("分类字典回源失败 id={}: {}", categoryId, e.getMessage());
            return null;
        }
    }

    /** 版本比对：不一致才整表重载，最多每秒查一次 Redis */
    private void ensureFresh() {
        long now = System.currentTimeMillis();
        if (now - lastVersionCheckAt < CHECK_INTERVAL_MS) {
            return;
        }
        lastVersionCheckAt = now;
        Long remoteVersion = readVersion();
        if (remoteVersion != null && remoteVersion != localVersion) {
            reload();
        }
    }

    /** 先读版本再查表：加载期间发生的变更会让版本号落后，下一轮比对会再次重载，不会漏掉 */
    private void reload() {
        if (!writeLock.tryLock()) {
            // 已有线程在写字典，本次直接沿用旧快照
            return;
        }
        try {
            Long versionBefore = readVersion();
            List<Category> rows = categoryMapper.selectList(null);
            Map<String, Entry> fresh = new HashMap<>(rows.size());
            for (Category category : rows) {
                if (category != null && category.getId() != null) {
                    fresh.put(category.getId(), new Entry(category.getCategoryName(), category.getStatus()));
                }
            }
            snapshot = Map.copyOf(fresh);
            localVersion = versionBefore == null ? 0L : versionBefore;
            loaded = true;
            log.info("分类字典已加载，共 {} 条，版本 {}", snapshot.size(), localVersion);
        } catch (Exception e) {
            // 加载失败不能影响资源查询，沿用旧快照
            log.error("分类字典加载失败，沿用旧快照: {}", e.getMessage());
        } finally {
            writeLock.unlock();
        }
    }

    private Long readVersion() {
        try {
            String value = redisTemplate.opsForValue().get(VERSION_KEY);
            return value == null ? 0L : Long.parseLong(value);
        } catch (Exception e) {
            log.debug("读取分类字典版本失败: {}", e.getMessage());
            return null;
        }
    }
}
