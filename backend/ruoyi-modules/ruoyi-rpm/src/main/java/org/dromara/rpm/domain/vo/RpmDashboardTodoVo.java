package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 首页近期事项
 */
@Data
public class RpmDashboardTodoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 事项标题 */
    private String title;

    /** 时间标签 */
    private String time;

    /** 样式类型：primary/success/warning/danger/info */
    private String type;
}
