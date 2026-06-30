package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 申报表解析异步任务查询 VO（前端轮询返回）。
 * <p>由 service 手工从 {@link org.dromara.rpm.domain.RpmApplyFormParseTask} 转换：
 * {@code taskStatus → status}、{@code resultVoJson → resultVo}（JSON 反序列化），
 * 故未使用 @AutoMapper（字段名与类型差异较多，手工转换更清晰）。
 */
@Data
public class RpmApplyFormParseTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long taskId;

    private Long projectId;

    private Long ossId;

    /** PENDING/RUNNING/SUCCESS/FAILED/CANCELED */
    private String status;

    /** DOWNLOAD/EXTRACT_TEXT/OCR_FULL/OCR_MEMBER/PARSE_TEMPLATE/DONE */
    private String stage;

    /** 0-100 */
    private Integer progress;

    /** 实际是否走了 OCR */
    private Boolean viaOcr;

    /** 总耗时毫秒（finished_time - started_time） */
    private Long elapsedMs;

    /** 成功时的解析结果（status=SUCCESS 时填充，其余为 null） */
    private RpmApplyFormParseVo resultVo;

    /** 失败消息（status=FAILED 时填充） */
    private String failMsg;

    private Date startedTime;

    private Date finishedTime;
}
