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
import org.dromara.rpm.service.support.oss.RpmParseDownloadGuards;
import org.dromara.rpm.domain.RpmInvoiceRecord;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.domain.bo.RpmInvoiceRecordBo;
import org.dromara.rpm.domain.vo.RpmInvoiceRecordVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmInvoiceRecordMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmBudgetExecutionService;
import org.dromara.rpm.service.IRpmInvoiceRecordService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmBizChangeAuditSupport;
import org.dromara.rpm.service.support.RpmInvoiceErrorMessages;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmSysOssMasterHelper;
import org.dromara.rpm.service.support.invoice.InvoiceLocalParseService;
import org.dromara.rpm.service.support.invoice.InvoiceParseResult;
import org.dromara.rpm.service.support.oss.RpmOssBelongGuards;
import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * ?????????????/???? + ?????????
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmInvoiceRecordServiceImpl implements IRpmInvoiceRecordService {

    private final RpmInvoiceRecordMapper invoiceMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;
    private final IRpmProjectService projectService;
    private final IRpmBudgetExecutionService budgetExecutionService;
    private final RpmSysOssMasterHelper sysOssMasterHelper;
    private final InvoiceLocalParseService localParseService;
    private final RpmBizChangeAuditSupport bizChangeAuditSupport;

    @Override
    public TableDataInfo<RpmInvoiceRecordVo> queryPageList(RpmInvoiceRecordBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmInvoiceRecord> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmInvoiceRecord::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmInvoiceRecord::getProjectId, scopeIds);
            }
        }
        if (StringUtils.isNotBlank(bo.getInvoiceNumber())) {
            lqw.like(RpmInvoiceRecord::getInvoiceNumber, bo.getInvoiceNumber());
        }
        if (StringUtils.isNotBlank(bo.getParseStatus())) {
            lqw.eq(RpmInvoiceRecord::getParseStatus, bo.getParseStatus());
        }
        if (StringUtils.isNotBlank(bo.getSubjectCode())) {
            lqw.eq(RpmInvoiceRecord::getSubjectCode, bo.getSubjectCode());
        }
        lqw.orderByDesc(RpmInvoiceRecord::getInvoiceId);
        Page<RpmInvoiceRecordVo> page = invoiceMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public List<RpmInvoiceRecordVo> queryList(RpmInvoiceRecordBo bo) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmInvoiceRecord> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmInvoiceRecord::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmInvoiceRecord::getProjectId, scopeIds);
            }
        }
        if (StringUtils.isNotBlank(bo.getSubjectCode())) {
            lqw.eq(RpmInvoiceRecord::getSubjectCode, bo.getSubjectCode());
        }
        lqw.orderByDesc(RpmInvoiceRecord::getInvoiceId);
        List<RpmInvoiceRecordVo> list = invoiceMapper.selectVoList(lqw);
        fillProjectInfo(list);
        return list;
    }

    @Override
    public RpmInvoiceRecordVo queryById(Long invoiceId) {
        RpmInvoiceRecord entity = mustGet(invoiceId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        RpmInvoiceRecordVo vo = toVo(entity);
        fillProjectInfo(List.of(vo));
        return vo;
    }

    @Override
    public List<RpmInvoiceRecordVo> parseOssFiles(RpmInvoiceRecordBo bo) {
        if (bo.getProjectId() == null) {
            throw RpmInvoiceErrorMessages.projectRequired();
        }
        if (bo.getOssIds() == null || bo.getOssIds().isEmpty()) {
            throw RpmInvoiceErrorMessages.ossRequired();
        }
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        List<RpmInvoiceRecordVo> list = new ArrayList<>();
        for (Long ossId : bo.getOssIds()) {
            if (ossId == null) {
                continue;
            }
            SysOssVo oss = sysOssMasterHelper.getById(ossId);
            if (oss == null) {
                throw new ServiceException("附件不存在或无权访问", 520407);
            }
            RpmOssBelongGuards.assertOssBelongsToProject(project, oss);
            byte[] bytes = downloadOssBytes(oss);
            InvoiceParseResult parsed = localParseService.parse(bytes, oss.getOriginalName(), ossId);
            RpmInvoiceRecordVo vo = fromParseResult(parsed, bo.getProjectId());
            list.add(vo);
        }
        fillProjectInfo(list);
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmInvoiceRecordBo bo) {
        RpmInvoiceRecord add = fromBo(bo);
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectDataScopeSync.fromProject(project, add);
        if (StringUtils.isBlank(add.getParseStatus())) {
            add.setParseStatus("SUCCESS");
        }
        if (StringUtils.isBlank(add.getCollectMethod())) {
            add.setCollectMethod("UPLOAD");
        }
        return invoiceMapper.insert(add) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmInvoiceRecordBo bo) {
        RpmInvoiceRecord exist = mustGetForUpdate(bo.getInvoiceId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmProject project = projectMapper.selectById(exist.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmInvoiceRecord update = fromBo(bo);
        update.setProjectId(exist.getProjectId());
        update.setBudgetExecutionId(exist.getBudgetExecutionId());
        RpmProjectDataScopeSync.fromProject(project, update);
        boolean ok = invoiceMapper.updateById(update) > 0;
        if (ok) {
            RpmInvoiceRecord fresh = invoiceMapper.selectById(exist.getInvoiceId());
            bizChangeAuditSupport.logInvoiceUpdate(project, exist, fresh,
                StringUtils.blankToDefault(bo.getChangeReason(), "修改发票记录"));
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            if (ids.stream().anyMatch(java.util.Objects::isNull)) {
                throw RpmInvoiceErrorMessages.deletePartialMissing();
            }
            for (Long id : ids.stream().distinct().sorted().toList()) {
                RpmInvoiceRecord entity = mustGetForUpdate(id);
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        return invoiceMapper.deleteByIds(ids) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int toExecution(RpmInvoiceRecordBo bo) {
        if (bo.getInvoiceIds() == null || bo.getInvoiceIds().isEmpty()) {
            throw RpmInvoiceErrorMessages.toExecutionEmpty();
        }
        int count = 0;
        String executionType = StringUtils.isBlank(bo.getExecutionType()) ? "DAILY" : bo.getExecutionType();
        for (Long invoiceId : bo.getInvoiceIds()) {
            RpmInvoiceRecord inv = mustGetForUpdate(invoiceId);
            projectService.ensureInProgressOrCompleted(inv.getProjectId());
            projectService.ensureNotCompleted(inv.getProjectId());
            if (inv.getBudgetExecutionId() != null) {
                continue;
            }
            // 金额为空或非正数的发票不转执行（避免产生无效/负向预算执行记录）
            if (inv.getAmountWithTax() == null || inv.getAmountWithTax().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            Long budgetItemId = bo.getBudgetItemId();
            if (budgetItemId == null && StringUtils.isNotBlank(inv.getSubjectCode())) {
                budgetItemId = resolveBudgetItemId(inv.getProjectId(), inv.getSubjectCode());
            }
            RpmBudgetExecutionBo execBo = new RpmBudgetExecutionBo();
            execBo.setProjectId(inv.getProjectId());
            execBo.setBudgetItemId(budgetItemId);
            execBo.setAmount(inv.getAmountWithTax());
            execBo.setOccurDate(inv.getInvoiceDate() != null ? inv.getInvoiceDate() : new java.util.Date());
            execBo.setVoucherNo(inv.getInvoiceNumber());
            execBo.setSummary(buildSummary(inv));
            execBo.setExecutionType(executionType);
            execBo.setInvoiceRecordId(inv.getInvoiceId());
            execBo.setInvoiceOssId(inv.getOssId());
            budgetExecutionService.insertByBo(execBo);
            inv.setBudgetExecutionId(execBo.getExecutionId());
            invoiceMapper.updateById(inv);
            count++;
        }
        return count;
    }

    private static String buildSummary(RpmInvoiceRecord inv) {
        if (StringUtils.isNotBlank(inv.getSummary())) {
            String s = inv.getSummary().trim();
            return s.length() > 500 ? s.substring(0, 500) : s;
        }
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(inv.getSubjectName())) {
            sb.append('[').append(inv.getSubjectName().trim()).append(']');
        } else if (StringUtils.isNotBlank(inv.getSubjectCode())) {
            sb.append('[').append(inv.getSubjectCode()).append(']');
        }
        if (StringUtils.isNotBlank(inv.getSellerName())) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(inv.getSellerName());
        }
        if (StringUtils.isNotBlank(inv.getInvoiceType())) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(inv.getInvoiceType());
        }
        String s = sb.toString();
        return s.length() > 500 ? s.substring(0, 500) : s;
    }

    /**
     * ???????????????????????????????????????? null???????
     */
    private Long resolveBudgetItemId(Long projectId, String subjectCode) {
        if (projectId == null || StringUtils.isBlank(subjectCode)) {
            return null;
        }
        List<RpmProjectBudget> budgets = budgetMapper.selectList(
            Wrappers.<RpmProjectBudget>lambdaQuery()
                .eq(RpmProjectBudget::getProjectId, projectId)
                .ne(RpmProjectBudget::getBudgetStatus, "3")
                .orderByDesc(RpmProjectBudget::getVersionNo)
                .orderByDesc(RpmProjectBudget::getBudgetId)
                .last("LIMIT 5"));
        for (RpmProjectBudget budget : budgets) {
            RpmProjectBudgetItem item = budgetItemMapper.selectOne(
                Wrappers.<RpmProjectBudgetItem>lambdaQuery()
                    .eq(RpmProjectBudgetItem::getBudgetId, budget.getBudgetId())
                    .eq(RpmProjectBudgetItem::getSubjectCode, subjectCode)
                    .last("LIMIT 1"));
            if (item != null) {
                return item.getItemId();
            }
        }
        return null;
    }

    private void fillProjectInfo(List<RpmInvoiceRecordVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmInvoiceRecordVo::getProjectId).filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmInvoiceRecordVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private byte[] downloadOssBytes(SysOssVo oss) {
        // 安全：解析前限流下载（50MB 上限），防超大文件解析 DoS
        return RpmParseDownloadGuards.downloadLimited(oss);
    }

    private RpmInvoiceRecord mustGet(Long invoiceId) {
        RpmInvoiceRecord entity = invoiceMapper.selectById(invoiceId);
        if (entity == null) {
            throw RpmInvoiceErrorMessages.notFound();
        }
        return entity;
    }

    private RpmInvoiceRecord mustGetForUpdate(Long invoiceId) {
        RpmInvoiceRecord entity = invoiceMapper.selectByIdForUpdate(invoiceId);
        if (entity == null) {
            throw RpmInvoiceErrorMessages.notFound();
        }
        return entity;
    }

    private static RpmInvoiceRecordVo fromParseResult(InvoiceParseResult r, Long projectId) {
        RpmInvoiceRecordVo vo = new RpmInvoiceRecordVo();
        vo.setProjectId(projectId);
        vo.setOssId(r.getOssId());
        vo.setInvoiceType(r.getInvoiceType());
        vo.setInvoiceCode(r.getInvoiceCode());
        vo.setInvoiceNumber(r.getInvoiceNumber());
        vo.setInvoiceDate(r.getInvoiceDate());
        vo.setCheckCode(r.getCheckCode());
        vo.setTaxAmount(r.getTaxAmount());
        vo.setAmountWithTax(r.getAmountWithTax());
        vo.setBuyerName(r.getBuyerName());
        vo.setSellerName(r.getSellerName());
        vo.setCollectMethod(r.getCollectMethod());
        vo.setParseStatus(r.getParseStatus());
        vo.setParseMessage(r.getParseMessage());
        vo.setRawText(r.getRawText());
        return vo;
    }

    private static RpmInvoiceRecord fromBo(RpmInvoiceRecordBo bo) {
        RpmInvoiceRecord e = new RpmInvoiceRecord();
        e.setInvoiceId(bo.getInvoiceId());
        e.setProjectId(bo.getProjectId());
        e.setOssId(bo.getOssId());
        e.setInvoiceType(bo.getInvoiceType());
        e.setInvoiceCode(bo.getInvoiceCode());
        e.setInvoiceNumber(bo.getInvoiceNumber());
        e.setInvoiceDate(bo.getInvoiceDate());
        e.setCheckCode(bo.getCheckCode());
        e.setTaxAmount(bo.getTaxAmount());
        e.setAmountWithTax(bo.getAmountWithTax());
        e.setBuyerName(bo.getBuyerName());
        e.setSellerName(bo.getSellerName());
        e.setSubjectCode(bo.getSubjectCode());
        e.setSubjectName(bo.getSubjectName());
        e.setSummary(bo.getSummary());
        e.setCurrency(StringUtils.isBlank(bo.getCurrency()) ? "CNY" : bo.getCurrency());
        e.setPaymentMethod(bo.getPaymentMethod());
        e.setDeptName(bo.getDeptName());
        e.setCollectMethod(bo.getCollectMethod());
        e.setParseStatus(bo.getParseStatus());
        e.setParseMessage(bo.getParseMessage());
        e.setRawText(bo.getRawText());
        e.setRemark(bo.getRemark());
        return e;
    }

    private static RpmInvoiceRecordVo toVo(RpmInvoiceRecord entity) {
        RpmInvoiceRecordVo vo = new RpmInvoiceRecordVo();
        vo.setInvoiceId(entity.getInvoiceId());
        vo.setProjectId(entity.getProjectId());
        vo.setBudgetExecutionId(entity.getBudgetExecutionId());
        vo.setOssId(entity.getOssId());
        vo.setInvoiceType(entity.getInvoiceType());
        vo.setInvoiceCode(entity.getInvoiceCode());
        vo.setInvoiceNumber(entity.getInvoiceNumber());
        vo.setInvoiceDate(entity.getInvoiceDate());
        vo.setCheckCode(entity.getCheckCode());
        vo.setTaxAmount(entity.getTaxAmount());
        vo.setAmountWithTax(entity.getAmountWithTax());
        vo.setBuyerName(entity.getBuyerName());
        vo.setSellerName(entity.getSellerName());
        vo.setSubjectCode(entity.getSubjectCode());
        vo.setSubjectName(entity.getSubjectName());
        vo.setSummary(entity.getSummary());
        vo.setCurrency(entity.getCurrency());
        vo.setPaymentMethod(entity.getPaymentMethod());
        vo.setDeptName(entity.getDeptName());
        vo.setCollectMethod(entity.getCollectMethod());
        vo.setParseStatus(entity.getParseStatus());
        vo.setParseMessage(entity.getParseMessage());
        vo.setRawText(entity.getRawText());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}
