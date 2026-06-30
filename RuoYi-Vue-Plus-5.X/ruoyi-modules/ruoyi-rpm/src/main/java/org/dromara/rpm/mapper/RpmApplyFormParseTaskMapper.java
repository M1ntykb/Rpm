package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmApplyFormParseTask;
import org.dromara.rpm.domain.vo.RpmApplyFormParseTaskVo;

/**
 * 申报表解析异步任务 Mapper（从库 slave）。
 */
@DS("slave")
public interface RpmApplyFormParseTaskMapper extends BaseMapperPlus<RpmApplyFormParseTask, RpmApplyFormParseTaskVo> {
}
