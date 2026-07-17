package org.dromara.system.service.support.oss;

import org.dromara.system.enums.UserOssCategory;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * 租户用户 MinIO 对象键路径构建器。
 * <p>
 * 路径格式：{@code {prefix?/}users/{tenantId}/{ym}/{userId}/{categoryFolder}/{fileName}}
 */
public final class SysUserOssPathBuilder {

    private static final String ROOT_SEGMENT = "users";
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter YM_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM");
    private static final Pattern ILLEGAL_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    private static final int MAX_CONFLICT_SUFFIX = 9999;
    private static final String UNNAMED = "unnamed";

    private SysUserOssPathBuilder() {
    }

    /**
     * 按 Asia/Shanghai 时区解析年月，格式 {@code yyyy/MM}。
     */
    public static String resolveYm(Date date) {
        if (date == null) {
            throw new IllegalArgumentException("date 不能为空");
        }
        return Instant.ofEpochMilli(date.getTime()).atZone(ZONE).toLocalDate().format(YM_FORMAT);
    }

    /**
     * 构建完整 OSS 对象键，同名冲突时自动追加 {@code (1)(2)…} 序号。
     */
    public static String buildObjectKey(String prefix, String tenantId, String ym, Long userId,
                                        UserOssCategory category, String fileName,
                                        Predicate<String> keyExists) {
        UserOssCategory resolvedCategory = category != null ? category : UserOssCategory.OTHER;
        String safeFileName = sanitizeFileName(fileName);
        String basePath = joinPath(
            normalizePrefix(prefix),
            ROOT_SEGMENT,
            tenantId,
            ym,
            String.valueOf(userId),
            resolvedCategory.getFolderName()
        );
        String candidate = basePath + "/" + safeFileName;
        if (!keyExists.test(candidate)) {
            return candidate;
        }
        int dot = safeFileName.lastIndexOf('.');
        String baseName = dot > 0 ? safeFileName.substring(0, dot) : safeFileName;
        String ext = dot > 0 ? safeFileName.substring(dot) : "";
        for (int i = 1; i <= MAX_CONFLICT_SUFFIX; i++) {
            candidate = basePath + "/" + baseName + "(" + i + ")" + ext;
            if (!keyExists.test(candidate)) {
                return candidate;
            }
        }
        return basePath + "/" + baseName + "_" + System.currentTimeMillis() + ext;
    }

    /**
     * 安全化文件名：去除路径段与非法字符；若结果为空则使用 {@code unnamed}（保留原扩展名）。
     */
    public static String sanitizeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return UNNAMED;
        }
        String name = originalName;
        int lastSlash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        int dot = name.lastIndexOf('.');
        String ext = dot > 0 ? name.substring(dot) : "";
        String sanitized = ILLEGAL_CHARS.matcher(name).replaceAll("_");
        sanitized = sanitized.replaceAll("^_+|_+$", "");
        if (sanitized.isEmpty() || sanitized.chars().allMatch(c -> c == '_' || c == '.')) {
            return UNNAMED + ext;
        }
        return sanitized;
    }

    private static String normalizePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "";
        }
        return prefix.endsWith("/") ? prefix.substring(0, prefix.length() - 1) : prefix;
    }

    private static String joinPath(String... segments) {
        StringBuilder sb = new StringBuilder();
        for (String segment : segments) {
            if (segment == null || segment.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append('/');
            }
            sb.append(segment);
        }
        return sb.toString();
    }
}
