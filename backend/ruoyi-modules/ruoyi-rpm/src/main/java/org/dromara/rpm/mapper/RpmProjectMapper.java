package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Param;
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
}
