package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.oss.core.OssClient;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectContract;
import org.dromara.rpm.domain.bo.RpmProjectContractBo;
import org.dromara.rpm.domain.vo.RpmProjectContractVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectContractMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectContractService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmContractErrorMessages;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmSysOssMasterHelper;
import org.dromara.rpm.service.support.contract.ContractLocalParseService;
import org.dromara.rpm.service.support.contract.ContractParseResult;
import org.dromara.rpm.service.support.oss.RpmOssBelongGuards;
import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 项目合同服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectContractServiceImpl implements IRpmProjectContractService {

    private final RpmProjectContractMapper contractMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;
    private final RpmSysOssMasterHelper sysOssMasterHelper;
    private final ContractLocalParseService contractLocalParseService;

    @Override
    public TableDataInfo<RpmProjectContractVo> queryPageList(RpmProjectContractBo bo, PageQuery pageQuery) {
        Page<RpmProjectContractVo> page = contractMapper.selectVoPage(pageQuery.build(), buildQuery(bo));
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public List<RpmProjectContractVo> queryList(RpmProjectContractBo bo) {
        List<RpmProjectContractVo> list = contractMapper.selectVoList(buildQuery(bo));
        fillProjectInfo(list);
        return list;
    }

    private LambdaQueryWrapper<RpmProjectContract> buildQuery(RpmProjectContractBo bo) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmProjectContract> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectContract::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmProjectContract::getProjectId, scopeIds);
            }
        }
        if (StringUtils.isNotBlank(bo.getContractName())) {
            lqw.like(RpmProjectContract::getContractName, bo.getContractName());
        }
        if (StringUtils.isNotBlank(bo.getContractNo())) {
            lqw.like(RpmProjectContract::getContractNo, bo.getContractNo());
        }
        if (StringUtils.isNotBlank(bo.getContractStatus())) {
            lqw.eq(RpmProjectContract::getContractStatus, bo.getContractStatus());
        }
        if (StringUtils.isNotBlank(bo.getContractType())) {
            lqw.eq(RpmProjectContract::getContractType, bo.getContractType());
        }
        lqw.orderByDesc(RpmProjectContract::getContractId);
        return lqw;
    }

    @Override
    public RpmProjectContractVo queryById(Long contractId) {
        RpmProjectContract entity = mustGet(contractId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        RpmProjectContractVo vo = toVo(entity);
        fillProjectInfo(List.of(vo));
        return vo;
    }

    @Override
    public RpmProjectContractVo parseAttachment(RpmProjectContractBo bo) {
        if (bo.getProjectId() == null) {
            throw new ServiceException("请选择项目", 520504);
        }
        if (bo.getOssIds() == null || bo.getOssIds().isEmpty()) {
            throw new ServiceException("请先上传合同附件", 520505);
        }
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        Long ossId = bo.getOssIds().get(0);
        SysOssVo oss = sysOssMasterHelper.getById(ossId);
        if (oss == null) {
            throw new ServiceException("附件不存在或无权访问", 520506);
        }
        RpmOssBelongGuards.assertOssBelongsToProject(project, oss);
        byte[] bytes = downloadOssBytes(oss);
        ContractParseResult parsed = contractLocalParseService.parse(bytes, oss.getOriginalName(), ossId);
        RpmProjectContractVo vo = new RpmProjectContractVo();
        vo.setProjectId(bo.getProjectId());
        vo.setContractNo(parsed.getContractNo());
        vo.setContractName(parsed.getContractName());
        vo.setPartyA(parsed.getPartyA());
        vo.setPartyB(parsed.getPartyB());
        vo.setLegalEntity(parsed.getLegalEntity());
        vo.setAmountExclTax(parsed.getAmountExclTax());
        vo.setTaxRate(parsed.getTaxRate());
        vo.setAmountInclTax(parsed.getAmountInclTax());
        vo.setCurrency(parsed.getCurrency());
        vo.setStartDate(parsed.getStartDate());
        vo.setEndDate(parsed.getEndDate());
        vo.setSignDate(parsed.getSignDate());
        vo.setPartyAContact(parsed.getPartyAContact());
        vo.setPartyAPhone(parsed.getPartyAPhone());
        vo.setMainClauses(parsed.getMainClauses());
        vo.setMainOssId(ossId);
        vo.setAttachmentOssIds(String.valueOf(ossId));
        vo.setRemark(parsed.getParseMessage());
        fillProjectInfo(List.of(vo));
        return vo;
    }

    private byte[] downloadOssBytes(SysOssVo oss) {
        OssClient storage = OssFactory.instance(oss.getService());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        storage.download(oss.getFileName(), out, null);
        return out.toByteArray();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmProjectContractBo bo) {
        RpmProjectContract add = fromBo(bo);
        normalizeAmounts(add);
        if (StringUtils.isBlank(add.getContractName())) {
            throw RpmContractErrorMessages.nameRequired();
        }
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectDataScopeSync.fromProject(project, add);
        if (StringUtils.isBlank(add.getContractStatus())) {
            add.setContractStatus("DRAFT");
        }
        if (StringUtils.isBlank(add.getCurrency())) {
            add.setCurrency("CNY");
        }
        if (add.getCopies() == null) {
            add.setCopies(2);
        }
        if (StringUtils.isBlank(add.getStampedUploaded())) {
            add.setStampedUploaded("0");
        }
        return contractMapper.insert(add) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmProjectContractBo bo) {
        RpmProjectContract exist = mustGetForUpdate(bo.getContractId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmProject project = projectMapper.selectById(exist.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectContract update = fromBo(bo);
        update.setProjectId(exist.getProjectId());
        normalizeAmounts(update);
        if (StringUtils.isBlank(update.getContractName())) {
            throw RpmContractErrorMessages.nameRequired();
        }
        RpmProjectDataScopeSync.fromProject(project, update);
        return contractMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            if (ids.stream().anyMatch(java.util.Objects::isNull)) {
                throw RpmContractErrorMessages.deletePartialMissing();
            }
            for (Long id : ids.stream().distinct().sorted().toList()) {
                RpmProjectContract entity = mustGetForUpdate(id);
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        return contractMapper.deleteByIds(ids) > 0;
    }

    private void normalizeAmounts(RpmProjectContract e) {
        if (e.getAmountExclTax() != null && e.getTaxRate() != null && e.getAmountInclTax() == null) {
            BigDecimal rate = e.getTaxRate().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
            e.setAmountInclTax(e.getAmountExclTax().multiply(BigDecimal.ONE.add(rate)).setScale(2, RoundingMode.HALF_UP));
        }
        if (e.getExchangeRate() == null) {
            e.setExchangeRate(BigDecimal.ONE);
        }
        if (e.getAmountInclTax() != null) {
            e.setAmountCny(e.getAmountInclTax().multiply(e.getExchangeRate()).setScale(2, RoundingMode.HALF_UP));
        }
    }

    private void fillProjectInfo(List<RpmProjectContractVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectContractVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectContractVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private RpmProjectContract mustGet(Long contractId) {
        RpmProjectContract entity = contractMapper.selectById(contractId);
        if (entity == null) {
            throw RpmContractErrorMessages.notFound();
        }
        return entity;
    }

    private RpmProjectContract mustGetForUpdate(Long contractId) {
        RpmProjectContract entity = contractMapper.selectByIdForUpdate(contractId);
        if (entity == null) {
            throw RpmContractErrorMessages.notFound();
        }
        return entity;
    }

    private static RpmProjectContract fromBo(RpmProjectContractBo bo) {
        RpmProjectContract e = new RpmProjectContract();
        e.setContractId(bo.getContractId());
        e.setProjectId(bo.getProjectId());
        e.setApplicantName(bo.getApplicantName());
        e.setApplyDate(bo.getApplyDate());
        e.setContractNo(bo.getContractNo());
        e.setApplyDeptName(bo.getApplyDeptName());
        e.setContractName(bo.getContractName());
        e.setLegalEntity(bo.getLegalEntity());
        e.setPartyA(bo.getPartyA());
        e.setPartyB(bo.getPartyB());
        e.setAmountExclTax(bo.getAmountExclTax());
        e.setTaxRate(bo.getTaxRate());
        e.setAmountInclTax(bo.getAmountInclTax());
        e.setCurrency(bo.getCurrency());
        e.setExchangeRate(bo.getExchangeRate());
        e.setAmountCny(bo.getAmountCny());
        e.setContractType(bo.getContractType());
        e.setContractStatus(bo.getContractStatus());
        e.setStartDate(bo.getStartDate());
        e.setEndDate(bo.getEndDate());
        e.setSignDate(bo.getSignDate());
        e.setPartyAContact(bo.getPartyAContact());
        e.setPartyAPhone(bo.getPartyAPhone());
        e.setCopies(bo.getCopies());
        e.setMainClauses(bo.getMainClauses());
        e.setRiskAssessment(bo.getRiskAssessment());
        e.setReviewOpinionFollowup(bo.getReviewOpinionFollowup());
        e.setStampedUploaded(bo.getStampedUploaded());
        e.setMainOssId(bo.getMainOssId());
        e.setAttachmentOssIds(bo.getAttachmentOssIds());
        e.setRemark(bo.getRemark());
        return e;
    }

    private static RpmProjectContractVo toVo(RpmProjectContract entity) {
        RpmProjectContractVo vo = new RpmProjectContractVo();
        vo.setContractId(entity.getContractId());
        vo.setProjectId(entity.getProjectId());
        vo.setApplicantName(entity.getApplicantName());
        vo.setApplyDate(entity.getApplyDate());
        vo.setContractNo(entity.getContractNo());
        vo.setApplyDeptName(entity.getApplyDeptName());
        vo.setContractName(entity.getContractName());
        vo.setLegalEntity(entity.getLegalEntity());
        vo.setPartyA(entity.getPartyA());
        vo.setPartyB(entity.getPartyB());
        vo.setAmountExclTax(entity.getAmountExclTax());
        vo.setTaxRate(entity.getTaxRate());
        vo.setAmountInclTax(entity.getAmountInclTax());
        vo.setCurrency(entity.getCurrency());
        vo.setExchangeRate(entity.getExchangeRate());
        vo.setAmountCny(entity.getAmountCny());
        vo.setContractType(entity.getContractType());
        vo.setContractStatus(entity.getContractStatus());
        vo.setStartDate(entity.getStartDate());
        vo.setEndDate(entity.getEndDate());
        vo.setSignDate(entity.getSignDate());
        vo.setPartyAContact(entity.getPartyAContact());
        vo.setPartyAPhone(entity.getPartyAPhone());
        vo.setCopies(entity.getCopies());
        vo.setMainClauses(entity.getMainClauses());
        vo.setRiskAssessment(entity.getRiskAssessment());
        vo.setReviewOpinionFollowup(entity.getReviewOpinionFollowup());
        vo.setStampedUploaded(entity.getStampedUploaded());
        vo.setMainOssId(entity.getMainOssId());
        vo.setAttachmentOssIds(entity.getAttachmentOssIds());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}
