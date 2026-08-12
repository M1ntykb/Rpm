<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item :label="t('projectApply.labels.projectName')" prop="projectName">
              <el-input
                v-model="queryParams.projectName"
                :placeholder="t('projectApply.placeholders.fuzzyQuery')"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
            <el-form-item :label="t('projectApply.labels.projectNo')" prop="projectNo">
              <el-input
                v-model="queryParams.projectNo"
                :placeholder="t('projectApply.placeholders.projectNoFuzzy')"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
            <el-form-item :label="t('projectApply.labels.projectCategory')" prop="projectCategory">
              <el-select v-model="queryParams.projectCategory" :placeholder="t('projectApply.placeholders.all')" clearable>
                <el-option v-for="d in projectCategorySelectOptions" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('projectApply.labels.subjectAttribute')" prop="subjectAttribute">
              <el-select v-model="queryParams.subjectAttribute" :placeholder="t('projectApply.placeholders.all')" clearable>
                <el-option v-for="d in rpm_subject_attribute" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('projectApply.labels.applyStatus')" prop="applyStatusEq">
              <el-select v-model="queryParams.applyStatusEq" :placeholder="t('projectApply.placeholders.all')" clearable>
                <el-option v-for="d in rpm_apply_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('projectApply.labels.projectStatus')" prop="projectStatusEq">
              <el-select v-model="queryParams.projectStatusEq" :placeholder="t('projectApply.placeholders.all')" clearable>
                <el-option v-for="d in rpm_project_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('projectApply.labels.undertakingDept')" prop="undertakingDeptId">
              <el-tree-select
                v-model="queryParams.undertakingDeptId"
                :data="deptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                :placeholder="t('projectApply.placeholders.selectDept')"
                check-strictly
                clearable
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('projectApply.actions.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('projectApply.actions.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <feature-hint :title="t('projectApply.fundingGuide.title')" storage-key="rpm-projectApply-fundingGuide">
      <div class="text-sm leading-relaxed text-[var(--el-text-color-regular)]">
        {{ t('projectApply.fundingGuide.body') }}
        <div class="mt-2 flex flex-wrap gap-x-4 gap-y-1">
          <el-link v-hasPermi="['rpm:project:list']" type="primary" :underline="false" @click="goProjectPortfolio">
            {{ t('projectApply.fundingGuide.linkPortfolio') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budget:list']" type="primary" :underline="false" @click="goFundingBudget">
            {{ t('projectApply.fundingGuide.linkBudget') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budgetExec:list']" type="primary" :underline="false" @click="goFundingBudgetExecution">
            {{ t('projectApply.fundingGuide.linkBudgetExecution') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budgetManage:query']" type="primary" :underline="false" @click="goFundingDashboard">
            {{ t('projectApply.fundingGuide.linkDashboard') }}
          </el-link>
          <el-link v-hasPermi="['rpm:plan:list']" type="primary" :underline="false" @click="goApplyPlan">
            {{ t('projectApply.fundingGuide.linkApplyPlan') }}
          </el-link>
          <el-link v-hasPermi="['rpm:rule:list']" type="primary" :underline="false" @click="goApplyRule">
            {{ t('projectApply.fundingGuide.linkApplyRule') }}
          </el-link>
        </div>
      </div>
    </feature-hint>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:project:export']" type="warning" plain icon="Download" @click="handleExport">{{
              t('projectApply.actions.export')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:project:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
              t('projectApply.actions.addDraft')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:project:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">
              {{ t('projectApply.actions.edit') }}
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:project:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
              t('projectApply.actions.delete')
            }}</el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <!-- 桌面表格 -->
      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectApply.tableColumns.projectNo')" align="center" prop="projectNo" min-width="140" show-overflow-tooltip>
          <template #default="scope">
            <span>{{ scope.row.projectNo || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column
          :label="t('projectApply.tableColumns.projectName')"
          align="center"
          prop="projectName"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column :label="t('projectApply.tableColumns.category')" align="center" prop="projectCategory" width="88">
          <template #default="scope">
            <span v-if="scope.row.projectCategory === RPM_PROJECT_CATEGORY_OTHER">{{ t('projectApply.form.projectCategory.otherOption') }}</span>
            <dict-tag v-else :options="rpm_project_category" :value="scope.row.projectCategory" />
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.subjectAttribute')" align="center" prop="subjectAttribute" width="120">
          <template #default="scope">
            <dict-tag :options="rpm_subject_attribute" :value="scope.row.subjectAttribute" />
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.applyStatus')" align="center" prop="applyStatus" width="100">
          <template #default="scope">
            <el-tag :type="getApplyStatusTagType(scope.row.applyStatus)" effect="light">
              <dict-tag :options="rpm_apply_status" :value="scope.row.applyStatus" />
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.projectStatus')" align="center" prop="projectStatus" width="120">
          <template #default="scope">
            <el-tag :type="getProjectStatusTagType(scope.row.projectStatus)" effect="light">
              <dict-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.leader')" align="center" prop="leaderNickName" width="100" />
        <el-table-column :label="t('projectApply.tableColumns.applicantName')" align="center" prop="applicantName" width="100" show-overflow-tooltip>
          <template #default="scope">
            <span>{{ scope.row.applicantName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column
          :label="t('projectApply.tableColumns.undertakingDept')"
          align="center"
          prop="undertakingDeptName"
          width="120"
          show-overflow-tooltip
        />
        <el-table-column :label="t('projectApply.tableColumns.totalBudget')" align="right" prop="totalBudgetAmount" width="150">
          <template #default="scope">
            <span>{{ formatAmount(scope.row.totalBudgetAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.createTime')" align="center" prop="createTime" width="165" />
        <el-table-column
          :label="t('projectApply.tableColumns.actions')"
          align="center"
          width="220"
          fixed="right"
          class-name="small-padding fixed-width"
        >
          <template #default="scope">
            <el-space :size="8" wrap>
              <el-button
                v-if="scope.row.editable"
                v-hasPermi="['rpm:project:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              >{{ t('projectApply.actions.edit') }}</el-button>
              <el-button
                v-if="scope.row.editable && scope.row.applyStatus === '0'"
                v-hasPermi="['rpm:project:remove']"
                link
                type="danger"
                icon="Delete"
                @click="handleDelete(scope.row)"
              >
                {{ t('projectApply.actions.delete') }}
              </el-button>
              <el-button
                v-if="scope.row.editable && scope.row.applyStatus === '0'"
                v-hasPermi="['rpm:project:submitPre']"
                link
                type="warning"
                @click="handleSubmitPre(scope.row)"
              >
                {{ t('projectApply.actions.submitPre') }}
              </el-button>
              <el-button
                v-if="scope.row.editable && scope.row.applyStatus === '1'"
                v-hasPermi="['rpm:project:submitFormal']"
                link
                type="danger"
                @click="handleSubmitFormal(scope.row)"
              >
                {{ t('projectApply.actions.submitFormal') }}
              </el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>

      <!-- 移动卡片 -->
      <div v-else v-loading="loading" class="mobile-card-list">
        <div v-for="row in dataList" :key="row.projectId" class="mobile-card-clickable" @click="openDetailDrawer(row)">
          <MobileDataCard
            :title="row.projectName"
            :subtitle="row.projectNo"
            :more-visible="(row.applyStatus === '0' || row.applyStatus === '1') && !!row.editable"
          >
            <template #status>
              <el-tag :type="getProjectStatusTagType(row.projectStatus)" effect="light" size="small">
                <dict-tag :options="rpm_project_status" :value="row.projectStatus" />
              </el-tag>
            </template>
            <template #fields>
              <div class="mobile-data-card__field">
                <span class="label">{{ t('projectApply.tableColumns.applyStatus') }}</span>
                <span class="value">
                  <dict-tag :options="rpm_apply_status" :value="row.applyStatus" />
                </span>
              </div>
              <div class="mobile-data-card__field">
                <span class="label">{{ t('projectApply.tableColumns.category') }}</span>
                <span class="value">
                  <dict-tag :options="rpm_project_category" :value="row.projectCategory" />
                </span>
              </div>
              <div class="mobile-data-card__field">
                <span class="label">{{ t('projectApply.tableColumns.subjectAttribute') }}</span>
                <span class="value">
                  <dict-tag :options="rpm_subject_attribute" :value="row.subjectAttribute" />
                </span>
              </div>
              <div class="mobile-data-card__field">
                <span class="label">{{ t('projectApply.tableColumns.leader') }}</span>
                <span class="value">{{ row.leaderNickName || '—' }}</span>
              </div>
              <div class="mobile-data-card__field">
                <span class="label">{{ t('projectApply.tableColumns.undertakingDept') }}</span>
                <span class="value">{{ row.undertakingDeptName || '—' }}</span>
              </div>
              <div class="mobile-data-card__field">
                <span class="label">{{ t('projectApply.tableColumns.createTime') }}</span>
                <span class="value">{{ row.createTime || '—' }}</span>
              </div>
            </template>
            <template #actions>
              <el-button
                v-if="row.editable"
                v-hasPermi="['rpm:project:edit']"
                link
                type="primary"
                size="small"
                @click="handleUpdate(row)"
              >
                {{ t('projectApply.actions.edit') }}
              </el-button>
              <el-button
                v-if="row.editable && row.applyStatus === '0'"
                v-hasPermi="['rpm:project:remove']"
                link
                type="danger"
                size="small"
                @click="handleDelete(row)"
              >
                {{ t('projectApply.actions.delete') }}
              </el-button>
            </template>
            <template #more>
              <el-dropdown-item
                v-if="row.editable && row.applyStatus === '0'"
                v-hasPermi="['rpm:project:submitPre']"
                @click="handleSubmitPre(row)"
              >
                {{ t('projectApply.actions.submitPre') }}
              </el-dropdown-item>
              <el-dropdown-item
                v-if="row.editable && row.applyStatus === '1'"
                v-hasPermi="['rpm:project:submitFormal']"
                @click="handleSubmitFormal(row)"
              >
                {{ t('projectApply.actions.submitFormal') }}
              </el-dropdown-item>
            </template>
          </MobileDataCard>
        </div>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      :width="dialogWidth"
      :top="dialogTop"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" :label-width="formLabelWidth">
        <el-row :gutter="16">
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('projectApply.form.projectName.label')" prop="projectName">
              <el-input v-model="form.projectName" :placeholder="t('projectApply.form.projectName.placeholder')" maxlength="200" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('projectApply.form.projectCategory.label')" prop="projectCategory">
              <el-select v-model="form.projectCategory" :placeholder="t('projectApply.form.projectCategory.placeholder')" @change="onCategoryChange">
                <el-option v-for="d in projectCategorySelectOptions" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
              <div v-if="form.projectCategory === RPM_PROJECT_CATEGORY_OTHER" class="text-gray-400 text-xs mt-1">
                {{ t('projectApply.form.projectCategory.otherHelp') }}
              </div>
              <!-- 「其他」类别：附带自定义类别内容，提交时拼入备注 -->
              <el-input
                v-if="form.projectCategory === RPM_PROJECT_CATEGORY_OTHER"
                v-model="categoryOtherText"
                class="mt-2"
                maxlength="50"
                show-word-limit
                clearable
                :placeholder="t('projectApply.form.projectCategory.otherInputPlaceholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.subjectAttribute.label')" prop="subjectAttribute">
              <el-select v-model="form.subjectAttribute" :placeholder="t('projectApply.form.subjectAttribute.placeholder')">
                <el-option v-for="d in rpm_subject_attribute" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
              <!-- 「其他」课题属性：附带自定义内容，提交时拼入备注 -->
              <el-input
                v-if="form.subjectAttribute === SUBJECT_ATTRIBUTE_OTHER"
                v-model="subjectAttrOtherText"
                class="mt-2"
                maxlength="50"
                show-word-limit
                clearable
                :placeholder="t('projectApply.form.subjectAttribute.otherInputPlaceholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.reportingUnit.label')" prop="reportingUnit">
              <el-input
                v-model="form.reportingUnit"
                :placeholder="t('projectApply.form.reportingUnit.placeholder')"
                maxlength="200"
                show-word-limit
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.applyFillDate.label')" prop="applyFillDate">
              <el-date-picker
                v-model="form.applyFillDate"
                type="date"
                value-format="YYYY-MM-DD"
                :placeholder="t('projectApply.form.applyFillDate.placeholder')"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.applicantName.label')" prop="applicantName">
              <el-input
                v-model="form.applicantName"
                :placeholder="t('projectApply.form.applicantName.placeholder')"
                maxlength="100"
                show-word-limit
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.applyAttachment.label')" prop="applyAttachmentOssIds">
              <FileUpload
                v-model="form.applyAttachmentOssIds"
                :upload-url="rpmOssUploadUrl"
                :data="rpmOssData"
                :limit="10"
                :file-size="20"
                class="w-full"
              />
              <div v-if="isDraftApplyForm" class="mt-2 flex flex-wrap items-center gap-2 w-full">
                <el-select
                  v-if="parseAttachmentOptions.length > 0"
                  v-model="parseAttachmentOssId"
                  :placeholder="t('projectApply.parse.attachmentSelectPh')"
                  filterable
                  class="min-w-[260px] flex-1"
                  style="max-width: 420px"
                >
                  <el-option v-for="opt in parseAttachmentOptions" :key="opt.ossId" :label="opt.label" :value="opt.ossId">
                    <span class="flex items-center justify-between gap-2 w-full">
                      <span class="truncate">{{ opt.fileName }}</span>
                      <el-tag size="small" :type="opt.fileType === 'pdf' ? 'warning' : opt.fileType === 'doc' ? 'info' : 'success'" effect="plain">
                        {{ opt.fileType.toUpperCase() }}
                      </el-tag>
                    </span>
                  </el-option>
                </el-select>
                <el-button
                  type="primary"
                  plain
                  :loading="parseLoading"
                  :disabled="!form.applyAttachmentOssIds || !form.projectId"
                  @click="handleParseApplyAttachment"
                >
                  {{ t('projectApply.form.parseFromAttachment') }}
                </el-button>
              </div>
              <div class="text-gray-400 text-xs mt-1">{{ t('projectApply.form.applyAttachment.help') }}</div>
              <div v-if="isDraftApplyForm" class="text-gray-400 text-xs mt-1">{{ t('projectApply.parse.attachmentHint') }}</div>
              <div v-if="isDraftApplyForm && !form.projectId" class="text-amber-600 text-xs mt-1">
                {{ t('projectApply.parse.saveFirst') }}
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.plan.label')" prop="planId">
              <el-select v-model="form.planId" :placeholder="t('projectApply.form.plan.placeholder')" filterable clearable style="width: 100%">
                <el-option v-for="p in filteredPlanOptions" :key="p.planId" :label="formatPlanLabel(p)" :value="p.planId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.undertakingDept.label')" prop="undertakingDeptId">
              <el-select
                v-model="form.undertakingDeptId"
                filterable
                clearable
                :placeholder="t('projectApply.form.undertakingDept.placeholder')"
                style="width: 100%"
                @change="onDeptChange"
              >
                <el-option
                  v-for="d in membershipDeptOptions"
                  :key="d.deptId"
                  :label="d.deptName"
                  :value="d.deptId"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.leaderUserId.label')" prop="leaderUserId">
              <el-select v-model="form.leaderUserId" :placeholder="t('projectApply.form.leaderUserId.placeholder')" filterable clearable>
                <el-option v-for="u in leaderOptions" :key="u.userId" :label="u.nickName" :value="u.userId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.planStartDate.label')" prop="planStartDate">
              <el-date-picker
                v-model="form.planStartDate"
                type="date"
                value-format="YYYY-MM-DD"
                :placeholder="t('projectApply.form.planStartDate.placeholder')"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.planEndDate.label')" prop="planEndDate">
              <el-date-picker
                v-model="form.planEndDate"
                type="date"
                value-format="YYYY-MM-DD"
                :placeholder="t('projectApply.form.planEndDate.placeholder')"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.totalBudgetAmount.label')" prop="totalBudgetAmount">
              <el-input-number
                :model-value="totalBudgetWanFromExpense"
                :min="0"
                :precision="2"
                :step="0.1"
                disabled
                controls-position="right"
                class="budget-wan-readonly"
                style="width: 100%"
              />
              <div class="text-gray-400 text-xs">{{ t('projectApply.form.totalBudgetAmount.help') }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('projectApply.form.appliedBudgetAmount.label')" prop="appliedBudgetAmount">
              <el-input-number
                :model-value="appliedBudgetWan"
                :min="0"
                :precision="2"
                :step="0.1"
                disabled
                controls-position="right"
                class="budget-wan-readonly"
                style="width: 100%"
              />
              <div class="text-gray-400 text-xs">{{ t('projectApply.form.appliedBudgetAmount.help') }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.keywords.label')" prop="keywords">
              <el-input v-model="form.keywords" maxlength="300" show-word-limit :placeholder="t('projectApply.form.keywords.placeholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.backgroundNecessity.label')" prop="backgroundNecessity">
              <el-input
                v-model="form.backgroundNecessity"
                type="textarea"
                :rows="6"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.backgroundNecessity.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.researchFoundation.label')" prop="researchFoundation">
              <el-input
                v-model="form.researchFoundation"
                type="textarea"
                :rows="5"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.researchFoundation.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.progressPlan.label')" prop="progressPlan">
              <el-input
                v-model="form.progressPlan"
                type="textarea"
                :rows="5"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.progressPlan.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.expectedTarget.label')" prop="expectedTarget">
              <el-input
                v-model="form.expectedTarget"
                type="textarea"
                :rows="5"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.expectedTarget.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.researchSummary.label')" prop="researchSummary">
              <el-input
                v-model="form.researchSummary"
                type="textarea"
                :rows="8"
                maxlength="8000"
                show-word-limit
                :placeholder="t('projectApply.form.researchSummary.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.innovationPoints.label')" prop="innovationPoints">
              <el-input
                v-model="form.innovationPoints"
                type="textarea"
                :rows="6"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.innovationPoints.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.technicalRoute.label')" prop="technicalRoute">
              <el-input
                v-model="form.technicalRoute"
                type="textarea"
                :rows="6"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.technicalRoute.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.expectedBenefits.label')" prop="expectedBenefits">
              <el-input
                v-model="form.expectedBenefits"
                type="textarea"
                :rows="5"
                maxlength="4000"
                show-word-limit
                :placeholder="t('projectApply.form.expectedBenefits.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('projectApply.form.remark.label')" prop="remark">
              <el-input
                v-model="form.remark"
                type="textarea"
                :rows="2"
                maxlength="500"
                show-word-limit
                :placeholder="t('projectApply.form.remark.placeholder')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-divider content-position="left">{{ t('projectApply.form.members.divider') }}</el-divider>
            <div class="mb10">
              <el-button type="primary" plain icon="Plus" @click="handleAddMember">{{ t('projectApply.form.members.addButton') }}</el-button>
            </div>
            <el-table :data="form.memberList ?? []" border size="small" max-height="280">
              <el-table-column :label="t('projectApply.form.members.columns.name')" min-width="120">
                <template #default="scope">
                  <el-input v-model="scope.row.name" :placeholder="t('projectApply.form.members.placeholders.name')" />
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.gender')" width="90">
                <template #default="scope">
                  <el-select v-model="scope.row.gender" :placeholder="t('projectApply.form.members.placeholders.gender')">
                    <el-option :label="t('projectApply.form.members.gender.male')" :value="GENDER_MALE_VALUE" />
                    <el-option :label="t('projectApply.form.members.gender.female')" :value="GENDER_FEMALE_VALUE" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.age')" width="90">
                <template #default="scope">
                  <el-input-number v-model="scope.row.age" :min="0" :max="99" controls-position="right" />
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.education')" min-width="140">
                <template #default="scope">
                  <el-select
                    v-model="scope.row.education"
                    filterable
                    allow-create
                    default-first-option
                    :placeholder="t('projectApply.form.members.placeholders.education')"
                    style="width: 100%"
                  >
                    <el-option v-for="opt in memberEducationOptions" :key="opt" :label="opt" :value="opt" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.major')" min-width="150">
                <template #default="scope">
                  <el-input v-model="scope.row.major" :placeholder="t('projectApply.form.members.placeholders.major')" />
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.title')" min-width="120">
                <template #default="scope">
                  <el-input v-model="scope.row.title" :placeholder="t('projectApply.form.members.placeholders.title')" />
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.position')" min-width="120">
                <template #default="scope">
                  <el-input v-model="scope.row.position" :placeholder="t('projectApply.form.members.placeholders.position')" />
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.projectRole')" min-width="180">
                <template #default="scope">
                  <el-input v-model="scope.row.projectRole" :placeholder="t('projectApply.form.members.placeholders.projectRole')" />
                </template>
              </el-table-column>
              <el-table-column :label="t('projectApply.form.members.columns.actions')" width="90" fixed="right">
                <template #default="scope">
                  <el-button link type="danger" icon="Delete" @click="handleRemoveMember(scope.$index)">{{
                    t('projectApply.actions.delete')
                  }}</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-col>
          <el-col :span="24">
            <el-divider content-position="left">{{ t('projectApply.budget.divider') }}</el-divider>
            <div class="flex flex-wrap items-center justify-between gap-2 mb-2">
              <p class="text-gray-500 text-xs mb-0 flex-1 min-w-[200px]">
                <span class="text-gray-500 text-xs">{{ t('projectApply.budget.descriptionHtml') }}</span>
              </p>
              <el-button
                v-if="form.projectId"
                v-hasPermi="['rpm:project:export']"
                type="primary"
                plain
                size="small"
                icon="Download"
                @click="handleExportApplyBudget"
              >
                {{ t('projectApply.budget.exportButton') }}
              </el-button>
            </div>
            <div v-for="block in APPLY_BUDGET_MAJOR_BLOCKS" :key="block.key" class="mb-4 rounded border border-[var(--el-border-color-lighter)] p-3">
              <div class="flex flex-wrap items-center gap-3 mb-2">
                <el-switch
                  v-model="majorEnabled[block.key]"
                  :disabled="!applyBudgetEditable"
                  inline-prompt
                  :active-text="t('projectApply.budget.switch.activeText')"
                  :inactive-text="t('projectApply.budget.switch.inactiveText')"
                  @change="(v: string | number | boolean) => onMajorEnabledChange(block, !!v)"
                />
                <span class="font-medium text-sm">{{ majorBlockTitle(block) }}</span>
                <el-select
                  v-if="getApplyBudgetBlockFilterOptionCodes(block, applyBudgetLines).length >= 2"
                  v-model="blockChildFilterMulti[block.key]"
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  clearable
                  filterable
                  :placeholder="t('projectApply.budget.childSelect.placeholder')"
                  style="width: min(100%, 420px)"
                  size="small"
                >
                  <el-option
                    v-for="c in getApplyBudgetBlockFilterOptionCodes(block, applyBudgetLines)"
                    :key="c"
                    :label="applyLineLabel(c)"
                    :value="c"
                  />
                </el-select>
              </div>
              <el-table v-show="majorEnabled[block.key]" :data="budgetRowsForBlock(block)" border size="small" max-height="360" class="mb-0">
                <el-table-column :label="t('projectApply.budget.tableColumns.index')" type="index" width="50" align="center" />
                <el-table-column :label="t('projectApply.budget.tableColumns.subject')" min-width="260">
                  <template #default="scope">
                    <el-input
                      v-if="applyBudgetEditable && isApplyBudgetCustomSubjectRow(scope.row.subjectCode)"
                      v-model="scope.row.subjectName"
                      :placeholder="t('projectApply.budget.customSubjectPlaceholder')"
                      maxlength="200"
                      size="small"
                      show-word-limit
                    />
                    <span
                      v-else
                      :class="{
                        'text-primary font-medium': scope.row.subjectCode?.startsWith('I'),
                        'font-medium': isApplyBudgetExpenseParentRow(scope.row.subjectCode)
                      }"
                      >{{ scope.row.subjectName }}</span
                    >
                  </template>
                </el-table-column>
                <el-table-column :label="t('projectApply.budget.tableColumns.amountWan')" width="130" align="right">
                  <template #default="scope">
                    <el-input-number
                      v-model="scope.row.amountWan"
                      :min="0"
                      :precision="4"
                      :step="0.1"
                      :disabled="!applyBudgetEditable || isApplyBudgetExpenseParentRow(scope.row.subjectCode)"
                      controls-position="right"
                      style="width: 118px"
                      @change="syncTotalFromLines"
                    />
                  </template>
                </el-table-column>
                <el-table-column :label="t('projectApply.budget.tableColumns.remark')" min-width="140">
                  <template #default="scope">
                    <el-input
                      v-model="scope.row.remark"
                      :placeholder="t('projectApply.budget.placeholders.optional')"
                      maxlength="500"
                      :disabled="!applyBudgetEditable"
                    />
                  </template>
                </el-table-column>
                <el-table-column
                  v-if="applyBudgetEditable"
                  :label="t('projectApply.budget.tableColumns.actions')"
                  width="90"
                  align="center"
                >
                  <template #default="scope">
                    <el-button
                      v-if="isApplyBudgetCustomSubjectRow(scope.row.subjectCode)"
                      link
                      type="danger"
                      icon="Delete"
                      @click="removeCustomOtherRow(scope.row.subjectCode!)"
                    >
                      {{ t('projectApply.budget.removeCustomLine') }}
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div v-if="applyBudgetEditable && majorEnabled[block.key]" class="mt-2">
                <el-button type="primary" link icon="Plus" size="small" @click="addCustomOtherRow(block)">
                  {{ t('projectApply.budget.addCustomLine') }}
                </el-button>
              </div>
            </div>
            <div class="flex flex-wrap gap-6 text-sm mb-2">
              <span>
                {{ t('projectApply.budget.summary.expenseTotalPrefix') }}<b>{{ formatBudgetWan(totalBudgetWanFromExpense) }}</b>
                {{ t('projectApply.budget.summary.correspondsTo') }} <b>{{ formatAmount(form.totalBudgetAmount ?? 0) }}</b
                >{{ t('projectApply.budget.summary.yuanSuffix') }}
              </span>
              <span>
                {{ t('projectApply.budget.summary.specialGrantTotalPrefix') }}<b>{{ formatBudgetWan(incomeGrantWan) }}</b>
              </span>
              <span>
                {{ t('projectApply.budget.summary.appliedBudgetTotalPrefix') }}<b>{{ formatBudgetWan(appliedBudgetWan) }}</b>
                {{ t('projectApply.budget.summary.correspondsTo') }} <b>{{ formatAmount(form.appliedBudgetAmount ?? 0) }}</b
                >{{ t('projectApply.budget.summary.yuanSuffix') }}
              </span>
            </div>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('projectApply.dialog.confirm') }}</el-button>
          <el-button @click="cancel">{{ t('projectApply.dialog.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 只读项目详情抽屉（移动端卡片点击进入） -->
    <el-drawer
      v-model="detailDrawer.visible"
      :title="t('projectApply.detailDrawer.title')"
      :size="isMobile ? '92%' : '50%'"
      destroy-on-close
      class="project-readonly-detail-drawer"
    >
      <div v-loading="detailDrawer.loading" class="readonly-detail-body">
        <el-descriptions v-if="detailDrawer.data" :column="isMobile ? 1 : 2" border>
          <el-descriptions-item :label="t('projectApply.tableColumns.projectNo')">{{
            detailDrawer.data.projectNo || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.projectName')">{{
            detailDrawer.data.projectName || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.category')">
            <dict-tag :options="rpm_project_category" :value="detailDrawer.data.projectCategory" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.subjectAttribute')">
            <dict-tag :options="rpm_subject_attribute" :value="detailDrawer.data.subjectAttribute" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.applyStatus')">
            <dict-tag :options="rpm_apply_status" :value="detailDrawer.data.applyStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.projectStatus')">
            <el-tag :type="getProjectStatusTagType(detailDrawer.data.projectStatus)" effect="light" size="small">
              <dict-tag :options="rpm_project_status" :value="detailDrawer.data.projectStatus" />
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.leader')">{{
            detailDrawer.data.leaderNickName || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.applicantName')">{{
            detailDrawer.data.applicantName || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.undertakingDept')">{{
            detailDrawer.data.undertakingDeptName || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.form.reportingUnit.label')">{{
            detailDrawer.data.reportingUnit || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.form.planStartDate.label')">{{
            detailDrawer.data.planStartDate || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.form.planEndDate.label')">{{
            detailDrawer.data.planEndDate || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.tableColumns.createTime')">{{
            detailDrawer.data.createTime || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.form.applyFillDate.label')">{{
            detailDrawer.data.applyFillDate || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="isMobile ? 1 : 2" :label="t('projectApply.form.researchSummary.label')">{{
            detailDrawer.data.researchSummary || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="isMobile ? 1 : 2" :label="t('projectApply.form.backgroundNecessity.label')">{{
            detailDrawer.data.backgroundNecessity || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="isMobile ? 1 : 2" :label="t('projectApply.form.remark.label')">{{
            detailDrawer.data.remark || '-'
          }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="detailDrawer.data?.editable" class="readonly-detail-actions">
          <el-button
            v-hasPermi="['rpm:project:edit']"
            type="primary"
            plain
            size="small"
            icon="Edit"
            @click="handleUpdate(detailDrawer.data!)"
          >
            {{ t('projectApply.actions.edit') }}
          </el-button>
        </div>
      </div>
    </el-drawer>

    <ApplyFormParsePreviewDialog
      v-model="parseDialog.visible"
      :result="parseDialog.result"
      :available-fields="parseDialog.availableFields"
      @apply="onParsePreviewApply"
    />

    <ApplyFormParseProgressDialog
      v-model="parseProgressDialog.visible"
      :task="parseProgressDialog.task"
      @cancel="onParseProgressCancel"
      @closed="parseTask.stop()"
    />
  </div>
</template>

<script setup name="RpmProject" lang="ts">
import { listProject, getProject, delProject, addProject, updateProject, submitPreApply, submitFormalApply } from '@/api/rpm/project';
import { parseApplyFormFromAttachment, type ApplyFormParseVO } from '@/api/rpm/project/applyForm';
import { listByIds as listOssByIds } from '@/api/system/oss';
import type { OssVO } from '@/api/system/oss/types';
import { getApplyBudget, saveApplyBudget } from '@/api/rpm/project/applyBudget';
import {
  APPLY_BUDGET_EXPENSE_PARENT_CODES,
  BUDGET_YUAN_PER_WAN,
  DEFAULT_APPLY_BUDGET_TEMPLATE,
  RPM_PROJECT_CATEGORY_OTHER,
  getApplyBudgetBlockFilterOptionCodes,
  isApplyBudgetCustomSubjectRow,
  isApplyBudgetOtherFamilyCode,
  recomputeApplyBudgetParentAmountsWan,
  shouldDisplayOtherFamilyRow,
  type ApplyBudgetLine
} from '@/api/rpm/project/applyBudget/types';
import { useApplyBudgetMajorBlocks } from '@/composables/rpm/useApplyBudgetMajorBlocks';
import { useUserStore } from '@/store/modules/user';
import FileUpload from '@/components/FileUpload/index.vue';
import FeatureHint from '@/components/Page/FeatureHint.vue';
import ApplyFormParsePreviewDialog from '@/components/rpm/ApplyFormParsePreviewDialog.vue';
import ApplyFormParseProgressDialog from '@/components/rpm/ApplyFormParseProgressDialog.vue';
import { useApplyFormParseTask } from '@/composables/rpm/useApplyFormParseTask';
import { APPLY_FORM_ASYNC_ENABLED, listActiveParseTasks, type ApplyFormParseTaskVO } from '@/api/rpm/project/applyFormParseTask';
import { listAvailableParseFields } from '@/utils/rpm/rpmApplyFormParse';
import { listPublishedApplyPlans } from '@/api/rpm/apply/plan';
import type { ApplyPlanOption } from '@/api/rpm/apply/plan/types';
import { ProjectForm, ProjectMemberRow, ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { DeptTreeVO, DeptVO } from '@/api/system/dept/types';
import { UserVO } from '@/api/system/user/types';
import { deptTreeSelect, listUserByDeptId } from '@/api/system/user';
import { optionSelect as deptOptionSelect } from '@/api/system/dept';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t, locale } = useI18n();
const { isMobile, showSearch } = useMobileListView();
const dialogWidth = computed(() => (isMobile.value ? '92%' : '1180px'));
const dialogTop = computed(() => (isMobile.value ? '2vh' : '4vh'));
const formLabelWidth = computed(() => (isMobile.value ? '96px' : '168px'));

const goProjectPortfolio = () => router.push('/rpm/execution/projectManage');
const goFundingBudget = () => router.push({ path: '/rpm/funding/budget' });
const goFundingBudgetExecution = () => router.push({ path: '/rpm/funding/budgetExecution' });
const goFundingDashboard = () => router.push({ path: '/rpm/funding/budgetManage' });
const goApplyPlan = () => router.push({ path: '/rpm/apply/applyPlan' });
const goApplyRule = () => router.push({ path: '/rpm/apply/applyRule' });
const { rpm_apply_status, rpm_project_category, rpm_project_status, rpm_subject_attribute } = toRefs<any>(
  proxy?.useDict('rpm_apply_status', 'rpm_project_category', 'rpm_project_status', 'rpm_subject_attribute')
);

const GENDER_MALE_VALUE = '\u7537';
const GENDER_FEMALE_VALUE = '\u5973';

/** 课题属性「其他」字典值 */
const SUBJECT_ATTRIBUTE_OTHER = 'OTHER';

/** 「其他」自定义内容的备注行前缀（提交时拼入 remark，编辑时解析回显） */
const OTHER_REMARK_PREFIX_CATEGORY = '[其他-项目类别]';
const OTHER_REMARK_PREFIX_SUBJECT = '[其他-课题属性]';

const categoryOtherText = ref('');
const subjectAttrOtherText = ref('');

/** 提交前：把「其他」自定义内容以固定前缀行拼入备注（幂等，重复提交不重复追加） */
const mergeOtherFieldsIntoRemark = () => {
  const lines: string[] = [];
  if (form.value.projectCategory === RPM_PROJECT_CATEGORY_OTHER && categoryOtherText.value.trim()) {
    lines.push(`${OTHER_REMARK_PREFIX_CATEGORY} ${categoryOtherText.value.trim()}`);
  }
  if (form.value.subjectAttribute === SUBJECT_ATTRIBUTE_OTHER && subjectAttrOtherText.value.trim()) {
    lines.push(`${OTHER_REMARK_PREFIX_SUBJECT} ${subjectAttrOtherText.value.trim()}`);
  }
  // 剥离 remark 中已有的前缀行，再统一前置拼接
  const existing = String(form.value.remark || '')
    .split('\n')
    .filter((line) => !line.startsWith(OTHER_REMARK_PREFIX_CATEGORY) && !line.startsWith(OTHER_REMARK_PREFIX_SUBJECT))
    .join('\n')
    .trim();
  form.value.remark = [...lines, existing].filter(Boolean).join('\n');
};

/** 编辑回显：从 remark 解析「其他」前缀行，回填输入框并从备注中移除 */
const extractOtherFieldsFromRemark = () => {
  const remark = String(form.value.remark || '');
  if (!remark) return;
  const restLines: string[] = [];
  for (const line of remark.split('\n')) {
    if (line.startsWith(OTHER_REMARK_PREFIX_CATEGORY)) {
      categoryOtherText.value = line.slice(OTHER_REMARK_PREFIX_CATEGORY.length).trim();
    } else if (line.startsWith(OTHER_REMARK_PREFIX_SUBJECT)) {
      subjectAttrOtherText.value = line.slice(OTHER_REMARK_PREFIX_SUBJECT.length).trim();
    } else {
      restLines.push(line);
    }
  }
  if (categoryOtherText.value || subjectAttrOtherText.value) {
    form.value.remark = restLines.join('\n').trim();
  }
};

/** 固定选项；「其他」通过 allow-create 直接输入自定义学历 */
const memberEducationOptions = computed(() => [
  t('projectApply.form.members.educationOptions.associate'),
  t('projectApply.form.members.educationOptions.bachelor'),
  t('projectApply.form.members.educationOptions.master'),
  t('projectApply.form.members.educationOptions.doctor')
]);

const projectCategorySelectOptions = computed(() => {
  const base = (rpm_project_category.value || []) as { label: string; value: string }[];
  if (base.some((x) => String(x.value) === RPM_PROJECT_CATEGORY_OTHER)) {
    return base;
  }
  return [...base, { label: t('projectApply.form.projectCategory.otherOption'), value: RPM_PROJECT_CATEGORY_OTHER }];
});

const dataList = ref<ProjectVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const deptOptions = ref<DeptTreeVO[]>([]);
/** 当前登录用户主+兼职组织（申报承担组织可选范围） */
const membershipDeptOptions = ref<DeptVO[]>([]);
const leaderOptions = ref<UserVO[]>([]);
const planOptions = ref<ApplyPlanOption[]>([]);
const applyBudgetLines = ref<ApplyBudgetLine[]>([]);
const applyBudgetEditable = ref(true);
const parseLoading = ref(false);
const parseAttachmentOssId = ref<string | number | undefined>();
const parseAttachmentOptions = ref<Array<{ ossId: string | number; label: string; fileName: string; fileType: string }>>([]);
const parseDialog = reactive({
  visible: false,
  result: null as ApplyFormParseVO | null,
  availableFields: [] as string[]
});
const userStore = useUserStore();

const queryFormRef = ref<ElFormInstance>();
const formRef = ref<ElFormInstance>();

const amountFormatter = new Intl.NumberFormat('zh-CN', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2
});

const formatAmount = (value?: number | string) => {
  if (value === null || value === undefined || value === '') {
    return '-';
  }
  const num = Number(value);
  return Number.isNaN(num) ? '-' : amountFormatter.format(num);
};

const getApplyStatusTagType = (status?: string) => {
  if (status === '0') return 'info';
  if (status === '1') return 'warning';
  if (status === '2') return 'danger';
  return 'primary';
};

const getProjectStatusTagType = (status?: string) => {
  if (status === 'APPROVED' || status === 'IN_PROGRESS') return 'success';
  if (status === 'APPROVING') return 'warning';
  if (status === 'REJECTED') return 'danger';
  return 'info';
};

const validateBudgetAmount = (_rule: any, value: number, callback: (error?: Error) => void) => {
  if (value === null || value === undefined) {
    callback(new Error(t('projectApply.validation.budgetTotalRequired')));
    return;
  }
  if (value <= 0) {
    callback(new Error(t('projectApply.validation.budgetTotalPositive')));
    return;
  }
  callback();
};

const validatePlanEndDate = (_rule: any, value: string, callback: (error?: Error) => void) => {
  if (!value || !form.value.planStartDate) {
    callback();
    return;
  }
  const start = new Date(form.value.planStartDate).getTime();
  const end = new Date(value).getTime();
  if (end < start) {
    callback(new Error(t('projectApply.validation.planEndAfterStart')));
    return;
  }
  callback();
};

const buildFullRules = () => {
  return {
    projectName: [{ required: true, message: t('projectApply.validation.projectNameRequired'), trigger: 'blur' }],
    projectCategory: [{ required: true, message: t('projectApply.validation.projectCategoryRequired'), trigger: 'change' }],
    subjectAttribute: [{ required: true, message: t('projectApply.validation.subjectAttributeRequired'), trigger: 'change' }],
    reportingUnit: [{ required: true, message: t('projectApply.validation.reportingUnitRequired'), trigger: 'blur' }],
    undertakingDeptId: [{ required: true, message: t('projectApply.validation.undertakingDeptRequired'), trigger: 'change' }],
    leaderUserId: [{ required: true, message: t('projectApply.validation.leaderRequired'), trigger: 'change' }],
    planStartDate: [{ required: true, message: t('projectApply.validation.planStartDateRequired'), trigger: 'change' }],
    planEndDate: [
      { required: true, message: t('projectApply.validation.planEndDateRequired'), trigger: 'change' },
      { validator: validatePlanEndDate, trigger: 'change' }
    ],
    backgroundNecessity: [{ required: true, message: t('projectApply.validation.backgroundNecessityRequired'), trigger: 'blur' }],
    researchFoundation: [{ required: true, message: t('projectApply.validation.researchFoundationRequired'), trigger: 'blur' }],
    progressPlan: [{ required: true, message: t('projectApply.validation.progressPlanRequired'), trigger: 'blur' }],
    expectedTarget: [{ required: true, message: t('projectApply.validation.expectedTargetRequired'), trigger: 'blur' }],
    researchSummary: [{ required: true, message: t('projectApply.validation.researchSummaryRequired'), trigger: 'blur' }],
    innovationPoints: [{ required: true, message: t('projectApply.validation.innovationPointsRequired'), trigger: 'blur' }],
    technicalRoute: [{ required: true, message: t('projectApply.validation.technicalRouteRequired'), trigger: 'blur' }],
    expectedBenefits: [{ required: true, message: t('projectApply.validation.expectedBenefitsRequired'), trigger: 'blur' }],
    totalBudgetAmount: [{ validator: validateBudgetAmount, trigger: 'blur' }],
    appliedBudgetAmount: [{ validator: validateBudgetAmount, trigger: 'blur' }]
  };
};

/** 草稿阶段不做必填校验；若已填起止日期则仍校验结束不早于开始 */
const buildDraftRules = () => ({
  planEndDate: [{ validator: validatePlanEndDate, trigger: 'change' }]
});

const isDraftApplyForm = computed(() => {
  const s = form.value.applyStatus;
  return s == null || s === '' || s === '0';
});

const rpmOssUploadUrl = computed(() =>
  form.value.projectId ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''
);
const rpmOssData = computed(() =>
  form.value.projectId ? { projectId: form.value.projectId, category: 'APPLY_FORM' } : {}
);

const formRules = computed(() => (isDraftApplyForm.value ? buildDraftRules() : buildFullRules()));

const detectAttachmentFileType = (name?: string) => {
  if (/\.pdf$/i.test(name ?? '')) return 'pdf';
  if (/\.docx$/i.test(name ?? '')) return 'docx';
  if (/\.doc$/i.test(name ?? '')) return 'doc';
  return 'file';
};

const formatParseAttachmentOption = (f: OssVO) => {
  const fileName = f.originalName || String(f.ossId);
  const fileType = detectAttachmentFileType(fileName);
  return {
    ossId: f.ossId!,
    fileName,
    fileType,
    label: `${fileName} [${fileType.toUpperCase()}]`
  };
};

const firstAttachmentOssId = (): string | number | undefined => {
  if (parseAttachmentOssId.value) {
    return parseAttachmentOssId.value;
  }
  const raw = form.value.applyAttachmentOssIds;
  if (!raw) return undefined;
  const ids = String(raw)
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);
  return ids[0];
};

const pickDefaultParseOssId = (files: OssVO[]): string | number | undefined => {
  if (!files.length) return undefined;
  const docx = files.find((f) => /\.docx$/i.test(f.originalName ?? ''));
  if (docx?.ossId) return docx.ossId;
  const doc = files.find((f) => /\.doc$/i.test(f.originalName ?? ''));
  if (doc?.ossId) return doc.ossId;
  const pdf = files.find((f) => /\.pdf$/i.test(f.originalName ?? ''));
  if (pdf?.ossId) return pdf.ossId;
  return files[files.length - 1]?.ossId;
};

const refreshParseAttachmentOptions = async () => {
  const raw = form.value.applyAttachmentOssIds;
  if (!raw) {
    parseAttachmentOptions.value = [];
    parseAttachmentOssId.value = undefined;
    return;
  }
  try {
    const res = await listOssByIds(raw);
    const files = (res.data ?? []) as OssVO[];
    parseAttachmentOptions.value = files.map((f) => formatParseAttachmentOption(f));
    const currentStillValid = files.some((f) => f.ossId === parseAttachmentOssId.value);
    if (!currentStillValid) {
      parseAttachmentOssId.value = pickDefaultParseOssId(files);
    }
  } catch {
    parseAttachmentOptions.value = [];
  }
};

const handleParseApplyAttachment = async () => {
  await refreshParseAttachmentOptions();
  const projectId = form.value.projectId;
  const ossId = firstAttachmentOssId();
  if (!projectId) {
    proxy?.$modal.msgWarning(t('projectApply.parse.saveFirst'));
    return;
  }
  if (!ossId) {
    proxy?.$modal.msgWarning(t('projectApply.parse.noAttachment'));
    return;
  }
  if (APPLY_FORM_ASYNC_ENABLED) {
    const resumed = await resumeActiveParseIfNeeded(projectId, ossId);
    if (!resumed) {
      await startAsyncParse(projectId, ossId);
    }
    return;
  }
  parseLoading.value = true;
  try {
    const res = await parseApplyFormFromAttachment(projectId, ossId);
    const data = res.data as ApplyFormParseVO;
    const available = listAvailableParseFields(data);
    if (!available.length) {
      proxy?.$modal.msgWarning(t('projectApply.parse.empty'));
      return;
    }
    parseDialog.result = data;
    parseDialog.availableFields = available;
    parseDialog.visible = true;
  } catch {
    /* 错误文案由 axios 拦截器根据业务码展示；520308 已与里程碑 520302 错开 */
  } finally {
    parseLoading.value = false;
  }
};

// ============ 异步解析（A 方案，灰度开关 APPLY_FORM_ASYNC_ENABLED） ============
const parseTask = useApplyFormParseTask();
const parseProgressDialog = reactive<{ visible: boolean; task: ApplyFormParseTaskVO | null }>({
  visible: false,
  task: null
});

const applyParseResult = (data: ApplyFormParseVO) => {
  const available = listAvailableParseFields(data);
  if (!available.length) {
    proxy?.$modal.msgWarning(t('projectApply.parse.empty'));
    return;
  }
  parseDialog.result = data;
  parseDialog.availableFields = available;
  parseDialog.visible = true;
};

const startAsyncParse = async (projectId: string | number, ossId: string | number) => {
  parseLoading.value = true;
  parseProgressDialog.task = null;
  parseProgressDialog.visible = true;
  await parseTask.start(projectId, ossId, {
    onProgress: (vo) => {
      parseProgressDialog.task = vo;
    },
    onSuccess: (resultVo) => {
      parseProgressDialog.visible = false;
      parseLoading.value = false;
      applyParseResult(resultVo);
    },
    onFail: (msg, code) => {
      parseProgressDialog.visible = false;
      parseLoading.value = false;
      if (code !== 'CANCELED') {
        proxy?.$modal.msgError(msg);
      } else {
        proxy?.$modal.msgInfo(msg);
      }
    }
  });
};

const onParseProgressCancel = async () => {
  await parseTask.cancel();
  parseProgressDialog.visible = false;
  parseLoading.value = false;
};

/**
 * 重新进入页面时按 project+oss 查活跃任务恢复进度（plan §6.4）。
 * 命中则打开进度对话框并接续轮询，避免重复提交（重复提交会被后端 409 拒绝）。
 */
const resumeActiveParseIfNeeded = async (
  projectId: string | number,
  ossId: string | number
): Promise<boolean> => {
  try {
    const res = await listActiveParseTasks(projectId, ossId);
    const list = (res.data as ApplyFormParseTaskVO[]) || [];
    if (!list.length) return false;
    const active = list[0];
    parseLoading.value = true;
    parseProgressDialog.task = active;
    parseProgressDialog.visible = true;
    parseTask.resume(active.taskId, {
      onProgress: (vo) => {
        parseProgressDialog.task = vo;
      },
      onSuccess: (resultVo) => {
        parseProgressDialog.visible = false;
        parseLoading.value = false;
        applyParseResult(resultVo);
      },
      onFail: (msg, code) => {
        parseProgressDialog.visible = false;
        parseLoading.value = false;
        if (code !== 'CANCELED') proxy?.$modal.msgError(msg);
        else proxy?.$modal.msgInfo(msg);
      }
    });
    return true;
  } catch {
    return false;
  }
};

const onParsePreviewApply = async (payload: { selectedFields: string[]; overwrite: boolean; result: ApplyFormParseVO }) => {
  const parsed = payload.result;
  const overwrite = payload.overwrite;
  const selected = new Set(payload.selectedFields);
  const setText = (key: keyof ProjectForm, value?: string) => {
    if (!selected.has(String(key)) || !value) return;
    if (!overwrite && form.value[key]) return;
    (form.value as any)[key] = value;
  };
  setText('projectName', parsed.projectName);
  setText('reportingUnit', parsed.reportingUnit);
  setText('applyFillDate', parsed.applyFillDate);
  setText('planStartDate', parsed.planStartDate);
  setText('planEndDate', parsed.planEndDate);
  setText('backgroundNecessity', parsed.backgroundNecessity);
  setText('researchFoundation', parsed.researchFoundation);
  setText('progressPlan', parsed.progressPlan);
  setText('expectedTarget', parsed.expectedTarget);
  setText('researchSummary', parsed.researchSummary);
  setText('innovationPoints', parsed.innovationPoints);
  setText('technicalRoute', parsed.technicalRoute);
  setText('expectedBenefits', parsed.expectedBenefits);
  if (selected.has('totalBudgetWan') && parsed.totalBudgetWan != null && (overwrite || !form.value.totalBudgetAmount)) {
    form.value.totalBudgetAmount = Math.round(Number(parsed.totalBudgetWan) * BUDGET_YUAN_PER_WAN * 100) / 100;
  }
  if (selected.has('appliedBudgetWan') && parsed.appliedBudgetWan != null && (overwrite || !form.value.appliedBudgetAmount)) {
    form.value.appliedBudgetAmount = Math.round(Number(parsed.appliedBudgetWan) * BUDGET_YUAN_PER_WAN * 100) / 100;
  }
  if (selected.has('leaderName') && parsed.leaderName) {
    await loadLeaders(form.value.undertakingDeptId);
    const hit = leaderOptions.value.find((u) => u.nickName === parsed.leaderName || u.userName === parsed.leaderName);
    if (hit && (overwrite || !form.value.leaderUserId)) {
      form.value.leaderUserId = hit.userId;
    } else if (!hit) {
      parsed.parseNotes = [...(parsed.parseNotes ?? []), t('project.parse.leaderNotMatched', { name: parsed.leaderName })];
    }
  }
  if (selected.has('memberList') && parsed.memberList?.length && (overwrite || !form.value.memberList?.length)) {
    form.value.memberList = parsed.memberList.map((m) => ({
      name: m.name ?? '',
      gender: m.gender ?? '',
      age: m.age,
      education: m.education ?? '',
      major: m.major ?? '',
      title: m.title ?? '',
      position: m.position ?? '',
      projectRole: m.projectRole ?? ''
    }));
  }
  if (selected.has('budgetLines') && parsed.budgetLines?.length) {
    const merged = mergeParsedBudgetLines(parsed.budgetLines);
    const hasExistingAmount = applyBudgetLines.value.some((r) => Number(r.amountWan) > 0);
    if (overwrite || !hasExistingAmount) {
      applyBudgetLines.value = merged;
    } else {
      for (const row of merged) {
        const existing = applyBudgetLines.value.find((x) => x.subjectCode === row.subjectCode);
        if (existing && Number(existing.amountWan) === 0 && Number(row.amountWan) > 0) {
          existing.amountWan = row.amountWan;
          if (row.remark) {
            existing.remark = row.remark;
          }
        }
      }
    }
    syncTotalFromLines();
    syncMajorEnabledFromLines();
  }
  syncTotalFromLines();
  proxy?.$modal.msgSuccess(t('projectApply.parse.success'));
};

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

/** 只读项目详情抽屉（移动端卡片点击进入；桌面端亦可复用） */
const detailDrawer = reactive<{
  visible: boolean;
  loading: boolean;
  data: ProjectVO | null;
}>({
  visible: false,
  loading: false,
  data: null
});

const openDetailDrawer = async (row: ProjectVO) => {
  if (!row?.projectId) return;
  detailDrawer.visible = true;
  detailDrawer.loading = true;
  detailDrawer.data = null;
  try {
    const res = await getProject(row.projectId);
    detailDrawer.data = res.data;
  } finally {
    detailDrawer.loading = false;
  }
};

const initFormData: ProjectForm = {
  planId: undefined,
  projectId: undefined,
  applyStatus: '0',
  projectName: undefined,
  projectCategory: undefined,
  subjectAttribute: undefined,
  reportingUnit: undefined,
  applyFillDate: undefined,
  leaderUserId: undefined,
  undertakingDeptId: undefined,
  planStartDate: undefined,
  planEndDate: undefined,
  backgroundNecessity: undefined,
  researchFoundation: undefined,
  progressPlan: undefined,
  researchSummary: undefined,
  expectedTarget: undefined,
  innovationPoints: undefined,
  technicalRoute: undefined,
  expectedBenefits: undefined,
  keywords: undefined,
  totalBudgetAmount: 0,
  appliedBudgetAmount: 0,
  remark: undefined,
  applicantUserId: undefined,
  applicantName: undefined,
  applyAttachmentOssIds: undefined,
  memberList: []
};

const data = reactive<PageData<ProjectForm, ProjectQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    projectName: undefined,
    projectNo: undefined,
    applyStatusEq: undefined,
    projectStatusEq: undefined,
    undertakingDeptId: undefined,
    projectCategory: undefined,
    subjectAttribute: undefined
  },
  rules: {}
});

const { queryParams, form } = toRefs(data);

watch(
  () => form.value.applyAttachmentOssIds,
  () => {
    void refreshParseAttachmentOptions();
  }
);

const isApplyBudgetExpenseParentRow = (code?: string) => (code ? APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code) : false);

const totalBudgetWanFromExpense = computed(() => {
  let s = 0;
  for (const r of applyBudgetLines.value) {
    const code = r.subjectCode ?? '';
    if (code.startsWith('I')) continue;
    if (APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code)) continue;
    s += Number(r.amountWan ?? 0);
  }
  return s;
});

const incomeGrantWan = computed(() => {
  let s = 0;
  for (const r of applyBudgetLines.value) {
    if (!r.subjectCode?.startsWith('I')) continue;
    s += Number(r.amountWan ?? 0);
  }
  return s;
});

/** 申报表「申请经费」= 项目总经费（支出）+ 专项拨款 */
const appliedBudgetWan = computed(() => totalBudgetWanFromExpense.value + incomeGrantWan.value);

const formatBudgetWan = (v: number) => {
  if (v == null || Number.isNaN(Number(v))) return '0.00';
  return new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 4 }).format(Number(v));
};

const syncTotalFromLines = () => {
  recomputeApplyBudgetParentAmountsWan(applyBudgetLines.value);
  // 支出费用合计（不含 I 行、不含大类汇总行）=> 项目总经费（元）
  const expenseYuan = Math.round(totalBudgetWanFromExpense.value * BUDGET_YUAN_PER_WAN * 100) / 100;
  form.value.totalBudgetAmount = expenseYuan;
  // 申报表「申请经费」（元）= 项目总经费 + 专项拨款（I 行合计）
  const grantYuan = Math.round(incomeGrantWan.value * BUDGET_YUAN_PER_WAN * 100) / 100;
  form.value.appliedBudgetAmount = Math.round((expenseYuan + grantYuan) * 100) / 100;
};

const {
  APPLY_BUDGET_MAJOR_BLOCKS,
  majorEnabled,
  blockChildFilterMulti,
  resetMajorAndFilters,
  syncMajorEnabledFromLines,
  majorBlockTitle,
  applyLineLabel,
  budgetRowsForBlock,
  onMajorEnabledChange,
  addCustomOtherRow,
  removeCustomOtherRow
} = useApplyBudgetMajorBlocks(applyBudgetLines, { onBlockCleared: syncTotalFromLines });

const mergeParsedBudgetLines = (parsed: NonNullable<ApplyFormParseVO['budgetLines']>): ApplyBudgetLine[] => {
  const byCode = new Map(parsed.map((r) => [String(r.subjectCode), r]));
  const fixed = DEFAULT_APPLY_BUDGET_TEMPLATE.map((t) => {
    const p = byCode.get(String(t.subjectCode));
    return {
      subjectCode: t.subjectCode,
      subjectName: t.subjectName,
      amountWan: p?.amountWan != null ? Number(p.amountWan) : 0,
      sortOrder: t.sortOrder,
      remark: p?.remark ?? ''
    };
  });
  const others: ApplyBudgetLine[] = [];
  for (const p of parsed) {
    const code = p.subjectCode != null ? String(p.subjectCode) : '';
    if (!isApplyBudgetOtherFamilyCode(code)) continue;
    const row: ApplyBudgetLine = {
      subjectCode: code,
      subjectName: p.subjectName ?? '',
      amountWan: p.amountWan != null ? Number(p.amountWan) : 0,
      sortOrder: p.sortOrder,
      remark: p.remark ?? ''
    };
    if (!shouldDisplayOtherFamilyRow(row)) continue;
    others.push(row);
  }
  others.sort((a, b) => Number(a.sortOrder ?? 0) - Number(b.sortOrder ?? 0));
  return [...fixed, ...others];
};

const cloneDefaultBudgetLines = (): ApplyBudgetLine[] =>
  DEFAULT_APPLY_BUDGET_TEMPLATE.map((r) => ({
    subjectCode: r.subjectCode,
    subjectName: r.subjectName,
    amountWan: r.amountWan ?? 0,
    sortOrder: r.sortOrder,
    remark: r.remark
  }));

const mergeApplyBudgetFromApi = (items: (ApplyBudgetLine & { amount?: number })[]): ApplyBudgetLine[] => {
  const byCode = new Map<string, ApplyBudgetLine & { amount?: number }>();
  for (const r of items) {
    if (r.subjectCode) byCode.set(String(r.subjectCode), r);
  }
  const fixed = DEFAULT_APPLY_BUDGET_TEMPLATE.map((t) => {
    const db = byCode.get(t.subjectCode!);
    return {
      itemId: db?.itemId,
      subjectCode: t.subjectCode,
      subjectName: t.subjectName,
      amountWan: db?.amount != null ? Math.round((Number(db.amount) / BUDGET_YUAN_PER_WAN) * 1e6) / 1e6 : (t.amountWan ?? 0),
      sortOrder: db?.sortOrder ?? t.sortOrder,
      remark: db?.remark
    };
  });
  const others: ApplyBudgetLine[] = [];
  for (const r of items) {
    const code = r.subjectCode != null ? String(r.subjectCode) : '';
    if (!isApplyBudgetOtherFamilyCode(code)) continue;
    const amountWan =
      r.amount != null
        ? Math.round((Number(r.amount) / BUDGET_YUAN_PER_WAN) * 1e6) / 1e6
        : Number(r.amountWan ?? 0);
    const row: ApplyBudgetLine = {
      itemId: r.itemId,
      subjectCode: code,
      subjectName: r.subjectName ?? '',
      amountWan,
      sortOrder: r.sortOrder,
      remark: r.remark
    };
    if (!shouldDisplayOtherFamilyRow(row)) continue;
    others.push(row);
  }
  others.sort((a, b) => Number(a.sortOrder ?? 0) - Number(b.sortOrder ?? 0));
  return [...fixed, ...others];
};

/** 保存前：OTHER 有金额无名称拦截；空名称且金额 0 丢弃 */
const prepareApplyBudgetLinesForSave = (source: ApplyBudgetLine[]): ApplyBudgetLine[] | null => {
  for (const r of source) {
    if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) continue;
    const name = (r.subjectName ?? '').trim();
    const amt = Number(r.amountWan ?? 0);
    if (amt > 0 && !name) {
      proxy?.$modal.msgError(t('projectApply.budget.customNameRequired'));
      return null;
    }
  }
  return source.filter((r) => {
    if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) return true;
    const name = (r.subjectName ?? '').trim();
    const amt = Number(r.amountWan ?? 0);
    return name !== '' || amt !== 0;
  });
};

const loadApplyBudgetForForm = async (projectId: string | number) => {
  try {
    const res: any = await getApplyBudget(projectId);
    const vo = res.data;
    if (vo?.items?.length) {
      applyBudgetLines.value = mergeApplyBudgetFromApi(vo.items);
    } else {
      applyBudgetLines.value = cloneDefaultBudgetLines();
    }
    applyBudgetEditable.value = vo?.editable !== false;
  } catch {
    applyBudgetLines.value = cloneDefaultBudgetLines();
    applyBudgetEditable.value = true;
  }
  syncTotalFromLines();
  syncMajorEnabledFromLines();
};

const filteredPlanOptions = computed(() => {
  const cat = form.value.projectCategory;
  if (!cat) {
    return planOptions.value;
  }
  if (cat === RPM_PROJECT_CATEGORY_OTHER) {
    return planOptions.value;
  }
  return planOptions.value.filter((p) => p.projectCategory === cat);
});

const formatPlanLabel = (plan: ApplyPlanOption) =>
  t('projectApply.form.plan.optionLabel', {
    planName: plan.planName || '',
    planYear: plan.planYear || '-',
    projectCategory: plan.projectCategory || t('projectApply.form.projectCategory.otherOption')
  });

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data || [];
};

/** 加载登录用户隶属组织（主+兼职）供申报承担组织下拉 */
const loadMembershipDepts = async () => {
  try {
    await userStore.getInfo();
  } catch {
    /* ignore */
  }
  const ids = userStore.deptIds?.length
    ? userStore.deptIds
    : userStore.deptId != null && userStore.deptId !== ''
      ? [userStore.deptId]
      : [];
  if (!ids.length) {
    membershipDeptOptions.value = [];
    return;
  }
  const res = await deptOptionSelect(ids);
  membershipDeptOptions.value = res.data || [];
};

const loadPlanOptions = async () => {
  const res = await listPublishedApplyPlans();
  planOptions.value = res.data || [];
};

const loadLeaders = async (deptId: string | number | undefined) => {
  leaderOptions.value = [];
  if (!deptId) return;
  const res = await listUserByDeptId(deptId);
  leaderOptions.value = res.data || [];
};

const findDeptLabel = (nodes: DeptTreeVO[], id: string | number | undefined): string | undefined => {
  if (id == null) return undefined;
  for (const n of nodes) {
    if (n.id === id) return n.label;
    if (n.children?.length) {
      const sub = findDeptLabel(n.children, id);
      if (sub) return sub;
    }
  }
  return undefined;
};

const onDeptChange = () => {
  form.value.leaderUserId = undefined;
  loadLeaders(form.value.undertakingDeptId);
  if (!form.value.reportingUnit && form.value.undertakingDeptId != null) {
    const membership = membershipDeptOptions.value.find((d) => String(d.deptId) === String(form.value.undertakingDeptId));
    const lab = membership?.deptName || findDeptLabel(deptOptions.value, form.value.undertakingDeptId);
    if (lab) form.value.reportingUnit = lab;
  }
};

const onCategoryChange = () => {
  const ok = filteredPlanOptions.value.some((p) => p.planId === form.value.planId);
  if (!ok) {
    form.value.planId = undefined;
  }
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listProject(queryParams.value);
    dataList.value = res.rows;
    total.value = res.total;
  } finally {
    loading.value = false;
  }
};

const cancel = () => {
  reset();
  dialog.visible = false;
};

const reset = () => {
  form.value = { ...initFormData };
  formRef.value?.resetFields();
  leaderOptions.value = [];
  applyBudgetLines.value = [];
  applyBudgetEditable.value = true;
  categoryOtherText.value = '';
  subjectAttrOtherText.value = '';
  resetMajorAndFilters();
};

const handleAddMember = () => {
  if (!form.value.memberList) {
    form.value.memberList = [];
  }
  form.value.memberList.push({
    name: '',
    gender: GENDER_MALE_VALUE,
    education: '',
    major: '',
    title: '',
    position: '',
    projectRole: ''
  } as ProjectMemberRow);
};

const handleRemoveMember = (index: number) => {
  form.value.memberList?.splice(index, 1);
};

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryFormRef.value?.resetFields();
  handleQuery();
};

const handleSelectionChange = (selection: ProjectVO[]) => {
  ids.value = selection.map((item) => item.projectId!);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

const applyCurrentUserToForm = async () => {
  try {
    await userStore.getInfo();
  } catch {
    /* 会话失效时仍允许打开表单，由校验拦截提交 */
  }
  form.value.applicantUserId = userStore.userId;
  form.value.applicantName = userStore.nickname || userStore.name;
  if (userStore.deptId != null && userStore.deptId !== '') {
    form.value.undertakingDeptId = userStore.deptId;
  }
  if (userStore.deptName) {
    form.value.reportingUnit = userStore.deptName;
  }
  await loadLeaders(form.value.undertakingDeptId);
  const uid = userStore.userId;
  if (uid != null && uid !== '' && leaderOptions.value.some((x) => String(x.userId) === String(uid))) {
    form.value.leaderUserId = uid;
  }
};

const handleExport = () => {
  proxy?.download('rpm/project/export', { ...queryParams.value }, `rpm_project_apply_${new Date().getTime()}.xlsx`);
};

/** 申报弹窗内：按当前项目导出「申报经费预算表」Excel（与接口口径一致，权限同列表导出） */
const handleExportApplyBudget = () => {
  const pid = form.value.projectId;
  if (pid == null || pid === '') {
    proxy?.$modal.msgWarning(t('projectApply.modal.exportBudgetWarning'));
    return;
  }
  proxy?.download('rpm/project/applyBudget/export/' + pid, {}, `rpm_apply_budget_${pid}_${new Date().getTime()}.xlsx`);
};

/** 新建草稿时默认填报日期为当天（YYYY-MM-DD，与 el-date-picker value-format 一致） */
const todayYmd = () => {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
};

const handleAdd = async () => {
  reset();
  applyBudgetLines.value = cloneDefaultBudgetLines();
  applyBudgetEditable.value = true;
  syncTotalFromLines();
  await applyCurrentUserToForm();
  form.value.applyFillDate = todayYmd();
  dialog.visible = true;
  dialog.title = t('projectApply.dialog.titleDraft');
};

const handleUpdate = async (row?: ProjectVO) => {
  reset();
  const pid = row?.projectId ?? ids.value[0];
  const res = await getProject(pid);
  Object.assign(form.value, res.data);
  extractOtherFieldsFromRemark();
  if (!form.value.memberList) {
    form.value.memberList = [];
  }
  await loadLeaders(form.value.undertakingDeptId);
  await loadApplyBudgetForForm(pid);
  await refreshParseAttachmentOptions();
  dialog.visible = true;
  dialog.title = form.value.applyStatus === '0' ? t('projectApply.dialog.titleDraft') : t('projectApply.dialog.titleFormal');
};

const persistForm = async () => {
  mergeOtherFieldsIntoRemark();
  syncTotalFromLines();
  const budgetPayload =
    applyBudgetEditable.value && applyBudgetLines.value.length
      ? prepareApplyBudgetLinesForSave(applyBudgetLines.value)
      : [];
  if (budgetPayload === null) return;
  buttonLoading.value = true;
  try {
    if (form.value.projectId) {
      await updateProject(form.value);
      if (applyBudgetEditable.value && budgetPayload.length) {
        await saveApplyBudget(form.value.projectId, budgetPayload);
        applyBudgetLines.value = budgetPayload;
      }
      proxy?.$modal.msgSuccess(t('projectApply.modal.success.modify'));
    } else {
      const res: any = await addProject(form.value);
      const newId = res.data as string | number;
      if (newId != null && applyBudgetEditable.value && budgetPayload.length) {
        await saveApplyBudget(newId, budgetPayload);
        applyBudgetLines.value = budgetPayload;
      }
      proxy?.$modal.msgSuccess(t('projectApply.modal.success.add'));
    }
    dialog.visible = false;
    await getList();
  } finally {
    buttonLoading.value = false;
  }
};

const submitForm = () => {
  if (isDraftApplyForm.value) {
    persistForm();
    return;
  }
  formRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      await persistForm();
    }
  });
};

const handleDelete = async (row?: ProjectVO) => {
  const _ids = row?.projectId ?? ids.value;
  await proxy?.$modal.confirm(t('projectApply.modal.confirm.deleteSelected'));
  await delProject(_ids);
  proxy?.$modal.msgSuccess(t('projectApply.modal.success.delete'));
  await getList();
};

const handleSubmitPre = async (row: ProjectVO) => {
  await proxy?.$modal.confirm(t('projectApply.modal.confirm.submitPre', { projectName: row.projectName }));
  await submitPreApply(row.projectId!);
  proxy?.$modal.msgSuccess(t('projectApply.modal.success.submitPre'));
  await getList();
};

const handleSubmitFormal = async (row: ProjectVO) => {
  await proxy?.$modal.confirm(t('projectApply.modal.confirm.submitFormal', { projectName: row.projectName }));
  await submitFormalApply(row.projectId!);
  proxy?.$modal.msgSuccess(t('projectApply.modal.success.submitFormal'));
  await getList();
};

onMounted(() => {
  loadDeptTree();
  loadMembershipDepts();
  loadPlanOptions();
  getList();
});
</script>

<style scoped>
.mobile-card-clickable {
  cursor: pointer;
  border-radius: 12px;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.mobile-card-clickable:active {
  transform: scale(0.99);
}

.mobile-card-clickable :deep(.mobile-data-card) {
  margin-bottom: 10px;
}

/* MobileDataCard #fields 插槽内字段样式（插槽内容位于父作用域，由父级 scoped 样式接管） */
.mobile-card-clickable .mobile-data-card__field {
  font-size: 12px;
  min-width: 0;
}

.mobile-card-clickable .mobile-data-card__field .label {
  display: block;
  color: var(--text-secondary, #64748b);
  margin-bottom: 2px;
}

.mobile-card-clickable .mobile-data-card__field .value {
  color: var(--text-primary, #1e293b);
  word-break: break-word;
}

.readonly-detail-body {
  padding: 0 4px;
}

.readonly-detail-actions {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}
</style>
