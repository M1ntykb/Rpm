package org.dromara.rpm.service;

import jakarta.servlet.http.HttpServletResponse;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;

/**
 * 项目申报列表导出（从 {@code IRpmProjectService} 绞杀抽出）。
 */
public interface IRpmProjectExportService {

    void exportProjectList(RpmProjectQueryBo bo, HttpServletResponse response);
}
