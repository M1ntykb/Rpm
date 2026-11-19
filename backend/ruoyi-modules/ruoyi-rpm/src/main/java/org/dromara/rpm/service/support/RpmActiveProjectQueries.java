package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;

/**
 * 业务列表和统计仅显示存续项目的数据，子记录保留用于历史追溯。
 */
public final class RpmActiveProjectQueries {

    private static final String ACTIVE_PROJECT_IDS = "SELECT project_id FROM rpm_project WHERE del_flag = '0'";

    private RpmActiveProjectQueries() {
    }

    public static <T> LambdaQueryWrapper<T> lambdaQuery(SFunction<T, Long> projectId) {
        return Wrappers.<T>lambdaQuery().inSql(projectId, ACTIVE_PROJECT_IDS);
    }

    public static <T> QueryWrapper<T> query() {
        return Wrappers.<T>query().inSql("project_id", ACTIVE_PROJECT_IDS);
    }
}
