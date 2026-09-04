package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.domain.vo.RpmDashboardTrendVo;

import java.util.List;

/**
 * 首页仪表盘查询（从 {@code IRpmProjectService} 绞杀抽出，避免申报写模型继续膨胀）。
 */
public interface IRpmProjectDashboardService {

    RpmDashboardSummaryVo getDashboardSummary();

    List<RpmDashboardTodoVo> getDashboardTodos();

    List<RpmDashboardTrendVo> getDashboardTrends(Integer months);
}
