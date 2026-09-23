package org.dromara.workflow.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 流程实例请求对象
 *
 * @author may
 */
@Data
public class FlowInstanceBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 流程定义名称
     */
    private String flowName;

    /**
     * 流程定义编码
     */
    private String flowCode;

    /**
     * 任务发起人
     */
    private String startUserId;

    /**
     * 业务id
     */
    private String businessId;

    /**
     * 流程分类id
     */
    private String category;

    /**
     * 任务名称
     */
    private String nodeName;

    /**
     * 申请人Ids
     */
    private List<String> createByIds;

    /**
     * 流程状态，多个用逗号分隔（waiting,finish,cancel,back）
     */
    private String flowStatus;

    /**
     * 业务标题（模糊）
     */
    private String businessTitle;

    /**
     * 仅科研 rpm_* 流程。pageByCurrent 默认 true。
     */
    private Boolean rpmOnly;

    /**
     * 申请开始时间
     */
    private Date beginTime;

    /**
     * 申请结束时间
     */
    private Date endTime;

}
