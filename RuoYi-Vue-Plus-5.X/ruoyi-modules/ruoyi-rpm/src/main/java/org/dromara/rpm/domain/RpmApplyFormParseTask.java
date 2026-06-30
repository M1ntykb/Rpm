package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 申报表解析异步任务 rpm_apply_form_parse_task（从库 slave）。
 * <p>记录 OCR 异步解析任务的状态机、进度、结果与失败原因，供前端轮询与运维观测。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_apply_form_parse_task")
public class RpmApplyFormParseTask extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 任务状态枚举值：PENDING / RUNNING / SUCCESS / FAILED / CANCELED */
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_CANCELED = "CANCELED";

    /** 阶段枚举值 */
    public static final String STAGE_DOWNLOAD = "DOWNLOAD";
    public static final String STAGE_EXTRACT_TEXT = "EXTRACT_TEXT";
    public static final String STAGE_OCR_FULL = "OCR_FULL";
    public static final String STAGE_OCR_MEMBER = "OCR_MEMBER";
    public static final String STAGE_PARSE_TEMPLATE = "PARSE_TEMPLATE";
    public static final String STAGE_DONE = "DONE";

    @TableId(value = "task_id", type = IdType.AUTO)
    private Long taskId;

    private Long projectId;

    private Long ossId;

    /** PENDING/RUNNING/SUCCESS/FAILED/CANCELED */
    private String taskStatus;

    /** DOWNLOAD/EXTRACT_TEXT/OCR_FULL/OCR_MEMBER/PARSE_TEMPLATE/DONE */
    private String stage;

    /** 0-100 */
    private Integer progress;

    /** 是否启用 OCR（提交时按 ocr-enabled 配置写入） */
    private Integer enableOcr;

    /** 实际是否走了 OCR（解析完成后回写） */
    private Integer viaOcr;

    /** 成功时的 RpmApplyFormParseVo JSON */
    private String resultVoJson;

    private String failCode;

    private String failMsg;

    /** 申报表文件 MD5（结果缓存键之一，下载后计算） */
    private String fileMd5;

    private Date startedTime;

    private Date finishedTime;

    /** 总耗时毫秒 */
    private Long elapsedMs;

    @TableLogic
    private String delFlag;
}
