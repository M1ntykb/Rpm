package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.rpm.domain.bo.RpmProjectCorrectionItemBo;
import java.util.Date;
import java.util.List;

/** 补正轮次；历史记录始终保留，OPEN 才表示申请人当前待修改。 */
@Data
public class RpmProjectCorrectionVo {
    private Long correctionId;
    private Long projectId;
    private Integer submitRound;
    private String applyStage;
    private String source;
    private Long flowInstanceId;
    private String nodeCode;
    private String status;
    private String opinion;
    private List<RpmProjectCorrectionItemBo> items;
    private String projectSnapshotJson;
    private Date createTime;
}
