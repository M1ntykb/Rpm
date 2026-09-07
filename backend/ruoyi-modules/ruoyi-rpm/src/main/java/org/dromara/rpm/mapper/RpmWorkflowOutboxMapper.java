package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmWorkflowOutbox;

/**
 * 工作流 Outbox Mapper（从库）。
 */
@DS("slave")
public interface RpmWorkflowOutboxMapper extends BaseMapperPlus<RpmWorkflowOutbox, RpmWorkflowOutbox> {
}
