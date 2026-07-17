package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmInvoiceRecordBo;
import org.dromara.rpm.domain.vo.RpmInvoiceRecordVo;

import java.util.Collection;
import java.util.List;

/**
 * 发票识别服务
 */
public interface IRpmInvoiceRecordService {

    TableDataInfo<RpmInvoiceRecordVo> queryPageList(RpmInvoiceRecordBo bo, PageQuery pageQuery);

    List<RpmInvoiceRecordVo> queryList(RpmInvoiceRecordBo bo);

    RpmInvoiceRecordVo queryById(Long invoiceId);

    List<RpmInvoiceRecordVo> parseOssFiles(RpmInvoiceRecordBo bo);

    Boolean insertByBo(RpmInvoiceRecordBo bo);

    Boolean updateByBo(RpmInvoiceRecordBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    /** 将已保存的发票记录确认入账为预算执行 */
    int toExecution(RpmInvoiceRecordBo bo);
}
