package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectChange;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 项目字段变更申请 VO
 */
@Data
@AutoMapper(target = RpmProjectChange.class)
public class RpmProjectChangeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long changeId;

    private Long projectId;

    private String projectName;

    private String projectNo;

    private String changeTitle;

    private String changeContent;

    /** FIELD_CHANGE / COLLECTION_SUBMIT */
    private String changeKind;

    private String beforeSnapshot;

    private String afterSnapshot;

    private String changeStatus;

    private Long flowInstanceId;

    private Long applyUserId;

    private String applyUserName;

    private Date applyTime;

    private Date finishTime;

    private String remark;

    /** 是否超期延期申请（0否 1是） */
    private String isOverdueExtension;

    /** 超期延期原因 */
    private String overdueReason;

    /**
     * 快照差异（仅变化字段）
     */
    private List<ChangeDiffItemVo> snapshotDiffs;

    /**
     * 快照差异解析降级：true 表示 diffs 不可用，勿当作「无变更」。
     */
    private Boolean snapshotDiffsDegraded;

    @Data
    public static class ChangeDiffItemVo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        /**
         * 字段键（用于前端 i18n）
         */
        private String fieldKey;
        private String beforeValue;
        private String afterValue;
    }
}

