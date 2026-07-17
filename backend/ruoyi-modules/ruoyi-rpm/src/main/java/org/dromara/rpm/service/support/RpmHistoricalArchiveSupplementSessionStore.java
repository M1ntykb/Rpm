package org.dromara.rpm.service.support;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 结题/归档项目资料补全编辑会话（按用户+项目，内存 TTL）。
 */
@Component
public class RpmHistoricalArchiveSupplementSessionStore {

    private static final long TTL_MS = 4L * 60 * 60 * 1000;

    private final ConcurrentHashMap<String, Long> openedAt = new ConcurrentHashMap<>();

    public void open(Long userId, Long projectId) {
        if (userId == null || projectId == null) {
            return;
        }
        openedAt.put(key(userId, projectId), System.currentTimeMillis());
    }

    public boolean isOpen(Long userId, Long projectId) {
        if (userId == null || projectId == null) {
            return false;
        }
        Long ts = openedAt.get(key(userId, projectId));
        if (ts == null) {
            return false;
        }
        if (System.currentTimeMillis() - ts > TTL_MS) {
            openedAt.remove(key(userId, projectId));
            return false;
        }
        return true;
    }

    public void close(Long userId, Long projectId) {
        if (userId == null || projectId == null) {
            return;
        }
        openedAt.remove(key(userId, projectId));
    }

    private static String key(Long userId, Long projectId) {
        return userId + ":" + projectId;
    }
}
