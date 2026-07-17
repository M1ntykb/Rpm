package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 预算版本流 · 人事主数据负责人同步状态（BUDVER M3）。
 */
@Data
public class RpmBudgetHrLeaderStatusVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    /** LOCAL | EXTERNAL */
    private String providerType;

    private Boolean configured;

    private Boolean available;

    private Long projectLeaderUserId;

    private String projectLeaderNickName;

    private Long hrLeaderUserId;

    private String hrLeaderNickName;

    /** 项目负责人与人事主数据负责人是否一致 */
    private Boolean leaderMatched;

    private String hintMessage;
}
