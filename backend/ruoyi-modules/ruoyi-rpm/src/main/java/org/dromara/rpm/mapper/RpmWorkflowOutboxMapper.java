package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.dromara.rpm.domain.RpmWorkflowOutbox;

import java.util.Date;
import java.util.List;

/**
 * 工作流 Outbox Mapper（从库）。
 */
@DS("slave")
public interface RpmWorkflowOutboxMapper extends BaseMapper<RpmWorkflowOutbox> {

    /**
     * 领取待处理行并写入 claim_token。超时 PROCESSING 可被回收；若已有 flow_instance_id，
     * 消费者只完成写回、不再 startWorkFlow。markSucceeded/markFailed 必须带同一 token。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("""
        UPDATE rpm_workflow_outbox
        SET status = 'PROCESSING',
            attempt_count = IFNULL(attempt_count, 0) + 1,
            claim_token = #{claimToken},
            update_time = #{now}
        WHERE outbox_id = #{outboxId}
          AND (
            (status IN ('PENDING', 'FAILED') AND (next_retry_time IS NULL OR next_retry_time <= #{now}))
            OR (status = 'PROCESSING' AND update_time <= #{staleBefore})
          )
        """)
    int claim(@Param("outboxId") Long outboxId,
              @Param("now") Date now,
              @Param("staleBefore") Date staleBefore,
              @Param("claimToken") String claimToken);

    @InterceptorIgnore(tenantLine = "true")
    @Select("""
        SELECT outbox_id
        FROM rpm_workflow_outbox
        WHERE (
            (status IN ('PENDING', 'FAILED') AND (next_retry_time IS NULL OR next_retry_time <= #{now}))
            OR (status = 'PROCESSING' AND update_time <= #{staleBefore})
          )
        ORDER BY next_retry_time ASC, outbox_id ASC
        LIMIT #{limit}
        """)
    List<Long> selectDueIds(@Param("now") Date now, @Param("staleBefore") Date staleBefore, @Param("limit") int limit);

    @InterceptorIgnore(tenantLine = "true")
    default RpmWorkflowOutbox selectByIdForUpdate(Long outboxId) {
        return selectOne(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
            .eq(RpmWorkflowOutbox::getOutboxId, outboxId)
            .last(" FOR UPDATE"));
    }
}
