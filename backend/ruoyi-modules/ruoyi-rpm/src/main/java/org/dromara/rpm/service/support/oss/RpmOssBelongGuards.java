package org.dromara.rpm.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.system.domain.vo.SysOssVo;

/**
 * RPM 业务附件归属校验（防止 parse/读字节时按任意 ossId 越权拉取 MinIO 对象）。
 */
public final class RpmOssBelongGuards {

    private RpmOssBelongGuards() {
    }

    /**
     * 校验 OSS 对象键落在本项目固化目录下（业务区或归档区）。
     * <p>路径约定见 {@link RpmOssPathBuilder}：{@code .../rpm/{ym}/{projectDir}/...}</p>
     */
    public static void assertOssBelongsToProject(RpmProject project, SysOssVo oss) {
        if (project == null || project.getProjectId() == null || oss == null) {
            throw new ServiceException("附件不存在或无权访问");
        }
        String fileName = oss.getFileName();
        if (StringUtils.isBlank(fileName)) {
            throw new ServiceException("附件不存在或无权访问");
        }
        String normalized = fileName.replace('\\', '/');
        Long projectId = project.getProjectId();
        if (matchesProjectDir(normalized, project.getOssStorageDir())
            || matchesProjectDir(normalized, project.getOssArchiveDir())
            || matchesProjectIdSegment(normalized, projectId)) {
            return;
        }
        throw new ServiceException("附件不存在或无权访问");
    }

    /**
     * 安全：按路径段精确匹配（原 contains 子串匹配理论上可能与 yyyy/MM 目录段误判），
     * 目录段约定为 {@code {projectId}_{项目名}} 或 {@code {projectId}}。
     */
    private static boolean matchesProjectIdSegment(String normalizedKey, Long projectId) {
        String id = String.valueOf(projectId);
        for (String segment : normalizedKey.split("/")) {
            if (segment.equals(id) || segment.startsWith(id + "_")) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesProjectDir(String normalizedKey, String projectDir) {
        if (StringUtils.isBlank(projectDir)) {
            return false;
        }
        String dir = projectDir.replace('\\', '/');
        for (String segment : normalizedKey.split("/")) {
            if (segment.equals(dir)) {
                return true;
            }
        }
        return false;
    }
}
