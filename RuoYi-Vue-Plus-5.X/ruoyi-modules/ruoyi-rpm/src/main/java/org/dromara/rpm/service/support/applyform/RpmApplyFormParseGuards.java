package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.vo.SysOssVo;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 申报表解析入口共用校验（同步 parse / 异步 submitTask）。
 */
public final class RpmApplyFormParseGuards {

    /** 与 {@code SysOssServiceImpl#PREVIEW_MAX_FILE_SIZE_BYTES} 对齐 */
    public static final long PARSE_MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;

    /** 单测无 Spring 时 JsonUtils 不可用，回退轻量解析 ext1.fileSize */
    private static final Pattern FILE_SIZE_IN_EXT1 = Pattern.compile("\"fileSize\"\\s*:\\s*(\\d+)");

    private RpmApplyFormParseGuards() {
    }

    /**
     * 校验 ossId 已登记在本项目 {@code applyAttachmentOssIds} 中，防止任意 OSS 文件被解析。
     */
    public static void assertOssInProjectApplyAttachments(RpmProject project, Long ossId) {
        if (project == null || ossId == null) {
            throw new ServiceException("项目或附件信息不完整");
        }
        String attachmentIds = project.getApplyAttachmentOssIds();
        if (StringUtils.isBlank(attachmentIds)) {
            throw new ServiceException("请先将申报表附件登记到项目后再识别");
        }
        String bound = "," + attachmentIds.trim() + ",";
        if (!bound.contains("," + ossId + ",")) {
            throw new ServiceException("所选附件不属于本项目申报附件，无法识别");
        }
    }

    /**
     * 申报表解析文件大小校验：OCR 全量读入内存 + PDF 渲染，大文件易 OOM。
     */
    public static void assertParseFileSize(SysOssVo oss) {
        if (oss == null) {
            throw new ServiceException("附件不存在或已删除");
        }
        String ext1 = oss.getExt1();
        if (StringUtils.isBlank(ext1)) {
            return;
        }
        Long fileSize = resolveFileSizeBytes(ext1);
        if (fileSize == null) {
            return;
        }
        if (fileSize > PARSE_MAX_FILE_SIZE_BYTES) {
            throw new ServiceException("申报表文件过大(>50MB)，请拆分 PDF 或改用手工录入");
        }
    }

    private static Long resolveFileSizeBytes(String ext1) {
        try {
            SysOssExt ext = JsonUtils.parseObject(ext1, SysOssExt.class);
            if (ext != null && ext.getFileSize() != null) {
                return ext.getFileSize();
            }
        } catch (Throwable ignored) {
            // JsonUtils 在无 Spring 上下文的单测中可能不可用
        }
        Matcher matcher = FILE_SIZE_IN_EXT1.matcher(ext1);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        return null;
    }
}
