package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmProjectDocTypeVo;

import java.util.List;

/**
 * 项目材料类型（配置表只读列表）
 */
public interface IRpmProjectDocTypeService {

    /**
     * 启用的材料类型，按 sort_order 排序（用于下拉）
     */
    List<RpmProjectDocTypeVo> listEnabledTypes();
}
