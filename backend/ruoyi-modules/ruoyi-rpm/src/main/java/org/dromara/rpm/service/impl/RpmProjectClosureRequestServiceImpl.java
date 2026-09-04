package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.constant.RpmProjectClosureRequestStatus;
import org.dromara.rpm.domain.vo.RpmProjectClosureRequestVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectClosureRequestService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 项目结题完结申请
 */
@RequiredArgsConstructor
@Slf4j
@Service
@DS("slave")
public class RpmProjectClosureRequestServiceImpl implements IRpmProjectClosureRequestService {

    private final RpmProjectClosureRequestMapper closureRequestMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public RpmProjectClosureRequestVo queryById(Long requestId) {
        RpmProjectClosureRequest row = mustGet(requestId);
        projectService.ensureProjectAffiliated(row.getProjectId());
        projectService.ensureInProgressOrCompleted(row.getProjectId());
        RpmProjectClosureRequestVo vo = toVo(row);
        RpmProjectVo project = projectMapper.selectVoById(row.getProjectId());
        if (project != null) {
            vo.setProjectName(project.getProjectName());
            vo.setProjectNo(project.getProjectNo());
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean finishByWorkflow(Long requestId, Boolean approved, String message, Long operatorId) {
        return RpmDataPermissionIgnores.ignore(() -> {
            RpmProjectClosureRequest req = mustGetForUpdate(requestId);
            if (!RpmProjectClosureRequestStatus.isSubmitted(req.getRequestStatus())) {
                return true;
            }
            Date now = new Date();
            if (Boolean.TRUE.equals(approved)) {
                projectService.applyCompleteFromWorkflow(req.getProjectId(), operatorId);
                req.setRequestStatus(RpmProjectClosureRequestStatus.APPROVED);
            } else {
                projectService.revertClosingFromWorkflow(req.getProjectId(), operatorId, message);
                req.setRequestStatus(RpmProjectClosureRequestStatus.REJECTED);
            }
            req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(message));
            req.setApproveUserId(operatorId);
            req.setFinishTime(now);
            return closureRequestMapper.updateById(req) > 0;
        });
    }

    private RpmProjectClosureRequest mustGet(Long requestId) {
        RpmProjectClosureRequest row = closureRequestMapper.selectById(requestId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private RpmProjectClosureRequest mustGetForUpdate(Long requestId) {
        RpmProjectClosureRequest row = closureRequestMapper.selectByIdForUpdate(requestId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private static RpmProjectClosureRequestVo toVo(RpmProjectClosureRequest row) {
        RpmProjectClosureRequestVo vo = new RpmProjectClosureRequestVo();
        vo.setRequestId(row.getRequestId());
        vo.setProjectId(row.getProjectId());
        vo.setApplyReason(row.getApplyReason());
        vo.setRequestStatus(row.getRequestStatus());
        vo.setApproveRemark(row.getApproveRemark());
        vo.setSubmitUserId(row.getSubmitUserId());
        vo.setApproveUserId(row.getApproveUserId());
        vo.setSubmitTime(row.getSubmitTime());
        vo.setFinishTime(row.getFinishTime());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setRemark(row.getRemark());
        return vo;
    }
}
