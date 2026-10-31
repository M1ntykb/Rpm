package org.dromara.rpm.domain.vo;

import lombok.Data;
import java.util.Date;
import java.util.List;

/** 只读启动建议；确认前不产生里程碑。 */
@Data
public class RpmProjectStartupPlanVo {
    private Long projectId;
    private Date planStartDate;
    private Date planEndDate;
    private List<Item> milestones;

    @Data
    public static class Item {
        private String taskKey;
        private String milestoneName;
        private String milestoneDesc;
        private Date planDate;
        private boolean existing;
    }
}
