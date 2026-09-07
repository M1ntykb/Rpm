package org.dromara.rpm.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 新增科研项目命令（FIND-07）。字段白名单与 {@link RpmProjectSaveBo} 相同。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmProjectCreateBo extends RpmProjectSaveBo {
}
