package org.dromara.rpm.service;

import org.dromara.rpm.domain.bo.RpmApplyFormParseBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

/**
 * 科研项目申报表附件识别
 */
public interface IRpmProjectApplyFormParseService {

    /**
     * 从 OSS 上的 docx 申报表识别字段（当前支持华北有色 docx 样表）。
     */
    RpmApplyFormParseVo parseFromOss(Long projectId, RpmApplyFormParseBo bo);
}
