package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 项目成员变更快照与落库（字段变更申请审批通过后替换申报成员行）
 */
@Component
@RequiredArgsConstructor
public class RpmProjectMemberChangeSupport {

    public static final String MEMBER_ROLE_DECL = "DECL";

    private final RpmProjectMemberMapper projectMemberMapper;

    public List<RpmProjectMemberBo> loadDeclMemberBos(Long projectId) {
        List<RpmProjectMember> list = projectMemberMapper.selectList(
            Wrappers.<RpmProjectMember>lambdaQuery()
                .eq(RpmProjectMember::getProjectId, projectId)
                .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL)
                .orderByAsc(RpmProjectMember::getSortOrder)
                .orderByAsc(RpmProjectMember::getMemberId));
        List<RpmProjectMemberBo> bos = new ArrayList<>(list.size());
        for (RpmProjectMember m : list) {
            RpmProjectMemberBo bo = new RpmProjectMemberBo();
            bo.setName(m.getMemberName());
            bo.setGender(m.getGender());
            bo.setAge(m.getAge());
            bo.setEducation(m.getEducation());
            bo.setMajor(m.getMajor());
            bo.setTitle(m.getMemberTitle());
            bo.setPosition(m.getMemberPosition());
            bo.setProjectRole(m.getProjectRole());
            bos.add(bo);
        }
        return bos;
    }

    public void replaceDeclMembers(Long projectId, List<RpmProjectMemberBo> members) {
        projectMemberMapper.delete(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, projectId)
            .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL));
        if (members == null || members.isEmpty()) {
            return;
        }
        int sort = 0;
        for (RpmProjectMemberBo row : members) {
            if (isMemberRowEmpty(row)) {
                continue;
            }
            RpmProjectMember e = new RpmProjectMember();
            e.setProjectId(projectId);
            e.setMemberName(StringUtils.trim(row.getName()));
            e.setGender(StringUtils.trim(row.getGender()));
            e.setAge(row.getAge());
            e.setEducation(StringUtils.trim(row.getEducation()));
            e.setMajor(StringUtils.trim(row.getMajor()));
            e.setMemberTitle(StringUtils.trim(row.getTitle()));
            e.setMemberPosition(StringUtils.trim(row.getPosition()));
            e.setProjectRole(StringUtils.trim(row.getProjectRole()));
            e.setMemberRole(MEMBER_ROLE_DECL);
            e.setSortOrder(sort++);
            projectMemberMapper.insert(e);
        }
    }

    public boolean membersEqual(List<RpmProjectMemberBo> a, List<RpmProjectMemberBo> b) {
        return normalize(a).equals(normalize(b));
    }

    public int memberCount(List<RpmProjectMemberBo> members) {
        if (members == null) {
            return 0;
        }
        int count = 0;
        for (RpmProjectMemberBo row : members) {
            if (!isMemberRowEmpty(row)) {
                count++;
            }
        }
        return count;
    }

    private List<String> normalize(List<RpmProjectMemberBo> members) {
        List<String> keys = new ArrayList<>();
        if (members == null) {
            return keys;
        }
        for (RpmProjectMemberBo row : members) {
            if (isMemberRowEmpty(row)) {
                continue;
            }
            keys.add(memberKey(row));
        }
        return keys;
    }

    private static String memberKey(RpmProjectMemberBo row) {
        return String.join("|",
            nullToEmpty(row.getName()),
            nullToEmpty(row.getGender()),
            String.valueOf(row.getAge()),
            nullToEmpty(row.getEducation()),
            nullToEmpty(row.getMajor()),
            nullToEmpty(row.getTitle()),
            nullToEmpty(row.getPosition()),
            nullToEmpty(row.getProjectRole()));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean isMemberRowEmpty(RpmProjectMemberBo row) {
        if (row == null) {
            return true;
        }
        if (row.getAge() != null) {
            return false;
        }
        return StringUtils.isBlank(row.getName())
            && StringUtils.isBlank(row.getGender())
            && StringUtils.isBlank(row.getEducation())
            && StringUtils.isBlank(row.getMajor())
            && StringUtils.isBlank(row.getTitle())
            && StringUtils.isBlank(row.getPosition())
            && StringUtils.isBlank(row.getProjectRole());
    }
}
