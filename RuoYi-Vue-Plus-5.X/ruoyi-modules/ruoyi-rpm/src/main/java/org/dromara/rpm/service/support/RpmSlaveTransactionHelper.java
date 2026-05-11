package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 在工作流主库事务内触发的回调中，将科研库（从库）读写放入<strong>新事务</strong>并固定数据源，
 * 避免参与外层主库事务导致 {@code @DS("slave")} 失效、Mapper 误连主库。
 *
 * <p>与 {@link RpmWorkflowMasterTransactionHelper} 对称：主库起流用 Master Helper，流程办结回写 RPM 表用本类。</p>
 */
@Component
public class RpmSlaveTransactionHelper {

    @DS("slave")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void runInNewSlaveTransaction(Runnable runnable) {
        runnable.run();
    }
}
