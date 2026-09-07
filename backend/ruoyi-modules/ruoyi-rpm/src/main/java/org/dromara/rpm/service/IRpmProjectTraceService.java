package org.dromara.rpm.service;

import jakarta.servlet.http.HttpServletResponse;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;

import java.util.List;

/**
 * 项目流痕 / 变更履历（从 {@code IRpmProjectService} 绞杀抽出）。
 */
public interface IRpmProjectTraceService {

    List<RpmProjectStatusLogVo> listProjectStatusLogs(RpmProjectTraceQueryBo bo);

    void exportProjectStatusLogs(RpmProjectTraceQueryBo bo, HttpServletResponse response);

    List<RpmProjectProcessTraceVo> listProcessTrace(RpmProjectTraceQueryBo bo);

    void exportProcessTrace(RpmProjectTraceQueryBo bo, HttpServletResponse response);
}
