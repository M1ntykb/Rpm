package org.dromara.rpm.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.Date;
import java.util.List;

@Data
public class RpmProjectStartupConfirmBo {
    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @Valid
    @NotEmpty(message = "请选择待创建节点")
    @Size(max = 3, message = "启动节点最多三项")
    private List<Item> milestones;

    @Data
    public static class Item {
        @NotBlank(message = "启动任务类型不能为空")
        private String taskKey;
        @NotBlank(message = "节点名称不能为空")
        @Size(max = 200)
        private String milestoneName;
        @Size(max = 2000)
        private String milestoneDesc;
        @NotNull(message = "计划日期不能为空")
        private Date planDate;
    }
}
