package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 用户与组织关联 sys_user_dept
 */
@Data
@TableName("sys_user_dept")
public class SysUserDept {

    /**
     * 用户ID
     */
    @TableId(type = IdType.INPUT)
    private Long userId;

    /**
     * 组织ID
     */
    private Long deptId;

    /**
     * 是否主组织（Y/N）
     */
    private String isPrimary;

    /**
     * 是否组织负责人（Y/N）
     */
    private String isLeader;

    /**
     * 显示顺序
     */
    private Integer orderNum;

    /**
     * 租户编号
     */
    private String tenantId;

    private Long createBy;

    private Date createTime;
}
