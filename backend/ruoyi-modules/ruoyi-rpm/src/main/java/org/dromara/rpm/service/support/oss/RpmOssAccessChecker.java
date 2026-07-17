package org.dromara.rpm.service.support.oss;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssAccessChecker;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RPM 业务附件：对象键落在项目目录下时，按项目数据权限放行下载/预览。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class RpmOssAccessChecker implements ISysOssAccessChecker {

    /**
     * 匹配 {@code .../rpm/yyyy/MM/{projectId}_.../} 或 {@code .../rpm/yyyy/MM/{projectId}/}
     */
    private static final Pattern RPM_PROJECT_DIR = Pattern.compile(
        "(?:^|/)rpm/\\d{4}/\\d{2}/(\\d+)(?:_|/)"
    );

    private final IRpmProjectService projectService;

    @Override
    public boolean tryAllow(SysOssVo oss) {
        if (oss == null || StringUtils.isBlank(oss.getFileName())) {
            return false;
        }
        Long projectId = extractProjectId(oss.getFileName());
        if (projectId == null) {
            return false;
        }
        try {
            projectService.ensureProjectAccessible(projectId);
            return true;
        } catch (ServiceException ex) {
            log.debug("rpm oss access denied ossId={} projectId={} msg={}",
                oss.getOssId(), projectId, ex.getMessage());
            return false;
        }
    }

    static Long extractProjectId(String fileName) {
        String normalized = fileName.replace('\\', '/');
        Matcher matcher = RPM_PROJECT_DIR.matcher(normalized);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Long.parseLong(matcher.group(1));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
