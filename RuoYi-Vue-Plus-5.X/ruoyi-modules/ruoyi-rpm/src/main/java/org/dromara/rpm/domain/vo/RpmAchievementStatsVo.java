package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 项目成果归集统计
 */
@Data
public class RpmAchievementStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Long totalCount;

    private List<TypeCount> byType = new ArrayList<>();

    @Data
    public static class TypeCount implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private String achvType;

        private Long count;
    }
}
