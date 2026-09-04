package org.dromara.rpm.service;

import lombok.RequiredArgsConstructor;
import org.dromara.rpm.domain.bo.RpmApprovalBatchBo;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.domain.bo.RpmBatchApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectChangeApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateApproveBo;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmBatchApproveExecutor;
import org.springframework.stereotype.Service;

/**
 * 批量审批应用服务：批次规范化与逐条容错，不承担业务事务。
 */
@Service
@RequiredArgsConstructor
public class RpmBatchApprovalApplicationService {

    private final IRpmApprovalManageService approvalManageService;
    private final IRpmProjectAcceptanceService acceptanceService;
    private final IRpmProjectChangeService projectChangeService;
    private final IRpmProjectStatusRequestService statusRequestService;
    private final IRpmProjectTerminateService terminateService;

    public RpmBatchApproveResultVo batchApproveProjects(RpmApprovalBatchBo bo) {
        return RpmBatchApproveExecutor.execute(bo.getProjectIds(), projectId -> {
            RpmApprovalSubmitBo single = new RpmApprovalSubmitBo();
            single.setProjectId(projectId);
            single.setApproveResult(bo.getApproveResult());
            single.setRemark(bo.getRemark());
            approvalManageService.approve(single);
        });
    }

    public RpmBatchApproveResultVo batchApproveAcceptance(RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        return RpmBatchApproveExecutor.execute(bo.getIds(), id -> {
            RpmProjectAcceptanceApproveBo single = new RpmProjectAcceptanceApproveBo();
            single.setAcceptanceId(id);
            single.setApproved(bo.getApproved());
            single.setApproveRemark(bo.getApproveRemark());
            acceptanceService.approveByBo(single);
        });
    }

    public RpmBatchApproveResultVo batchApproveChange(RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        return RpmBatchApproveExecutor.execute(bo.getIds(), id -> {
            RpmProjectChangeApproveBo single = new RpmProjectChangeApproveBo();
            single.setChangeId(id);
            single.setApproved(bo.getApproved());
            single.setApproveRemark(bo.getApproveRemark());
            projectChangeService.approveByBo(single);
        });
    }

    public RpmBatchApproveResultVo batchApproveStatusRequest(RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        return RpmBatchApproveExecutor.execute(bo.getIds(), id -> {
            RpmProjectStatusRequestApproveBo single = new RpmProjectStatusRequestApproveBo();
            single.setRequestId(id);
            single.setApproved(bo.getApproved());
            single.setApproveRemark(bo.getApproveRemark());
            statusRequestService.approveByBo(single);
        });
    }

    public RpmBatchApproveResultVo batchApproveTerminate(RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        return RpmBatchApproveExecutor.execute(bo.getIds(), id -> {
            RpmProjectTerminateApproveBo single = new RpmProjectTerminateApproveBo();
            single.setTerminateId(id);
            single.setApproved(bo.getApproved());
            single.setApproveRemark(bo.getApproveRemark());
            terminateService.approveByBo(single);
        });
    }
}
