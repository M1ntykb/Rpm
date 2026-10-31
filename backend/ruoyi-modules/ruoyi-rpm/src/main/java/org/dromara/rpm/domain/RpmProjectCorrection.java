package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/** 按提交轮次保留补正范围及退回时的项目快照。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_correction")
public class RpmProjectCorrection extends TenantEntity {
    @TableId("correction_id")
    private Long correctionId;
    private Long projectId;
    private Integer submitRound;
    private String applyStage;
    private String source;
    private String eventKey;
    private Long flowInstanceId;
    private String nodeCode;
    private String correctionStatus;
    private String opinion;
    private String itemsJson;
    private String projectSnapshotJson;
}
