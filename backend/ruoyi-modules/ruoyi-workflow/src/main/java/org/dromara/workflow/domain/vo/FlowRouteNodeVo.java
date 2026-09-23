package org.dromara.workflow.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 实例路由图上的一个节点（已办 / 当前 / 已跳过 / 预览）。
 */
@Data
public class FlowRouteNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_START = "start";
    public static final String STATE_END = "end";
    public static final String STATE_DONE = "done";
    public static final String STATE_CURRENT = "current";
    public static final String STATE_SKIPPED = "skipped";
    public static final String STATE_UPCOMING = "upcoming";

    private String nodeCode;
    private String nodeName;
    private String state;
    private List<String> assigneeNames = new ArrayList<>();
    private String message;
    private Date finishTime;
}
