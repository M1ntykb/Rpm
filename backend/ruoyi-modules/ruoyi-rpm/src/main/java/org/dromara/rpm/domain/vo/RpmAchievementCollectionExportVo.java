package org.dromara.rpm.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 成果归集导出行（首行为合计，后续为各类型条数）
 */
@Data
@ExcelIgnoreUnannotated
public class RpmAchievementCollectionExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "项目ID")
    private Long projectId;

    @ExcelProperty(value = "成果类型/合计")
    private String achvType;

    @ExcelProperty(value = "数量")
    private Long count;
}
