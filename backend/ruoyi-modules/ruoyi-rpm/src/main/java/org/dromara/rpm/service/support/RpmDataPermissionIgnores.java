package org.dromara.rpm.service.support;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.mybatis.helper.DataPermissionHelper;

import java.util.Set;
import java.util.function.Supplier;

/**
 * {@link DataPermissionHelper#ignore} 的 RPM 门面：白名单包 + 调用审计。
 * 普通查询禁止绕过数据权限；工作流回调、定时任务、跨用户办结回写等场景须走本入口。
 */
@Slf4j
public final class RpmDataPermissionIgnores {

    private static final Set<String> ALLOWED_PREFIXES = Set.of(
        "org.dromara.rpm.handler.",
        "org.dromara.rpm.job.",
        "org.dromara.rpm.service."
    );

    private RpmDataPermissionIgnores() {
    }

    public static void ignore(Runnable handle) {
        ignore("unspecified", handle);
    }

    public static <T> T ignore(Supplier<T> handle) {
        return ignore("unspecified", handle);
    }

    public static void ignore(String reason, Runnable handle) {
        String caller = requireAllowedCaller();
        log.info("data-permission ignore reason={} caller={}", reason, caller);
        DataPermissionHelper.ignore(handle);
    }

    public static <T> T ignore(String reason, Supplier<T> handle) {
        String caller = requireAllowedCaller();
        log.info("data-permission ignore reason={} caller={}", reason, caller);
        return DataPermissionHelper.ignore(handle);
    }

    static String requireAllowedCaller() {
        String caller = callerClassName();
        if (!isAllowed(caller)) {
            log.error("data-permission ignore rejected caller={}", caller);
            throw new IllegalStateException("DataPermissionHelper.ignore 未在白名单包内: " + caller);
        }
        return caller;
    }

    static boolean isAllowed(String className) {
        if (className == null || className.isBlank()) {
            return false;
        }
        for (String prefix : ALLOWED_PREFIXES) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    static String callerClassName() {
        return StackWalker.getInstance().walk(frames -> frames
            .map(StackWalker.StackFrame::getClassName)
            .filter(name -> !name.equals(RpmDataPermissionIgnores.class.getName()))
            .filter(name -> name.startsWith("org.dromara.rpm."))
            .findFirst()
            .orElse("unknown"));
    }
}
