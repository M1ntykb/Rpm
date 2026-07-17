<template>
  <div class="page-container rpm-project-manage">
    <div class="hero mb-4">
      <div>
        <div class="hero-title">{{ t('projectManage.hero.title') }}</div>
        <div class="hero-subtitle">{{ t('projectManage.hero.subtitle') }}</div>
      </div>
      <div class="hero-actions">
        <el-button type="primary" plain icon="Refresh" @click="loadAll">{{ t('projectManage.hero.refresh') }}</el-button>
      </div>
    </div>

    <el-alert type="info" :closable="false" show-icon class="mb-4">
      <template #title>{{ t('projectManage.fundingGuide.title') }}</template>
      <div class="text-sm leading-relaxed text-[var(--el-text-color-regular)]">
        {{ t('projectManage.fundingGuide.body') }}
        <div class="mt-2 flex flex-wrap gap-x-4 gap-y-1">
          <el-link v-hasPermi="['rpm:budget:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/budget' })">
            {{ t('projectManage.fundingGuide.linkBudget') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budgetExec:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/budgetExecution' })">
            {{ t('projectManage.fundingGuide.linkBudgetExecution') }}
          </el-link>
          <el-link v-hasPermi="['rpm:invoice:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/invoice' })">
            {{ t('projectManage.fundingGuide.linkInvoice') }}
          </el-link>
          <el-link v-hasPermi="['rpm:contract:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/contract' })">
            {{ t('projectManage.fundingGuide.linkContract') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budgetManage:query']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/budgetManage' })">
            {{ t('projectManage.fundingGuide.linkDashboard') }}
          </el-link>
        </div>
      </div>
    </el-alert>

    <el-row :gutter="12" class="mb-4">
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="metric-card" shadow="never">
          <div class="metric-title">{{ t('projectManage.metrics.inProgress.title') }}</div>
          <div class="metric-value">{{ inProgressTotal }}</div>
          <div class="metric-desc">{{ t('projectManage.metrics.inProgress.desc') }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="metric-card" shadow="never">
          <div class="metric-title">{{ t('projectManage.metrics.archived.title') }}</div>
          <div class="metric-value">{{ archivedTotal }}</div>
          <div class="metric-desc">{{ t('projectManage.metrics.archived.desc') }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="24" :md="8">
        <el-card class="metric-card" shadow="never">
          <div class="metric-title">{{ t('projectManage.metrics.total.title') }}</div>
          <div class="metric-value">{{ inProgressTotal + archivedTotal }}</div>
          <div class="metric-desc">{{ t('projectManage.metrics.total.desc') }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="manage-card">
      <template #header>
        <div class="flex items-center justify-between">
          <span>{{ t('projectManage.tableHeader') }}</span>
          <el-radio-group v-if="!isMobile" v-model="viewMode" size="small">
            <el-radio-button label="table">{{ t('projectManage.viewMode.table') }}</el-radio-button>
            <el-radio-button label="card">{{ t('projectManage.viewMode.card') }}</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="mb-3">
        <el-button v-if="isMobile" text type="primary" @click="filterCollapsed = !filterCollapsed">
          {{ filterCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
        </el-button>
        <el-form v-show="!isMobile || !filterCollapsed" :inline="true" :model="filters" class="filter-panel">
          <el-form-item :label="t('projectManage.filters.projectNo.label')">
            <el-input v-model="filters.projectNo" :placeholder="t('projectManage.filters.projectNo.placeholder')" clearable />
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.projectName.label')">
            <el-input v-model="filters.projectName" :placeholder="t('projectManage.filters.projectName.placeholder')" clearable />
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.projectCategory.label')">
            <el-select
              v-model="filters.projectCategory"
              :placeholder="t('projectManage.filters.projectCategory.placeholder')"
              clearable
              style="width: 120px"
            >
              <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.subjectAttribute.label')">
            <el-select
              v-model="filters.subjectAttribute"
              :placeholder="t('projectManage.filters.subjectAttribute.placeholder')"
              clearable
              style="width: 140px"
            >
              <el-option v-for="d in rpm_subject_attribute" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.undertakingDept.label')">
            <el-tree-select
              v-model="filters.undertakingDeptId"
              :data="deptOptions"
              :props="{ value: 'id', label: 'label', children: 'children' } as any"
              value-key="id"
              :placeholder="t('projectManage.filters.undertakingDept.placeholder')"
              check-strictly
              clearable
              style="width: 180px"
              @change="onFilterDeptChange"
            />
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.leader.label')">
            <el-select
              v-model="filters.leaderUserId"
              :placeholder="t('projectManage.filters.leader.placeholder')"
              filterable
              clearable
              style="width: 160px"
            >
              <el-option v-for="u in leaderOptions" :key="u.userId" :label="u.nickName" :value="u.userId" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.projectStatus.label')">
            <el-select
              v-model="filters.projectStatusEq"
              :placeholder="t('projectManage.filters.projectStatus.placeholder')"
              clearable
              style="width: 140px"
            >
              <el-option v-for="d in rpm_project_status" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeTab === 'archived'" :label="t('projectManage.filters.approvePassTime.label')">
            <el-date-picker
              v-model="filters.approvePassRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              :range-separator="t('projectManage.filters.approvePassTime.rangeSeparator')"
              :start-placeholder="t('projectManage.filters.approvePassTime.startPlaceholder')"
              :end-placeholder="t('projectManage.filters.approvePassTime.endPlaceholder')"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="loadAll">{{ t('projectManage.actions.search') }}</el-button>
            <el-button icon="Refresh" @click="resetFilters">{{ t('projectManage.actions.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane :label="t('projectManage.tabs.inProgress')" name="inProgress">
          <el-table v-if="effectiveViewMode === 'table'" v-loading="loadingInProgress" :data="inProgressList" border stripe>
            <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="150" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.category')" prop="projectCategory" width="90">
              <template #default="scope">
                <dict-tag :options="rpm_project_category" :value="scope.row.projectCategory" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" min-width="120" />
            <el-table-column
              :label="t('projectManage.tableColumns.undertakingDept')"
              prop="undertakingDeptName"
              min-width="140"
              show-overflow-tooltip
            />
            <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
              <template #default="scope">
                <project-status-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.actions')" width="460" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openDetail(scope.row)">{{ t('projectManage.tableActions.detail') }}</el-button>
                <el-button link type="primary" @click="openMilestoneDetail(scope.row)">{{
                  t('projectManage.tableActions.milestoneDetail')
                }}</el-button>
                <project-change-quick-menu :project-id="scope.row.projectId" />
                <el-button v-hasPermi="['rpm:processRecord:query']" link type="primary" @click="goProcessRecord(scope.row)">{{
                  t('projectManage.tableActions.processRecord')
                }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loadingInProgress" class="portfolio-grid">
            <el-row :gutter="12">
              <el-col v-for="item in inProgressList" :key="String(item.projectId)" :xs="24" :sm="24" :md="12" :lg="8" class="mb-3">
                <project-portfolio-card
                  :project="item"
                  :overview="overviewMap[String(item.projectId)]"
                  :category-options="rpm_project_category"
                  :status-options="rpm_project_status"
                  :subject-attribute-options="rpm_subject_attribute"
                  show-change-actions
                  @detail="openDetail"
                  @milestone="openMilestoneDetail"
                  @process-record="goProcessRecord"
                />
              </el-col>
            </el-row>
            <el-empty v-if="!inProgressList.length" :description="t('projectManage.card.empty')" />
          </div>
          <pagination
            v-show="inProgressTotal > 0"
            v-model:page="inProgressPage.pageNum"
            v-model:limit="inProgressPage.pageSize"
            :total="inProgressTotal"
            @pagination="loadInProgress"
          />
        </el-tab-pane>

        <el-tab-pane :label="t('projectManage.tabs.archived')" name="archived">
          <el-table v-if="effectiveViewMode === 'table'" v-loading="loadingArchived" :data="archivedList" border stripe>
            <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="150" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.category')" prop="projectCategory" width="90">
              <template #default="scope">
                <dict-tag :options="rpm_project_category" :value="scope.row.projectCategory" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" min-width="120" />
            <el-table-column
              :label="t('projectManage.tableColumns.undertakingDept')"
              prop="undertakingDeptName"
              min-width="140"
              show-overflow-tooltip
            />
            <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
              <template #default="scope">
                <project-status-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.approvePassTime')" prop="approvePassTime" min-width="165" />
            <el-table-column :label="t('projectManage.tableColumns.entrySource')" prop="entrySource" width="110">
              <template #default="scope">
                <dict-tag :options="rpm_project_entry_source" :value="scope.row.entrySource || 'SYSTEM'" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.actions')" width="520" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openDetail(scope.row)">{{ t('projectManage.tableActions.detail') }}</el-button>
                <el-button link type="primary" @click="openMilestoneDetail(scope.row)">{{
                  t('projectManage.tableActions.milestoneDetail')
                }}</el-button>
                <el-button v-hasPermi="['rpm:processRecord:query']" link type="primary" @click="goProcessRecord(scope.row)">{{
                  t('projectManage.tableActions.processRecord')
                }}</el-button>
                <el-button v-hasPermi="['rpm:projectArchive:supplement']" link type="warning" @click="goHistoricalSupplement(scope.row)">{{
                  t('projectManage.tableActions.supplementArchive')
                }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loadingArchived" class="portfolio-grid">
            <el-row :gutter="12">
              <el-col v-for="item in archivedList" :key="String(item.projectId)" :xs="24" :sm="24" :md="12" :lg="8" class="mb-3">
                <project-portfolio-card
                  :project="item"
                  :overview="overviewMap[String(item.projectId)]"
                  :category-options="rpm_project_category"
                  :status-options="rpm_project_status"
                  :subject-attribute-options="rpm_subject_attribute"
                  @detail="openDetail"
                  @milestone="openMilestoneDetail"
                  @process-record="goProcessRecord"
                />
              </el-col>
            </el-row>
            <el-empty v-if="!archivedList.length" :description="t('projectManage.card.empty')" />
          </div>
          <pagination
            v-show="archivedTotal > 0"
            v-model:page="archivedPage.pageNum"
            v-model:limit="archivedPage.pageSize"
            :total="archivedTotal"
            @pagination="loadArchived"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-drawer v-model="detailVisible" :title="t('projectManage.drawer.title')" size="55%" destroy-on-close class="project-detail-drawer">
      <div v-if="detail?.projectId" class="drawer-action-bar">
        <el-button type="primary" plain size="small" @click="openMilestoneDetail(detail!)">{{
          t('projectManage.drawer.actions.milestoneDetail')
        }}</el-button>
        <el-button v-hasPermi="['rpm:processRecord:query']" type="primary" plain size="small" @click="goProcessRecord(detail!)">
          {{ t('projectManage.drawer.actions.processRecord') }}
        </el-button>
        <el-button v-hasPermi="['rpm:projectFile:list']" type="primary" plain size="small" @click="goProjectFile(detail!)">{{
          t('projectManage.drawer.actions.projectMaterial')
        }}</el-button>

        <el-dropdown v-if="showDrawerFundingMenu" trigger="click" @command="onDrawerFundingCommand">
          <el-button type="primary" plain size="small">
            {{ t('projectManage.drawer.actions.fundingMenu') }}
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="auth.hasPermi('rpm:budgetManage:query')" command="budgetManage">{{
                t('projectManage.drawer.actions.budgetManage')
              }}</el-dropdown-item>
              <el-dropdown-item v-if="auth.hasPermi('rpm:budget:list')" command="budget">{{
                t('projectManage.drawer.actions.budget')
              }}</el-dropdown-item>
              <el-dropdown-item v-if="auth.hasPermi('rpm:budgetItem:list')" command="budgetItem">{{
                t('projectManage.drawer.actions.budgetItem')
              }}</el-dropdown-item>
              <el-dropdown-item v-if="auth.hasPermi('rpm:budgetExec:list')" command="budgetExecution">{{
                t('projectManage.drawer.actions.budgetExecution')
              }}</el-dropdown-item>
              <el-dropdown-item v-if="auth.hasPermi('rpm:invoice:list')" command="invoice">{{
                t('projectManage.drawer.actions.invoice')
              }}</el-dropdown-item>
              <el-dropdown-item v-if="auth.hasPermi('rpm:contract:list')" command="contract">{{
                t('projectManage.drawer.actions.contract')
              }}</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <el-button
          v-hasPermi="['rpm:achievementCollection:query']"
          type="primary"
          plain
          size="small"
          @click="goDrawerAchievementCollection"
        >
          {{ t('projectManage.drawer.actions.achievementCollection') }}
        </el-button>

        <project-change-quick-menu
          v-if="activeTab === 'inProgress'"
          :project-id="detail.projectId"
          :link-style="false"
          plain
          button-type="primary"
          size="small"
        />

        <el-button type="primary" plain size="small" icon="Memo" @click="openStatusLog">{{
          t('projectManage.drawer.actions.statusLog')
        }}</el-button>
        <el-button type="primary" plain size="small" icon="Download" @click="exportDetail">{{
          t('projectManage.drawer.actions.exportDetail')
        }}</el-button>
        <el-button
          v-if="detail.projectStatus === 'TERMINATED'"
          v-hasPermi="['rpm:terminate:approve']"
          type="warning"
          plain
          size="small"
          @click="handleRestoreFromTerminate"
        >
          {{ t('rpmTerminate.restoreInProgress') }}
        </el-button>
      </div>

      <el-row :gutter="12" class="mb-3" v-if="overview">
        <el-col :span="8">
          <el-card shadow="never" class="drawer-metric-card">
            <div class="drawer-metric-title">{{ t('projectManage.drawer.metrics.milestones.title') }}</div>
            <div class="drawer-metric-value">{{ overview.milestoneCompletedCount ?? 0 }} / {{ overview.milestoneCount ?? 0 }}</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never" class="drawer-metric-card">
            <div class="drawer-metric-title">{{ t('projectManage.drawer.metrics.budgetExecution.title') }}</div>
            <div class="drawer-metric-value">{{ overview.budgetExecutionCount ?? 0 }} / {{ formatAmount(overview.budgetExecutionTotalAmount) }}</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never" class="drawer-metric-card">
            <div class="drawer-metric-title">{{ t('projectManage.drawer.metrics.achievements.title') }}</div>
            <div class="drawer-metric-value">{{ overview.achievementCount ?? 0 }}</div>
          </el-card>
        </el-col>
      </el-row>

      <div class="drawer-section" v-if="detail">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.baseInfo') }}</div>
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('projectManage.drawer.labels.projectNo')">{{ detail.projectNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.projectName')">{{ detail.projectName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.projectCategory')">
            <dict-tag :options="rpm_project_category" :value="detail.projectCategory" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.projectStatus')">
            <project-status-tag :options="rpm_project_status" :value="detail.projectStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.leader')">{{ detail.leaderNickName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.undertakingDept')">{{
            detail.undertakingDeptName || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.planStartDate')">{{ detail.planStartDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.planEndDate')">{{ detail.planEndDate || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.totalBudgetAmount')">{{
            formatAmount(detail.totalBudgetAmount)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.approvePassTime')">{{ detail.approvePassTime || '-' }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.researchSummary')">{{
            detail.researchSummary || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.backgroundNecessity')">{{
            detail.backgroundNecessity || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.researchFoundation')">{{
            detail.researchFoundation || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.progressPlan')">{{
            detail.progressPlan || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.expectedTarget')">{{
            detail.expectedTarget || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.technicalRoute')">{{
            detail.technicalRoute || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.innovationPoints')">{{
            detail.innovationPoints || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.expectedBenefits')">{{
            detail.expectedBenefits || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.keywords')">{{ detail.keywords || '-' }}</el-descriptions-item>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.remark')">{{ detail.remark || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.closureInfo') }}</div>
        <el-descriptions :column="2" border>
          <el-descriptions-item :span="2" :label="t('projectManage.drawer.labels.closureSummary')">{{
            formatDisplay(closureInfo?.closureSummary)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.acceptanceResult')">{{
            formatDisplay(closureInfo?.acceptanceResult)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.acceptanceDate')">{{
            formatDisplay(closureInfo?.acceptanceDate)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.archiveTime')">{{
            formatDisplay(closureInfo?.archiveTime)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.archiveUserName')">{{
            formatDisplay(closureInfo?.archiveUserName)
          }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.members') }}</div>
        <el-table :data="detail?.memberList || []" border stripe size="small">
          <el-table-column :label="t('projectManage.drawer.memberColumns.name')" prop="name" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.gender')" prop="gender" width="70" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.age')" prop="age" width="70" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.education')" prop="education" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.major')" prop="major" min-width="120" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.title')" prop="title" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.position')" prop="position" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.projectRole')" prop="projectRole" min-width="150" show-overflow-tooltip />
        </el-table>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.latestMilestones') }}</div>
        <el-table :data="milestoneRows" border stripe size="small">
          <el-table-column
            :label="t('projectManage.drawer.latestMilestones.columns.name')"
            prop="milestoneName"
            min-width="180"
            show-overflow-tooltip
          />
          <el-table-column :label="t('projectManage.drawer.latestMilestones.columns.status')" prop="milestoneStatus" width="100" />
          <el-table-column :label="t('projectManage.drawer.latestMilestones.columns.planDate')" prop="planDate" width="130" />
          <el-table-column :label="t('projectManage.drawer.latestMilestones.columns.actualDate')" prop="actualDate" width="130" />
        </el-table>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.latestBudgetExecutions') }}</div>
        <el-table :data="budgetExecRows" border stripe size="small">
          <el-table-column :label="t('projectManage.drawer.latestBudgetExecutions.columns.occurDate')" prop="occurDate" width="130" />
          <el-table-column :label="t('projectManage.drawer.latestBudgetExecutions.columns.amount')" prop="amount" width="120">
            <template #default="scope">
              {{ formatAmount(scope.row.amount) }}
            </template>
          </el-table-column>
          <el-table-column
            :label="t('projectManage.drawer.latestBudgetExecutions.columns.voucherNo')"
            prop="voucherNo"
            min-width="140"
            show-overflow-tooltip
          />
          <el-table-column
            :label="t('projectManage.drawer.latestBudgetExecutions.columns.summary')"
            prop="summary"
            min-width="180"
            show-overflow-tooltip
          />
        </el-table>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.latestAchievements') }}</div>
        <el-table :data="achievementRows" border stripe size="small">
          <el-table-column
            :label="t('projectManage.drawer.latestAchievements.columns.title')"
            prop="achvTitle"
            min-width="200"
            show-overflow-tooltip
          />
          <el-table-column :label="t('projectManage.drawer.latestAchievements.columns.type')" prop="achvType" width="120" />
          <el-table-column :label="t('projectManage.drawer.latestAchievements.columns.publishDate')" prop="publishDate" width="130" />
          <el-table-column
            :label="t('projectManage.drawer.latestAchievements.columns.publishOrg')"
            prop="publishOrg"
            min-width="160"
            show-overflow-tooltip
          />
        </el-table>
      </div>
    </el-drawer>

    <el-dialog
      v-model="statusLogVisible"
      :title="t('projectManage.statusLogDialog.title')"
      width="920px"
      destroy-on-close
      append-to-body
      @opened="loadStatusLogs"
    >
      <div class="mb-2 flex justify-end">
        <el-button
          v-hasPermi="['rpm:processRecord:edit']"
          type="primary"
          plain
          icon="Download"
          :disabled="!detail?.projectId"
          @click="exportStatusLog"
        >{{
          t('projectManage.statusLogDialog.actions.exportExcel')
        }}</el-button>
      </div>
      <el-table v-loading="statusLogLoading" :data="statusLogRows" border size="small" max-height="440">
        <el-table-column :label="t('projectManage.statusLogDialog.tableColumns.operateTime')" prop="operateTime" width="165" />
        <el-table-column :label="t('projectManage.statusLogDialog.tableColumns.changeType')" prop="changeType" width="130" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.statusLogDialog.tableColumns.fieldCode')" prop="fieldCode" width="120" show-overflow-tooltip />
        <el-table-column
          :label="t('projectManage.statusLogDialog.tableColumns.beforeValue')"
          prop="beforeValue"
          min-width="100"
          show-overflow-tooltip
        />
        <el-table-column
          :label="t('projectManage.statusLogDialog.tableColumns.afterValue')"
          prop="afterValue"
          min-width="100"
          show-overflow-tooltip
        />
        <el-table-column
          :label="t('projectManage.statusLogDialog.tableColumns.changeReason')"
          prop="changeReason"
          min-width="140"
          show-overflow-tooltip
        />
        <el-table-column
          :label="t('projectManage.statusLogDialog.tableColumns.operatorNickName')"
          prop="operatorNickName"
          width="110"
          show-overflow-tooltip
        />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectManage" lang="ts">
import { getProject, getProjectManageOverview, getProjectManageOverviewBatch, listProject, listProjectStatusLogs } from '@/api/rpm/project';
import { ProjectManageOverviewVO, ProjectQuery, ProjectStatusLogVO, ProjectVO } from '@/api/rpm/project/types';
import { download } from '@/utils/request';
import { listProjectMilestone, ProjectMilestoneVO } from '@/api/rpm/project/milestone';
import { BudgetExecutionVO, listBudgetExecution } from '@/api/rpm/project/budgetExecution';
import { AchievementVO, listAchievement } from '@/api/rpm/project/achievement';
import { getProjectClosure, ProjectClosureVO } from '@/api/rpm/project/closure';
import { useDictStore } from '@/store/modules/dict';
import ProjectStatusTag from '../components/ProjectStatusTag.vue';
import ProjectPortfolioCard from '../components/ProjectPortfolioCard.vue';
import ProjectChangeQuickMenu from '../components/ProjectChangeQuickMenu.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { useI18n } from 'vue-i18n';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { restoreFromTerminate } from '@/api/rpm/project/terminate';
import { ArrowDown } from '@element-plus/icons-vue';
import { ElMessageBox } from 'element-plus';
import { deptTreeSelect, listUserByDeptId } from '@/api/system/user';
import { DeptTreeVO } from '@/api/system/dept/types';
import { UserVO } from '@/api/system/user/types';
import auth from '@/plugins/auth';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
// 直接 SQL 改字典不会清 Redis；清掉 Pinia 缓存以便进入本页时重新拉取（若后端仍旧缓存，ProjectStatusTag 对「已归档」仍有前端兜底）
useDictStore().removeDict('rpm_project_status');
const { rpm_project_category, rpm_project_status, rpm_subject_attribute, rpm_project_entry_source } = toRefs<any>(
  proxy?.useDict('rpm_project_category', 'rpm_project_status', 'rpm_subject_attribute', 'rpm_project_entry_source')
);
const router = useRouter();

const showDrawerFundingMenu = computed(
  () =>
    auth.hasPermi('rpm:budgetManage:query') ||
    auth.hasPermi('rpm:budget:list') ||
    auth.hasPermi('rpm:budgetItem:list') ||
    auth.hasPermi('rpm:budgetExec:list') ||
    auth.hasPermi('rpm:invoice:list') ||
    auth.hasPermi('rpm:contract:list')
);

type DrawerFundingCommand = 'budgetManage' | 'budget' | 'budgetItem' | 'budgetExecution' | 'invoice' | 'contract';
const onDrawerFundingCommand = (cmd: DrawerFundingCommand) => {
  switch (cmd) {
    case 'budgetManage':
      goDrawerBudgetManage();
      break;
    case 'budget':
      goDrawerBudget();
      break;
    case 'budgetItem':
      goDrawerBudgetItem();
      break;
    case 'budgetExecution':
      goDrawerBudgetExecution();
      break;
    case 'invoice':
      goDrawerInvoice();
      break;
    case 'contract':
      goDrawerContract();
      break;
    default: {
      const _exhaustive: never = cmd;
      void _exhaustive;
      break;
    }
  }
};

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const activeTab = ref('inProgress');
const viewMode = ref<'table' | 'card'>('card');
const filterCollapsed = ref(true);

watch(
  isMobile,
  (mobile) => {
    if (mobile) {
      viewMode.value = 'card';
      filterCollapsed.value = true;
    }
  },
  { immediate: true }
);

const effectiveViewMode = computed(() => (isMobile.value ? 'card' : viewMode.value));
const loadingInProgress = ref(false);
const loadingArchived = ref(false);
const inProgressList = ref<ProjectVO[]>([]);
const archivedList = ref<ProjectVO[]>([]);
const overviewMap = ref<Record<string, ProjectManageOverviewVO>>({});
const loadedOverviewBatchKeys = ref<Set<string>>(new Set());
const deptOptions = ref<DeptTreeVO[]>([]);
const leaderOptions = ref<UserVO[]>([]);
const inProgressTotal = ref(0);
const archivedTotal = ref(0);
const inProgressPage = reactive({ pageNum: 1, pageSize: 10 });
const archivedPage = reactive({ pageNum: 1, pageSize: 10 });
const detailVisible = ref(false);
const detail = ref<ProjectVO>();
const overview = ref<ProjectManageOverviewVO>();
const milestoneRows = ref<ProjectMilestoneVO[]>([]);
const budgetExecRows = ref<BudgetExecutionVO[]>([]);
const achievementRows = ref<AchievementVO[]>([]);
const closureInfo = ref<ProjectClosureVO>();
const statusLogVisible = ref(false);
const statusLogLoading = ref(false);
const statusLogRows = ref<ProjectStatusLogVO[]>([]);
const filters = reactive({
  projectNo: '',
  projectName: '',
  projectCategory: '',
  subjectAttribute: '',
  undertakingDeptId: undefined as string | number | undefined,
  leaderUserId: undefined as string | number | undefined,
  projectStatusEq: '',
  approvePassRange: [] as string[]
});

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data || [];
};

const loadLeaders = async (deptId?: string | number) => {
  leaderOptions.value = [];
  if (!deptId) return;
  const res = await listUserByDeptId(deptId);
  leaderOptions.value = res.data || [];
};

const onFilterDeptChange = () => {
  filters.leaderUserId = undefined;
  loadLeaders(filters.undertakingDeptId);
};

const loadOverviewMap = async (rows: ProjectVO[]) => {
  if (!rows.length) return;
  const targets = rows.filter((item) => item.projectId && !overviewMap.value[String(item.projectId)]);
  if (!targets.length) return;
  const projectIds = targets.map((item) => item.projectId!).filter((id): id is string | number => !!id);
  if (!projectIds.length) return;
  const batchKey = projectIds
    .map((id) => String(id))
    .sort()
    .join(',');
  if (loadedOverviewBatchKeys.value.has(batchKey)) {
    return;
  }
  const res = await getProjectManageOverviewBatch(projectIds);
  const data = res.data || {};
  projectIds.forEach((id) => {
    const key = String(id);
    if (data[key]) {
      overviewMap.value[key] = data[key];
    }
  });
  loadedOverviewBatchKeys.value.add(batchKey);
};

const loadInProgress = async () => {
  loadingInProgress.value = true;
  try {
    const res = await listProject({
      pageNum: inProgressPage.pageNum,
      pageSize: inProgressPage.pageSize,
      projectNo: filters.projectNo || undefined,
      projectName: filters.projectName || undefined,
      projectCategory: filters.projectCategory || undefined,
      subjectAttribute: filters.subjectAttribute || undefined,
      undertakingDeptId: filters.undertakingDeptId,
      leaderUserId: filters.leaderUserId,
      projectStatusEq: filters.projectStatusEq || undefined,
      applyStatusEq: '2',
      projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
    } as ProjectQuery);
    inProgressList.value = res.rows || [];
    inProgressTotal.value = res.total || 0;
    await loadOverviewMap(inProgressList.value);
  } finally {
    loadingInProgress.value = false;
  }
};

const loadArchived = async () => {
  loadingArchived.value = true;
  try {
    const begin = filters.approvePassRange?.[0];
    const end = filters.approvePassRange?.[1];
    const res = await listProject({
      pageNum: archivedPage.pageNum,
      pageSize: archivedPage.pageSize,
      projectNo: filters.projectNo || undefined,
      projectName: filters.projectName || undefined,
      projectCategory: filters.projectCategory || undefined,
      subjectAttribute: filters.subjectAttribute || undefined,
      undertakingDeptId: filters.undertakingDeptId,
      leaderUserId: filters.leaderUserId,
      projectStatusEq: filters.projectStatusEq || undefined,
      applyStatusEq: '2',
      projectStatusIn: 'CLOSED,ARCHIVED,TERMINATED',
      approvePassTimeBegin: begin || undefined,
      approvePassTimeEnd: end || undefined
    } as ProjectQuery);
    archivedList.value = res.rows || [];
    archivedTotal.value = res.total || 0;
    await loadOverviewMap(archivedList.value);
  } finally {
    loadingArchived.value = false;
  }
};

const loadAll = async () => {
  inProgressPage.pageNum = 1;
  archivedPage.pageNum = 1;
  await Promise.all([loadInProgress(), loadArchived()]);
};

const formatDisplay = (value?: string | number | null) => {
  return value === undefined || value === null || value === '' ? '-' : String(value);
};

const formatAmount = (value?: number | string | null) => {
  if (value === null || value === undefined || value === '') return '-';
  const num = Number(value);
  if (Number.isNaN(num)) return String(value);
  return new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 }).format(num);
};

const openMilestoneDetail = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/milestoneDetail', query: { projectId: String(row.projectId) } });
};

const goProjectFile = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/projectFile', query: { projectId: String(row.projectId) } });
};

/** 项目过程记录：谁在何时对该项目做了什么（审计时间线） */
const goProcessRecord = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/processTrace', query: { projectId: String(row.projectId) } });
};

const goHistoricalSupplement = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/historicalArchive', query: { projectId: String(row.projectId), mode: 'supplement' } });
};

const goDrawerBudgetManage = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/funding/budgetManage', query: { projectId: String(id) } });
};

const goDrawerAchievementCollection = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/achv/achievementCollection', query: { projectId: String(id) } });
};

const goDrawerBudget = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/funding/budget', query: { projectId: String(id) } });
};

const goDrawerBudgetItem = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/funding/budgetItem', query: { projectId: String(id) } });
};

const goDrawerBudgetExecution = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/funding/budgetExecution', query: { projectId: String(id) } });
};

const goDrawerInvoice = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/funding/invoice', query: { projectId: String(id) } });
};

const goDrawerContract = () => {
  const id = detail.value?.projectId;
  if (!id) return;
  router.push({ path: '/rpm/funding/contract', query: { projectId: String(id) } });
};

const handleRestoreFromTerminate = async () => {
  const id = detail.value?.projectId;
  if (!id) return;
  try {
    const { value } = await ElMessageBox.prompt(t('rpmTerminate.restoreHint'), t('rpmTerminate.restoreDialogTitle'), {
      confirmButtonText: t('workflowProcessDefinition.msgBoxConfirm'),
      cancelButtonText: t('workflowProcessDefinition.dialogCancel'),
      inputPlaceholder: t('rpmTerminate.restoreRemarkOptional'),
      inputType: 'textarea'
    });
    await restoreFromTerminate(id, value || undefined);
    proxy?.$modal.msgSuccess(t('rpmTerminate.restoreSuccess'));
    const refreshed = await getProject(id);
    detail.value = refreshed.data;
    await loadAll();
  } catch {
    /* 用户取消 */
  }
};

const openDetail = async (row: ProjectVO) => {
  const [detailRes, overviewRes, milestoneRes, budgetRes, achievementRes, closureRes] = await Promise.all([
    getProject(row.projectId!),
    getProjectManageOverview(row.projectId!),
    listProjectMilestone({ projectId: row.projectId, pageNum: 1, pageSize: 5 }),
    listBudgetExecution({ projectId: row.projectId, pageNum: 1, pageSize: 5 }),
    listAchievement({ projectId: row.projectId, pageNum: 1, pageSize: 5 }),
    getProjectClosure(row.projectId!)
  ]);
  detail.value = detailRes.data;
  overview.value = overviewRes.data;
  milestoneRows.value = milestoneRes.rows || [];
  budgetExecRows.value = budgetRes.rows || [];
  achievementRows.value = achievementRes.rows || [];
  closureInfo.value = closureRes.data;
  detailVisible.value = true;
};

const resetFilters = () => {
  filters.projectNo = '';
  filters.projectName = '';
  filters.projectCategory = '';
  filters.subjectAttribute = '';
  filters.undertakingDeptId = undefined;
  filters.leaderUserId = undefined;
  filters.projectStatusEq = '';
  leaderOptions.value = [];
  filters.approvePassRange = [];
  loadAll();
};

const openStatusLog = () => {
  if (!detail.value?.projectId) return;
  statusLogVisible.value = true;
};

const loadStatusLogs = async () => {
  if (!detail.value?.projectId) return;
  statusLogLoading.value = true;
  try {
    const res = await listProjectStatusLogs(detail.value.projectId);
    statusLogRows.value = res.data || [];
  } finally {
    statusLogLoading.value = false;
  }
};

const exportStatusLog = () => {
  if (!detail.value?.projectId) return;
  download('/rpm/project/' + detail.value.projectId + '/statusLog/export', {}, `rpm_project_status_log_${detail.value.projectId}_${Date.now()}.xlsx`);
};

const exportDetail = () => {
  if (!detail.value) return;
  const payload = {
    detail: detail.value,
    overview: overview.value,
    closure: closureInfo.value,
    milestones: milestoneRows.value,
    budgetExecutions: budgetExecRows.value,
    achievements: achievementRows.value
  };
  const content = JSON.stringify(payload, null, 2);
  const blob = new Blob([content], { type: 'application/json;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `project-detail-${detail.value.projectNo || detail.value.projectId}.json`;
  link.click();
  URL.revokeObjectURL(url);
};

watch(activeTab, (name) => {
  if (name === 'inProgress') loadInProgress();
  else loadArchived();
});

onMounted(() => {
  loadDeptTree();
  loadAll();
});
</script>

<style scoped>
.rpm-project-manage {
  background: transparent;
}

.hero {
  padding: 20px 24px;
  border-radius: var(--card-radius, 12px);
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

@media (max-width: 991px) {
  .hero {
    padding: 16px;
    flex-direction: column;
    align-items: stretch;
  }

  .hero-actions {
    width: 100%;
  }

  .hero-actions :deep(.el-button) {
    width: 100%;
  }

  .filter-panel {
    padding: 12px 12px 0;
  }

  .metric-value {
    font-size: 24px;
  }
}

.hero-title {
  font-size: var(--font-size-xl, 20px);
  font-weight: 700;
  line-height: 1.2;
}

.hero-subtitle {
  margin-top: 8px;
  color: rgba(255, 255, 255, 0.85);
  font-size: var(--font-size-sm, 13px);
}

.hero-actions :deep(.el-button) {
  border-color: rgba(255, 255, 255, 0.45);
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
}

.metric-card {
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  transition:
    transform var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease);
}

.metric-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(67, 97, 238, 0.12);
}

.metric-title {
  color: var(--text-secondary, #64748b);
  font-size: 13px;
}

.metric-value {
  margin-top: 4px;
  color: var(--brand-primary, #4361ee);
  font-size: 28px;
  font-weight: 700;
}

.metric-desc {
  color: var(--text-muted, #94a3b8);
  font-size: 12px;
}

.manage-card {
  border-radius: var(--card-radius, 12px);
}

.portfolio-grid {
  min-height: 140px;
}

.filter-panel {
  padding: 14px 14px 0;
  border-radius: var(--card-radius, 12px);
  background: var(--bg-elevated, #f8fafc);
}

:deep(.el-radio-button__inner) {
  transition: all var(--transition-fast, 0.2s ease);
}

:deep(.el-tabs__item.is-active) {
  color: var(--brand-primary, #4361ee);
  font-weight: 600;
}

:deep(.el-tabs__active-bar) {
  background: var(--brand-primary, #4361ee);
}

:deep(.project-detail-drawer .el-drawer__body) {
  background: var(--bg-page, #f0f2f5);
}

.drawer-metric-card {
  border: 1px solid #ebeef5;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.drawer-metric-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(26, 35, 126, 0.08);
}

.drawer-metric-title {
  color: #606266;
  font-size: 12px;
}

.drawer-metric-value {
  margin-top: 4px;
  color: var(--brand-primary, #4361ee);
  font-size: 20px;
  font-weight: 700;
}

.drawer-action-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin: 0 0 14px;
  padding: 10px 12px;
  border-radius: var(--card-radius, 12px);
  background: var(--bg-elevated, #f8fafc);
  border: 1px solid rgba(67, 97, 238, 0.12);
}

.drawer-action-bar :deep(.el-button) {
  margin: 0 !important;
}

.drawer-action-bar :deep(.el-dropdown) {
  margin: 0;
  vertical-align: middle;
}

.drawer-section {
  margin-bottom: 14px;
  padding: 12px;
  border-radius: var(--card-radius, 12px);
  background: var(--bg-card, #fff);
}

.drawer-section-title {
  margin-bottom: 10px;
  color: var(--text-primary, #1e293b);
  font-size: 14px;
  font-weight: 600;
}

:deep(.el-table th.el-table__cell) {
  background: var(--bg-elevated, #f8fafc);
  color: var(--text-primary, #1e293b);
  font-weight: 600;
}

:deep(.el-button.is-plain) {
  border-color: rgba(67, 97, 238, 0.28);
  transition: all var(--transition-fast, 0.2s ease);
}

:deep(.el-button.is-plain:hover) {
  transform: translateY(-1px);
}

:deep(.el-table__body tr:hover > td.el-table__cell) {
  background: var(--bg-elevated, #f8fafc) !important;
}
</style>
