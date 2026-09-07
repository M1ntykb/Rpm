package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 项目成员（申报表行）视图，字段名与前端表格一致
 */
@Data
public class RpmProjectMemberVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long memberId;

    private String name;

    private String gender;

    private Integer age;

    private String education;

    private String major;

    private String title;

    private String position;

    private String projectRole;

    /** 成员所在部门 */
    private Long deptId;

    /** 部门名称（展示） */
    private String deptName;

    public static RpmProjectMemberVo fromBo(RpmProjectMemberBo bo) {
        if (bo == null) {
            return null;
        }
        RpmProjectMemberVo vo = new RpmProjectMemberVo();
        vo.setName(bo.getName());
        vo.setGender(bo.getGender());
        vo.setAge(bo.getAge());
        vo.setEducation(bo.getEducation());
        vo.setMajor(bo.getMajor());
        vo.setTitle(bo.getTitle());
        vo.setPosition(bo.getPosition());
        vo.setProjectRole(bo.getProjectRole());
        vo.setDeptId(bo.getDeptId());
        return vo;
    }

    public static List<RpmProjectMemberVo> fromBos(List<RpmProjectMemberBo> bos) {
        if (bos == null || bos.isEmpty()) {
            return new ArrayList<>();
        }
        List<RpmProjectMemberVo> rows = new ArrayList<>(bos.size());
        for (RpmProjectMemberBo bo : bos) {
            RpmProjectMemberVo vo = fromBo(bo);
            if (vo != null) {
                rows.add(vo);
            }
        }
        return rows;
    }
}
