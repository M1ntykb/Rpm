package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.vo.RpmProjectVo;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 科研项目 Mapper
 */
@DS("slave")
public interface RpmProjectMapper extends BaseMapperPlus<RpmProject, RpmProjectVo> {

    /**
     * 详情/概览等按主键读取必须带数据权限，避免仅凭 projectId 越权查看。
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    RpmProject selectById(Serializable id);

    /**
     * 默认 VO 方法在 MyBatis 代理内部调用 selectById，无法再次经过 Spring 数据权限切面。
     * 因此在实际对外调用的 VO 入口上也声明相同的数据范围。
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    default RpmProjectVo selectVoById(Serializable id) {
        return selectVoById(id, this.currentVoClass());
    }

    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    default List<RpmProjectVo> selectVoByIds(Collection<? extends Serializable> idList) {
        return selectVoByIds(idList, this.currentVoClass());
    }

    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    default <P extends IPage<RpmProjectVo>> P selectVoPage(IPage<RpmProject> page, Wrapper<RpmProject> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    default List<RpmProjectVo> selectVoList(Wrapper<RpmProject> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    @Override
    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    }, joinStr = "AND")
    List<RpmProject> selectByIds(@Param(Constants.COLL) Collection<? extends Serializable> idList);

    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    int updateById(@Param(Constants.ENTITY) RpmProject entity);

    /**
     * 同一事务内对项目主键行加锁，用于状态变更/申报提交/批量删除校验等路径，避免并发下读-改-写竞态或重复通过「待审批条数」校验。
     */
    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    }, joinStr = "AND")
    default RpmProject selectByIdForUpdate(Long projectId) {
        return selectOne(Wrappers.<RpmProject>lambdaQuery()
            .eq(RpmProject::getProjectId, projectId)
            .last(" FOR UPDATE"));
    }

    /**
     * 终止恢复在研：显式清空实际结项日。全局 updateStrategy=NOT_NULL 下 updateById 无法写出 NULL。
     * 仅恢复路径调用；不改实体字段全局 ALWAYS。
     * <p>与 {@link #updateById} 同口径加数据权限列映射；保留 tenant 插件；并限制 del_flag=0。</p>
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(applicant_user_id, leader_user_id)"),
        @DataColumn(key = "partnerDeptName", value = "partner_dept_ids")
    })
    @Update("UPDATE rpm_project SET actual_end_date = NULL WHERE project_id = #{projectId} AND del_flag = '0'")
    int clearActualEndDate(@Param("projectId") Long projectId);
}
