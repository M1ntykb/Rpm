package org.dromara.rpm.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 项目综合报告导出
 */
public interface IRpmProjectReportService {

    /**
     * 导出项目综合报告（多 sheet Excel：基本信息/预算执行/里程碑/成果/合同/发票/过程履历）。
     * 含项目归属校验（IDOR 防线）。
     */
    void exportComprehensiveReport(Long projectId, HttpServletResponse response);
}
