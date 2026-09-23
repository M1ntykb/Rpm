package org.dromara.workflow.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 单条流程实例的责任人路由。
 */
@Data
public class FlowInstanceRouteVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long instanceId;
    private String businessId;
    private String flowCode;
    private String flowName;
    private String categoryName;
    private String businessTitle;
    private String businessCode;
    private String flowStatus;
    private boolean skipDeptLeader;
    private List<FlowRouteNodeVo> nodes = new ArrayList<>();
}
