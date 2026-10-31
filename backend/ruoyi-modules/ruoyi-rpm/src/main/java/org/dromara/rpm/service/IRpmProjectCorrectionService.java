package org.dromara.rpm.service;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectCorrectionItemBo;
import org.dromara.rpm.domain.vo.RpmProjectCorrectionVo;
import java.util.List;

public interface IRpmProjectCorrectionService {
    List<RpmProjectCorrectionVo> listByProject(Long projectId);
    void recordReject(RpmProject project, String stage, String source, String eventKey,
                      Long instanceId, String nodeCode, String opinion, List<RpmProjectCorrectionItemBo> items);
    void markResubmitted(Long projectId);
    void closeOutstanding(Long projectId);
}
