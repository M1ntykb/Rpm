package org.dromara.rpm.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 更新科研项目命令（FIND-07）。{@code projectId} 由 {@code EditGroup} 校验。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RpmProjectUpdateBo extends RpmProjectSaveBo {
}
