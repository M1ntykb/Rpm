package org.dromara.rpm.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 项目状态/字段变更留痕统一服务
 */
@Service
@DS("slave")
@RequiredArgsConstructor
public class RpmProjectStatusLogService {

    private final RpmProjectStatusLogMapper statusLogMapper;

    public void save(RpmProject project, String changeType, String fieldCode,
                     String beforeValue, String afterValue, String reason, Long operatorId, Date operateTime) {
        RpmProjectStatusLog log = new RpmProjectStatusLog();
        log.setTenantId(project.getTenantId());
        log.setProjectId(project.getProjectId());
        log.setChangeType(changeType);
        log.setFieldCode(fieldCode);
        log.setBeforeValue(beforeValue);
        log.setAfterValue(afterValue);
        log.setChangeReason(reason);
        log.setOperatorId(operatorId);
        log.setOperateTime(operateTime == null ? new Date() : operateTime);
        statusLogMapper.insert(log);
    }

    public void saveIfChanged(RpmProject project, String changeType, String fieldCode,
                              String beforeValue, String afterValue, String reason, Long operatorId, Date operateTime) {
        if (StringUtils.equals(StringUtils.blankToDefault(beforeValue, ""),
            StringUtils.blankToDefault(afterValue, ""))) {
            return;
        }
        save(project, changeType, fieldCode, beforeValue, afterValue, reason, operatorId, operateTime);
    }
}

