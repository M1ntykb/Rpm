package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 申报表识别结果落地回填（业务优化 5.9：解析来源标记）。
 */
@Data
public class RpmApplyFormParseApplyBo {

    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    /** 异步解析任务 ID，可空（同步解析入口无任务） */
    private Long taskId;

    private Long ossId;

    private Boolean viaOcr;

    @NotEmpty(message = "请选择要回填的字段")
    private List<String> selectedFields = new ArrayList<>();

    /** 字段 key → OCR/识别原文（与回填时勾选字段对齐） */
    private Map<String, String> ocrValues = new LinkedHashMap<>();
}
