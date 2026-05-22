package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 预算版本流 · 人事主数据负责人同步结果。
 */
@Data
public class RpmBudgetHrLeaderSyncResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Boolean synced;

    private Long previousLeaderUserId;

    private Long newLeaderUserId;

    /** 已刷新 leader 冗余字段的草稿预算版本数 */
    private Integer draftBudgetVersionsUpdated;

    private String hintMessage;
}
