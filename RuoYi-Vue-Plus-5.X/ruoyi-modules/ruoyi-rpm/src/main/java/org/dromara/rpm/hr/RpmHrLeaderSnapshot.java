package org.dromara.rpm.hr;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 人事主数据解析出的项目负责人快照。
 */
@Data
public class RpmHrLeaderSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long leaderUserId;

    private String leaderNickName;

    private Long undertakingDeptId;

    /** 是否成功解析（false 表示人事源不可用或未找到负责人） */
    private boolean resolved;

    private String hintMessage;
}
