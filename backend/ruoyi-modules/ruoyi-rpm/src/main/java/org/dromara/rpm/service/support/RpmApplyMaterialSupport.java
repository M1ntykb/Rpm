package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 预检与正式提交共用材料要求；分类规则可以追加材料要求，默认制度要求保持兼容。 */
@Component
@RequiredArgsConstructor
public class RpmApplyMaterialSupport {
    private static final List<String> FORMAL_CODES = List.of("TASK_BOOK", "IMPLEMENTATION_PLAN");
    private final RpmProjectDocTypeMapper docTypeMapper;
    private final RpmProjectFileMapper fileMapper;

    public boolean hasMaterial(RpmProject project, String typeCode) {
        if ("APPLY_FORM".equals(typeCode)) {
            return StringUtils.isNotBlank(project.getApplyAttachmentOssIds());
        }
        List<RpmProjectDocType> types = types(project, typeCode);
        return types.stream().anyMatch(type -> hasFile(project.getProjectId(), type.getDocTypeId()));
    }

    public List<Map<String, String>> formalFailures(RpmProject project) {
        List<Map<String, String>> result = new ArrayList<>();
        // 历史合并申报材料仍按旧制度兼容。
        boolean legacy = hasMaterial(project, "APPLY_REPORT");
        if (!legacy && !hasMaterial(project, "APPLY_FORM")) {
            result.add(issue("APPLY_FORM", "缺少申报表"));
        }
        for (String code : FORMAL_CODES) {
            List<RpmProjectDocType> types = types(project, code);
            if (types.isEmpty()) {
                result.add(issue(code, "材料类型尚未配置：" + code + "，请联系科研管理员"));
            } else if (!legacy && types.stream().noneMatch(type -> hasFile(project.getProjectId(), type.getDocTypeId()))) {
                String name = "TASK_BOOK".equals(code) ? "带项目编号的任务书" : StringUtils.blankToDefault(types.get(0).getTypeName(), code);
                result.add(issue(code, "缺少" + name));
            }
        }
        return result;
    }

    public void assertFormal(RpmProject project) {
        for (String code : FORMAL_CODES) {
            if (types(project, code).isEmpty()) {
                throw RpmProjectLifecycleErrorMessages.formalApplyDocTypeMissing(code);
            }
        }
        List<Map<String, String>> fails = formalFailures(project);
        if (!fails.isEmpty()) {
            throw RpmProjectLifecycleErrorMessages.formalApplyFilesMissing(
                String.join("、", fails.stream().map(item -> item.get("message")).toList()));
        }
    }

    private List<RpmProjectDocType> types(RpmProject project, String code) {
        return docTypeMapper.selectList(Wrappers.<RpmProjectDocType>lambdaQuery()
            .eq(RpmProjectDocType::getTenantId, StringUtils.blankToDefault(project.getTenantId(), "000000"))
            .eq(RpmProjectDocType::getTypeCode, code).eq(RpmProjectDocType::getStatus, "0"));
    }

    private boolean hasFile(Long projectId, Long typeId) {
        return fileMapper.selectCount(Wrappers.<RpmProjectFile>lambdaQuery()
            .eq(RpmProjectFile::getProjectId, projectId).eq(RpmProjectFile::getDocTypeId, typeId)) > 0;
    }

    private Map<String, String> issue(String code, String message) {
        return Map.of("ruleCode", "MATERIAL_" + code, "fieldCode", "material:" + code, "message", message);
    }
}
