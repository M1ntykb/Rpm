package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectUpgradeBo;
import org.dromara.rpm.domain.vo.RpmProjectUpgradeVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;

import java.util.List;

/**
 * 项目升级申报
 */
public interface IRpmProjectUpgradeService {

    TableDataInfo<RpmProjectUpgradeVo> queryPageList(RpmProjectUpgradeBo bo, PageQuery pageQuery);

    RpmProjectUpgradeVo queryById(Long upgradeId);

    List<RpmProjectVo> listEligible(String targetCategory);

    Long insertDraft(RpmProjectUpgradeBo bo);

    Boolean updateDraft(RpmProjectUpgradeBo bo);

    Boolean submit(Long upgradeId);

    Boolean deleteDraft(Long upgradeId);

    Boolean finishByWorkflow(Long upgradeId, boolean approved, String message, Long operatorId);
}
