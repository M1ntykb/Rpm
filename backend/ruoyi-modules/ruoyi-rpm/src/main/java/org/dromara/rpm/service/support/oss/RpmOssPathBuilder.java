package org.dromara.rpm.service.support.oss;

import org.dromara.rpm.enums.OssStorageZone;
import org.dromara.rpm.enums.RpmOssCategory;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * RPM 业务附件 MinIO 对象键路径构建器。
 * <p>
 * 路径格式：{@code {prefix?/}rpm/{ym}/{projectDir}/{categoryFolder}/{fileName}}
 */
public final class RpmOssPathBuilder {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter YM_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM");
    private static final Pattern ILLEGAL_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern MULTI_UNDERSCORE = Pattern.compile("_+");
    private static final int MAX_PROJECT_NAME_LEN = 80;
    private static final int MAX_CONFLICT_SUFFIX = 9999;
    private static final String UNNAMED = "unnamed";

    private RpmOssPathBuilder() {
    }

    /**
     * 按优先级解析年月：formalApplyTime → applyFillDate → createTime。
     */
    public static String resolveYm(Date formalApplyTime, Date applyFillDate, Date createTime) {
        Date chosen = formalApplyTime != null ? formalApplyTime
            : applyFillDate != null ? applyFillDate
            : createTime;
        if (chosen == null) {
            throw new IllegalArgumentException("至少需要一个非空日期以解析 oss storage ym");
        }
        return Instant.ofEpochMilli(chosen.getTime()).atZone(ZONE).toLocalDate().format(YM_FORMAT);
    }

    /**
     * 解析归档年月：优先 archiveConfirmTime，否则按 {@link #resolveYm} 规则。
     */
    public static String resolveArchiveYm(Date archiveConfirmTime, Date formalApplyTime,
                                          Date applyFillDate, Date createTime) {
        if (archiveConfirmTime != null) {
            return Instant.ofEpochMilli(archiveConfirmTime.getTime()).atZone(ZONE).toLocalDate().format(YM_FORMAT);
        }
        return resolveYm(formalApplyTime, applyFillDate, createTime);
    }

    /**
     * 构建项目目录段：{@code {projectId}_{safeProjectName}}，安全化后为空则仅返回 id。
     */
    public static String buildProjectDir(Long projectId, String projectName) {
        String safeName = sanitizeProjectName(projectName);
        if (safeName.isEmpty()) {
            return String.valueOf(projectId);
        }
        return projectId + "_" + safeName;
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

    public static String buildObjectKey(String prefix, String ym, String projectDir,
                                        RpmOssCategory category, String fileName,
                                        Predicate<String> keyExists) {
        return buildObjectKey(prefix, ym, projectDir, category, fileName, keyExists, OssStorageZone.RPM);
    }

    /**
     * 构建完整 OSS 对象键，同名冲突时自动追加 {@code (1)(2)…} 序号。
     */
    public static String buildObjectKey(String prefix, String ym, String projectDir,
                                        RpmOssCategory category, String fileName,
                                        Predicate<String> keyExists, OssStorageZone zone) {
        RpmOssCategory resolvedCategory = category != null ? category : RpmOssCategory.OTHER;
        String safeFileName = sanitizeFileName(fileName);
        String basePath = joinPath(
            normalizePrefix(prefix),
            zone.getRootSegment(),
            ym,
            projectDir,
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

    static String sanitizeProjectName(String projectName) {
        if (projectName == null || projectName.isBlank()) {
            return "";
        }
        String sanitized = ILLEGAL_CHARS.matcher(projectName).replaceAll("_");
        sanitized = WHITESPACE.matcher(sanitized).replaceAll("_");
        sanitized = MULTI_UNDERSCORE.matcher(sanitized).replaceAll("_");
        sanitized = sanitized.replaceAll("^_+|_+$", "");
        if (sanitized.length() > MAX_PROJECT_NAME_LEN) {
            sanitized = sanitized.substring(0, MAX_PROJECT_NAME_LEN);
            sanitized = sanitized.replaceAll("_+$", "");
        }
        if (sanitized.isEmpty() || sanitized.chars().allMatch(c -> c == '_')) {
            return "";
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
