package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProjectCoopExt;
import org.dromara.rpm.domain.RpmProjectOpenExt;
import org.dromara.rpm.domain.bo.RpmProjectCoopExtBo;
import org.dromara.rpm.domain.bo.RpmProjectOpenExtBo;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.domain.vo.RpmProjectCoopExtVo;
import org.dromara.rpm.domain.vo.RpmProjectOpenExtVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectCoopExtMapper;
import org.dromara.rpm.mapper.RpmProjectOpenExtMapper;
import org.springframework.stereotype.Component;

/**
 * 开放/合作扩展表读写
 */
@Component
@RequiredArgsConstructor
public class RpmProjectSpecialExtSupport {

    private final RpmProjectOpenExtMapper openExtMapper;
    private final RpmProjectCoopExtMapper coopExtMapper;

    public void saveExt(Long projectId, String projectKind, RpmProjectOpenExtBo openExt, RpmProjectCoopExtBo coopExt) {
        if (projectId == null) {
            return;
        }
        String kind = RpmProjectKind.normalize(projectKind);
        if (RpmProjectKind.OPEN_TOPIC.equals(kind) && openExt != null) {
            RpmProjectOpenExt row = openExtMapper.selectById(projectId);
            if (row == null) {
                row = new RpmProjectOpenExt();
                row.setProjectId(projectId);
                copyOpen(openExt, row);
                openExtMapper.insert(row);
            } else {
                copyOpen(openExt, row);
                openExtMapper.updateById(row);
            }
        }
        if (RpmProjectKind.COOP_RD.equals(kind) && coopExt != null) {
            RpmProjectCoopExt row = coopExtMapper.selectById(projectId);
            if (row == null) {
                row = new RpmProjectCoopExt();
                row.setProjectId(projectId);
                copyCoop(coopExt, row);
                coopExtMapper.insert(row);
            } else {
                copyCoop(coopExt, row);
                coopExtMapper.updateById(row);
            }
        }
    }

    public void fillVo(RpmProjectVo vo) {
        if (vo == null || vo.getProjectId() == null) {
            return;
        }
        String kind = RpmProjectKind.normalize(vo.getProjectKind());
        if (RpmProjectKind.OPEN_TOPIC.equals(kind)) {
            RpmProjectOpenExt row = openExtMapper.selectById(vo.getProjectId());
            if (row != null) {
                vo.setOpenExt(toOpenVo(row));
            }
        }
        if (RpmProjectKind.COOP_RD.equals(kind)) {
            RpmProjectCoopExt row = coopExtMapper.selectById(vo.getProjectId());
            if (row != null) {
                vo.setCoopExt(toCoopVo(row));
            }
        }
    }

    /**
     * 预申报/正式申报：开放须有年度+指南名，合作须有单位+方式。
     */
    public void assertRequiredOnSubmit(Long projectId, String projectKind) {
        if (projectId == null || !RpmProjectKind.isSpecial(projectKind)) {
            return;
        }
        String kind = RpmProjectKind.normalize(projectKind);
        if (RpmProjectKind.OPEN_TOPIC.equals(kind)) {
            RpmProjectOpenExt row = openExtMapper.selectById(projectId);
            if (row == null || row.getOpenYear() == null || StringUtils.isBlank(row.getGuideName())) {
                throw RpmProjectLifecycleErrorMessages.openTopicExtRequired();
            }
            return;
        }
        if (RpmProjectKind.COOP_RD.equals(kind)) {
            RpmProjectCoopExt row = coopExtMapper.selectById(projectId);
            if (row == null || StringUtils.isBlank(row.getPartnerOrgName()) || StringUtils.isBlank(row.getCooperationMode())) {
                throw RpmProjectLifecycleErrorMessages.coopRdExtRequired();
            }
        }
    }

    private static void copyOpen(RpmProjectOpenExtBo bo, RpmProjectOpenExt row) {
        row.setOpenYear(bo.getOpenYear());
        row.setGuideName(bo.getGuideName());
        row.setHostUnit(bo.getHostUnit());
        row.setApplicantOrg(bo.getApplicantOrg());
        row.setEligibilityNote(bo.getEligibilityNote());
        row.setGuideOssIds(bo.getGuideOssIds());
    }

    private static void copyCoop(RpmProjectCoopExtBo bo, RpmProjectCoopExt row) {
        row.setPartnerOrgName(bo.getPartnerOrgName());
        row.setPartnerContact(bo.getPartnerContact());
        row.setCooperationMode(bo.getCooperationMode());
        row.setIpArrangement(bo.getIpArrangement());
        row.setSelfFunding(bo.getSelfFunding());
        row.setPartnerFunding(bo.getPartnerFunding());
        row.setAgreementOssIds(bo.getAgreementOssIds());
    }

    private static RpmProjectOpenExtVo toOpenVo(RpmProjectOpenExt row) {
        RpmProjectOpenExtVo vo = new RpmProjectOpenExtVo();
        vo.setProjectId(row.getProjectId());
        vo.setOpenYear(row.getOpenYear());
        vo.setGuideName(row.getGuideName());
        vo.setHostUnit(row.getHostUnit());
        vo.setApplicantOrg(row.getApplicantOrg());
        vo.setEligibilityNote(row.getEligibilityNote());
        vo.setGuideOssIds(row.getGuideOssIds());
        return vo;
    }

    private static RpmProjectCoopExtVo toCoopVo(RpmProjectCoopExt row) {
        RpmProjectCoopExtVo vo = new RpmProjectCoopExtVo();
        vo.setProjectId(row.getProjectId());
        vo.setPartnerOrgName(row.getPartnerOrgName());
        vo.setPartnerContact(row.getPartnerContact());
        vo.setCooperationMode(row.getCooperationMode());
        vo.setIpArrangement(row.getIpArrangement());
        vo.setSelfFunding(row.getSelfFunding());
        vo.setPartnerFunding(row.getPartnerFunding());
        vo.setAgreementOssIds(row.getAgreementOssIds());
        return vo;
    }
}
