<template>
  <div v-loading="loading" class="project-detail-content">
    <template v-if="detail?.projectId">
      <div class="drawer-action-bar">
        <el-button v-if="showOpenWindow" type="primary" plain size="small" icon="TopRight" @click="openInNewWindow">
          {{ t('projectManage.drawer.actions.openInNewWindow') }}
        </el-button>
        <el-button type="primary" plain size="small" @click="openMilestoneDetail">{{ t('projectManage.drawer.actions.milestoneDetail') }}</el-button>
        <el-button v-hasPermi="['rpm:processRecord:query']" type="primary" plain size="small" @click="goProcessRecord">
          {{ t('projectManage.drawer.actions.processRecord') }}
        </el-button>
        <el-button v-hasPermi="['rpm:projectFile:list']" type="primary" plain size="small" @click="goProjectFile">{{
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

        <el-button v-hasPermi="['rpm:achievementCollection:query']" type="primary" plain size="small" @click="goAchievementCollection">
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

        <el-button v-if="canStartUpgrade" v-hasPermi="['rpm:upgrade:add']" type="primary" plain size="small" @click="goUpgrade">
          {{ t('projectManage.drawer.actions.startUpgrade') }}
        </el-button>

        <el-button type="primary" plain size="small" icon="Memo" @click="openStatusLog">{{ t('projectManage.drawer.actions.statusLog') }}</el-button>
        <el-button type="primary" plain size="small" icon="Download" @click="exportDetail">{{
          t('projectManage.drawer.actions.exportDetail')
        }}</el-button>
        <el-button v-hasPermi="['rpm:project:export']" type="success" plain size="small" icon="Collection" @click="exportComprehensiveReport">{{
          t('projectManage.drawer.actions.exportReport')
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
        <el-col :xs="24" :span="8">
          <el-card shadow="never" class="drawer-metric-card">
            <div class="drawer-metric-title">{{ t('projectManage.drawer.metrics.milestones.title') }}</div>
            <div class="drawer-metric-value">{{ overview.milestoneCompletedCount ?? 0 }} / {{ overview.milestoneCount ?? 0 }}</div>
          </el-card>
        </el-col>
        <el-col :xs="24" :span="8">
          <el-card shadow="never" class="drawer-metric-card">
            <div class="drawer-metric-title">{{ t('projectManage.drawer.metrics.budgetExecution.title') }}</div>
            <div class="drawer-metric-value">{{ overview.budgetExecutionCount ?? 0 }} / {{ formatAmount(overview.budgetExecutionTotalAmount) }}</div>
          </el-card>
        </el-col>
        <el-col :xs="24" :span="8">
          <el-card shadow="never" class="drawer-metric-card">
            <div class="drawer-metric-title">{{ t('projectManage.drawer.metrics.achievements.title') }}</div>
            <div class="drawer-metric-value">{{ overview.achievementCount ?? 0 }}</div>
          </el-card>
        </el-col>
      </el-row>

      <div v-if="lifecycleNodes.length" class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.lifecycle') }}</div>
        <div class="lifecycle-track">
          <div
            v-for="(node, idx) in lifecycleNodes"
            :key="node.stageKey"
            class="lifecycle-node"
            :class="{ reached: node.nodeStatus === 'REACHED', current: node.nodeStatus === 'CURRENT', pending: node.nodeStatus === 'PENDING' }"
          >
            <div class="lifecycle-dot-wrap">
              <span class="lifecycle-dot" />
              <span v-if="idx < lifecycleNodes.length - 1" class="lifecycle-line" />
            </div>
            <div class="lifecycle-body">
              <div class="lifecycle-name">{{ node.stageName }}</div>
              <div class="lifecycle-time">{{ node.occurTime || '-' }}</div>
              <div v-if="node.note" class="lifecycle-note">{{ node.note }}</div>
            </div>
          </div>
        </div>
      </div>

      <div v-if="parseAccuracy && (parseAccuracy.appliedFieldCount ?? 0) > 0" class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.parseAccuracy') }}</div>
        <div class="text-sm text-gray-600">
          {{
            t('projectManage.drawer.parseAccuracy.text', {
              rate: Math.round(Number(parseAccuracy.accuracyRate ?? 0) * 1000) / 10,
              unrevised: parseAccuracy.unrevisedFieldCount ?? 0,
              applied: parseAccuracy.appliedFieldCount ?? 0,
              review: parseAccuracy.reviewFieldCount ?? 0
            })
          }}
        </div>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.baseInfo') }}</div>
        <el-descriptions :column="descColumns" border>
          <el-descriptions-item :label="t('projectManage.drawer.labels.projectNo')">{{ detail.projectNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectManage.drawer.labels.projectName')">{{ detail.projectName || '-' }}</el-descriptions-item>
          <el-descriptions-item
            v-if="!detail.projectKind || detail.projectKind === 'STANDARD'"
            :label="t('projectManage.drawer.labels.projectCategory')"
          >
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
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.researchSummary')">{{
            detail.researchSummary || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.backgroundNecessity')">{{
            detail.backgroundNecessity || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.researchFoundation')">{{
            detail.researchFoundation || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.progressPlan')">{{
            detail.progressPlan || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.expectedTarget')">{{
            detail.expectedTarget || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.technicalRoute')">{{
            detail.technicalRoute || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.innovationPoints')">{{
            detail.innovationPoints || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.expectedBenefits')">{{
            detail.expectedBenefits || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.keywords')">{{
            detail.keywords || '-'
          }}</el-descriptions-item>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.remark')">{{ detail.remark || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <div v-if="isSpecialKind" class="drawer-section">
        <div class="drawer-section-title">{{ t('rpmSpecial.specialTab') }}</div>
        <el-descriptions :column="descColumns" border>
          <el-descriptions-item :label="t('rpmSpecial.track')">{{ trackLabel }}</el-descriptions-item>
          <template v-if="detail.projectKind === 'OPEN_TOPIC'">
            <el-descriptions-item :label="t('rpmSpecial.openYear')">{{ formatDisplay(detail.openExt?.openYear) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.guideName')">{{ formatDisplay(detail.openExt?.guideName) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.hostUnit')">{{ formatDisplay(detail.openExt?.hostUnit) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.applicantOrg')">{{ formatDisplay(detail.openExt?.applicantOrg) }}</el-descriptions-item>
            <el-descriptions-item :span="descSpan" :label="t('rpmSpecial.eligibilityNote')">{{
              formatDisplay(detail.openExt?.eligibilityNote)
            }}</el-descriptions-item>
            <el-descriptions-item :span="descSpan" :label="t('rpmSpecial.guideOssIds')">{{
              formatDisplay(detail.openExt?.guideOssIds)
            }}</el-descriptions-item>
          </template>
          <template v-else-if="detail.projectKind === 'COOP_RD'">
            <el-descriptions-item :label="t('rpmSpecial.partnerOrgName')">{{ formatDisplay(detail.coopExt?.partnerOrgName) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.partnerContact')">{{ formatDisplay(detail.coopExt?.partnerContact) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.cooperationMode')">{{ formatDisplay(detail.coopExt?.cooperationMode) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.selfFunding')">{{ formatAmount(detail.coopExt?.selfFunding) }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmSpecial.partnerFunding')">{{ formatAmount(detail.coopExt?.partnerFunding) }}</el-descriptions-item>
            <el-descriptions-item :span="descSpan" :label="t('rpmSpecial.ipArrangement')">{{
              formatDisplay(detail.coopExt?.ipArrangement)
            }}</el-descriptions-item>
            <el-descriptions-item :span="descSpan" :label="t('rpmSpecial.agreementOssIds')">{{
              formatDisplay(detail.coopExt?.agreementOssIds)
            }}</el-descriptions-item>
          </template>
        </el-descriptions>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.closureInfo') }}</div>
        <el-descriptions :column="descColumns" border>
          <el-descriptions-item :span="descSpan" :label="t('projectManage.drawer.labels.closureSummary')">{{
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
        <el-table v-if="!isMobile" :data="detail?.memberList || []" border stripe size="small">
          <el-table-column :label="t('projectManage.drawer.memberColumns.name')" prop="name" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.dept')" min-width="140">
            <template #default="scope">{{ formatDisplay(scope.row.deptName) }}</template>
          </el-table-column>
          <el-table-column :label="t('projectManage.drawer.memberColumns.gender')" prop="gender" width="70" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.age')" prop="age" width="70" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.education')" prop="education" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.major')" prop="major" min-width="120" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.title')" prop="title" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.position')" prop="position" min-width="100" />
          <el-table-column :label="t('projectManage.drawer.memberColumns.projectRole')" prop="projectRole" min-width="150" show-overflow-tooltip />
        </el-table>
        <div v-else class="mobile-card-list">
          <MobileDataCard
            v-for="(row, idx) in detail?.memberList || []"
            :key="idx"
            :title="row.name"
            :fields="[
              { label: t('projectManage.drawer.memberColumns.dept'), value: row.deptName },
              { label: t('projectManage.drawer.memberColumns.gender'), value: row.gender },
              { label: t('projectManage.drawer.memberColumns.age'), value: row.age },
              { label: t('projectManage.drawer.memberColumns.education'), value: row.education },
              { label: t('projectManage.drawer.memberColumns.projectRole'), value: row.projectRole }
            ]"
          />
          <el-empty v-if="!(detail?.memberList || []).length" :description="t('common.empty')" />
        </div>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.latestMilestones') }}</div>
        <el-table v-if="!isMobile" :data="milestoneRows" border stripe size="small">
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
        <div v-else class="mobile-card-list">
          <MobileDataCard
            v-for="row in milestoneRows"
            :key="row.milestoneId"
            :title="row.milestoneName"
            :subtitle="row.milestoneStatus"
            :fields="[
              { label: t('projectManage.drawer.latestMilestones.columns.planDate'), value: row.planDate },
              { label: t('projectManage.drawer.latestMilestones.columns.actualDate'), value: row.actualDate }
            ]"
          />
          <el-empty v-if="!milestoneRows.length" :description="t('common.empty')" />
        </div>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.latestBudgetExecutions') }}</div>
        <el-table v-if="!isMobile" :data="budgetExecRows" border stripe size="small">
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
        <div v-else class="mobile-card-list">
          <MobileDataCard
            v-for="(row, idx) in budgetExecRows"
            :key="row.executionId || idx"
            :title="row.summary || row.voucherNo || '—'"
            :subtitle="row.occurDate"
            :fields="[
              { label: t('projectManage.drawer.latestBudgetExecutions.columns.amount'), value: formatAmount(row.amount) },
              { label: t('projectManage.drawer.latestBudgetExecutions.columns.voucherNo'), value: row.voucherNo }
            ]"
          />
          <el-empty v-if="!budgetExecRows.length" :description="t('common.empty')" />
        </div>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.latestAchievements') }}</div>
        <el-table v-if="!isMobile" :data="achievementRows" border stripe size="small">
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
        <div v-else class="mobile-card-list">
          <MobileDataCard
            v-for="(row, idx) in achievementRows"
            :key="row.achievementId || idx"
            :title="row.achvTitle"
            :subtitle="row.achvType"
            :fields="[
              { label: t('projectManage.drawer.latestAchievements.columns.publishDate'), value: row.publishDate },
              { label: t('projectManage.drawer.latestAchievements.columns.publishOrg'), value: row.publishOrg }
            ]"
          />
          <el-empty v-if="!achievementRows.length" :description="t('common.empty')" />
        </div>
      </div>

      <div v-if="!detail.projectKind || detail.projectKind === 'STANDARD'" class="drawer-section">
        <div class="drawer-section-title">{{ t('projectManage.drawer.sections.upgradeHistory') }}</div>
        <el-timeline v-if="upgradeRows.length">
          <el-timeline-item v-for="row in upgradeRows" :key="String(row.upgradeId)" :timestamp="row.finishTime || row.applyTime || row.createTime">
            {{ row.fromCategory }} → {{ row.toCategory }} · {{ row.upgradeStatus }}
            <div v-if="row.upgradeReason" class="text-gray-500 text-xs mt-1">{{ row.upgradeReason }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else :description="t('common.empty')" />
      </div>
    </template>

    <el-dialog
      v-model="statusLogVisible"
      :title="t('projectManage.statusLogDialog.title')"
      :width="isMobile ? '96%' : '920px'"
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
          >{{ t('projectManage.statusLogDialog.actions.exportExcel') }}</el-button
        >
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

<script setup lang="ts">
import { getProject, getProjectLifecycle, getProjectManageOverview, listProjectStatusLogs, type ProjectLifecycleNodeVO } from '@/api/rpm/project';
import { getApplyFormAccuracyStats, type ApplyFormAccuracyStatsVO } from '@/api/rpm/project/applyForm';
import { ProjectManageOverviewVO, ProjectStatusLogVO, ProjectVO } from '@/api/rpm/project/types';
import { listProjectUpgrade } from '@/api/rpm/project/upgrade';
import type { ProjectUpgradeVO } from '@/api/rpm/project/upgrade';
import { download } from '@/utils/request';
import { listProjectMilestone, ProjectMilestoneVO } from '@/api/rpm/project/milestone';
import { BudgetExecutionVO, listBudgetExecution } from '@/api/rpm/project/budgetExecution';
import { AchievementVO, listAchievement } from '@/api/rpm/project/achievement';
import { getProjectClosure, ProjectClosureVO } from '@/api/rpm/project/closure';
import { restoreFromTerminate } from '@/api/rpm/project/terminate';
import ProjectStatusTag from '../../components/ProjectStatusTag.vue';
import ProjectChangeQuickMenu from '../../components/ProjectChangeQuickMenu.vue';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { ArrowDown } from '@element-plus/icons-vue';
import { ElMessageBox } from 'element-plus';
import auth from '@/plugins/auth';
import { useI18n } from 'vue-i18n';

const props = withDefaults(
  defineProps<{
    projectId: string | number;
    /** 控制「变动快捷菜单」显示（在研项目列表语境下显示） */
    activeTab?: string;
    /** 是否显示「新窗口打开」按钮（独立详情页自身隐藏） */
    showOpenWindow?: boolean;
  }>(),
  {
    activeTab: 'inProgress',
    showOpenWindow: false
  }
);

const emit = defineEmits<{
  /** 终止恢复成功后通知宿主刷新列表 */
  (e: 'refresh'): void;
}>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const descColumns = computed(() => (isMobile.value ? 1 : 2));
const descSpan = computed(() => (isMobile.value ? 1 : 2));
const router = useRouter();
const { rpm_project_category, rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_project_category', 'rpm_project_status'));

const loading = ref(false);
const detail = ref<ProjectVO>();
const overview = ref<ProjectManageOverviewVO>();
const milestoneRows = ref<ProjectMilestoneVO[]>([]);
const budgetExecRows = ref<BudgetExecutionVO[]>([]);
const achievementRows = ref<AchievementVO[]>([]);
const upgradeRows = ref<ProjectUpgradeVO[]>([]);
const closureInfo = ref<ProjectClosureVO>();
const lifecycleNodes = ref<ProjectLifecycleNodeVO[]>([]);
const parseAccuracy = ref<ApplyFormAccuracyStatsVO | null>(null);
const statusLogVisible = ref(false);
const statusLogLoading = ref(false);
const statusLogRows = ref<ProjectStatusLogVO[]>([]);

const canStartUpgrade = computed(() => {
  const d = detail.value;
  if (!d) {
    return false;
  }
  const kind = d.projectKind || 'STANDARD';
  if (kind !== 'STANDARD') {
    return false;
  }
  if (d.applyStatus !== '2') {
    return false;
  }
  const st = d.projectStatus || '';
  if (!['IN_PROGRESS', 'PENDING_ACCEPTANCE', 'COMPLETED'].includes(st)) {
    return false;
  }
  return d.projectCategory === 'C' || d.projectCategory === 'B';
});

const isSpecialKind = computed(() => {
  const kind = detail.value?.projectKind || 'STANDARD';
  return kind === 'OPEN_TOPIC' || kind === 'COOP_RD';
});

const trackLabel = computed(() => {
  const kind = detail.value?.projectKind;
  if (kind === 'OPEN_TOPIC') {
    return t('rpmSpecial.openManageTitle');
  }
  if (kind === 'COOP_RD') {
    return t('rpmSpecial.coopManageTitle');
  }
  return t('rpmSpecial.standardTrack');
});

const showDrawerFundingMenu = computed(
  () =>
    auth.hasPermi('rpm:budgetManage:query') ||
    auth.hasPermi('rpm:budget:list') ||
    auth.hasPermi('rpm:budgetItem:list') ||
    auth.hasPermi('rpm:budgetExec:list') ||
    auth.hasPermi('rpm:invoice:list') ||
    auth.hasPermi('rpm:contract:list')
);

const loadDetail = async () => {
  if (!props.projectId) return;
  loading.value = true;
  try {
    const [detailRes, overviewRes, milestoneRes, budgetRes, achievementRes, closureRes, upgradeRes, lifecycleRes, accuracyRes] = await Promise.all([
      getProject(props.projectId),
      getProjectManageOverview(props.projectId),
      listProjectMilestone({ projectId: props.projectId, pageNum: 1, pageSize: 5 }),
      listBudgetExecution({ projectId: props.projectId, pageNum: 1, pageSize: 5 }),
      listAchievement({ projectId: props.projectId, pageNum: 1, pageSize: 5 }),
      getProjectClosure(props.projectId),
      listProjectUpgrade({ projectId: props.projectId, pageNum: 1, pageSize: 20 }).catch(() => ({ rows: [] as ProjectUpgradeVO[] })),
      getProjectLifecycle(props.projectId).catch(() => ({ data: [] as ProjectLifecycleNodeVO[] })),
      getApplyFormAccuracyStats(props.projectId).catch(() => ({ data: null as ApplyFormAccuracyStatsVO | null }))
    ]);
    detail.value = detailRes.data;
    overview.value = overviewRes.data;
    milestoneRows.value = milestoneRes.rows || [];
    budgetExecRows.value = budgetRes.rows || [];
    achievementRows.value = achievementRes.rows || [];
    closureInfo.value = closureRes.data;
    upgradeRows.value = upgradeRes.rows || [];
    lifecycleNodes.value = lifecycleRes.data || [];
    parseAccuracy.value = accuracyRes.data || null;
  } finally {
    loading.value = false;
  }
};

const formatAmount = (value: number | string | undefined | null) => {
  if (value === undefined || value === null || value === '') return '-';
  const num = Number(value);
  if (Number.isNaN(num)) return String(value);
  return new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 }).format(num);
};

const formatDisplay = (value: unknown) => {
  if (value === undefined || value === null || value === '') return '-';
  return String(value);
};

/** 新浏览器标签页打开独立详情页 */
const openInNewWindow = () => {
  const href = router.resolve({ path: '/rpm/execution/projectDetail', query: { projectId: String(props.projectId) } }).href;
  window.open(href, '_blank');
};

const openMilestoneDetail = () => {
  router.push({ path: '/rpm/milestoneDetail', query: { projectId: String(props.projectId) } });
};

const goProjectFile = () => {
  router.push({ path: '/rpm/execution/projectFile', query: { projectId: String(props.projectId) } });
};

const goProcessRecord = () => {
  router.push({ path: '/rpm/execution/processTrace', query: { projectId: String(props.projectId) } });
};

const goUpgrade = () => {
  if (!detail.value?.projectId) {
    return;
  }
  router.push({
    path: '/rpm/apply/upgrade',
    query: { projectId: String(detail.value.projectId), autoCreate: '1' }
  });
};

const goAchievementCollection = () => {
  router.push({ path: '/rpm/achv/achievementCollection', query: { projectId: String(props.projectId) } });
};

type DrawerFundingCommand = 'budgetManage' | 'budget' | 'budgetItem' | 'budgetExecution' | 'invoice' | 'contract';
const onDrawerFundingCommand = (cmd: DrawerFundingCommand) => {
  const query = { projectId: String(props.projectId) };
  switch (cmd) {
    case 'budgetManage':
      router.push({ path: '/rpm/funding/budgetManage', query });
      break;
    case 'budget':
      router.push({ path: '/rpm/funding/budget', query });
      break;
    case 'budgetItem':
      router.push({ path: '/rpm/funding/budgetItem', query });
      break;
    case 'budgetExecution':
      router.push({ path: '/rpm/funding/budgetExecution', query });
      break;
    case 'invoice':
      router.push({ path: '/rpm/funding/invoice', query });
      break;
    case 'contract':
      router.push({ path: '/rpm/funding/contract', query });
      break;
    default: {
      const _exhaustive: never = cmd;
      void _exhaustive;
      break;
    }
  }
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

const exportComprehensiveReport = () => {
  if (!detail.value?.projectId) return;
  download('/rpm/project/report/export/' + detail.value.projectId, {}, `rpm_project_report_${detail.value.projectId}_${Date.now()}.xlsx`);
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
    await loadDetail();
    emit('refresh');
  } catch {
    /* 用户取消 */
  }
};

watch(
  () => props.projectId,
  () => {
    loadDetail();
  },
  { immediate: true }
);
</script>

<style lang="scss" scoped>
.project-detail-content {
  min-height: 200px;
}

.drawer-metric-card {
  border: 1px solid var(--border-light, #ebeef5);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.drawer-metric-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md, 0 10px 24px rgba(26, 35, 126, 0.08));
}

.drawer-metric-title {
  color: var(--el-text-color-regular, #606266);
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

.lifecycle-track {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.lifecycle-node {
  display: flex;
  flex: 1;
  min-width: 110px;
}

.lifecycle-dot-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-top: 4px;
}

.lifecycle-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--el-border-color, #dcdfe6);
  flex-shrink: 0;
}

.lifecycle-node.reached .lifecycle-dot {
  background: var(--el-color-success, #67c23a);
}

.lifecycle-node.current .lifecycle-dot {
  background: var(--el-color-primary, #409eff);
  box-shadow: 0 0 0 4px var(--el-color-primary-light-8, rgba(64, 158, 255, 0.18));
}

.lifecycle-line {
  flex: 1;
  width: 2px;
  min-height: 24px;
  background: var(--el-border-color, #dcdfe6);
  display: none;
}

.lifecycle-body {
  padding: 0 10px 10px 8px;
}

.lifecycle-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}

.lifecycle-node.pending .lifecycle-name {
  color: var(--el-text-color-placeholder, #a8abb2);
}

.lifecycle-time {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
  margin-top: 2px;
}

.lifecycle-note {
  font-size: 12px;
  color: var(--el-color-warning, #e6a23c);
  margin-top: 2px;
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

@media (max-width: 991px) {
  .drawer-action-bar {
    gap: 6px;
  }

  .drawer-action-bar :deep(.el-button) {
    margin-left: 0;
    flex: 1 1 calc(50% - 6px);
  }

  .drawer-metric-card {
    margin-bottom: 8px;
  }

  .drawer-metric-card:hover {
    transform: none;
  }
}
</style>
