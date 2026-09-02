<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmMessage.title') }}</span>
          <el-select
            v-model="queryParams.readFlag"
            clearable
            :placeholder="t('rpmMessage.readFilter')"
            class="page-filter-select"
            @change="handleQuery"
          >
            <el-option :label="t('rpmMessage.unread')" value="0" />
            <el-option :label="t('rpmMessage.read')" value="1" />
          </el-select>
          <el-select v-model="queryParams.bizType" clearable :placeholder="t('rpmMessage.bizType')" class="page-filter-select" @change="handleQuery">
            <el-option :label="t('rpmMessage.bizAnnouncement')" value="ANNOUNCEMENT" />
            <el-option :label="t('rpmMessage.bizMilestone')" value="MILESTONE_REMIND" />
            <el-option :label="t('rpmMessage.bizPeriod')" value="PERIOD_REMIND" />
            <el-option :label="t('rpmMessage.bizBudgetWarn')" value="BUDGET_WARN" />
            <el-option :label="t('rpmMessage.bizApprovalUrge')" value="APPROVAL_URGE" />
          </el-select>
          <el-button type="primary" icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
          <el-button v-hasPermi="['rpm:message:read']" type="success" plain @click="handleReadAll">{{ t('rpmMessage.readAll') }}</el-button>
          <el-button v-hasPermi="['rpm:message:read']" type="danger" plain @click="handleClear">{{ t('rpmMessage.clearAll') }}</el-button>
          <el-button v-hasPermi="['rpm:message:list']" type="info" plain icon="Setting" @click="openPreferenceDialog">{{
            t('rpmMessage.preference')
          }}</el-button>
        </div>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList">
        <el-table-column :label="t('rpmMessage.msgTitle')" prop="title" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmMessage.bizType')" prop="bizType" width="140">
          <template #default="scope">
            {{ bizTypeLabel(scope.row.bizType) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmMessage.content')" prop="content" min-width="240" show-overflow-tooltip />
        <el-table-column :label="t('rpmMessage.readStatus')" prop="readFlag" width="90">
          <template #default="scope">
            <el-tag v-if="scope.row.readFlag === '1'" type="success" size="small">{{ t('rpmMessage.read') }}</el-tag>
            <el-tag v-else type="danger" size="small">{{ t('rpmMessage.unread') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmMessage.createTime')" prop="createTime" width="170" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="160" fixed="right">
          <template #default="scope">
            <el-button v-if="scope.row.readFlag !== '1'" v-hasPermi="['rpm:message:read']" link type="primary" @click="handleRead(scope.row)">{{
              t('rpmMessage.markRead')
            }}</el-button>
            <el-button v-if="scope.row.linkUrl" link type="primary" @click="handleOpen(scope.row)">{{ t('rpmMessage.open') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.messageId"
          :title="row.title"
          :subtitle="row.createTime"
          :fields="[
            { label: t('rpmMessage.bizType'), value: bizTypeLabel(row.bizType) },
            { label: t('rpmMessage.content'), value: row.content }
          ]"
        >
          <template #status>
            <el-tag v-if="row.readFlag === '1'" type="success" size="small">{{ t('rpmMessage.read') }}</el-tag>
            <el-tag v-else type="danger" size="small">{{ t('rpmMessage.unread') }}</el-tag>
          </template>
          <template #actions>
            <el-button v-if="row.readFlag !== '1'" v-hasPermi="['rpm:message:read']" link type="primary" size="small" @click="handleRead(row)">{{
              t('rpmMessage.markRead')
            }}</el-button>
            <el-button v-if="row.linkUrl" link type="primary" size="small" @click="handleOpen(row)">{{ t('rpmMessage.open') }}</el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="preferenceVisible" :title="t('rpmMessage.preferenceTitle')" width="480px" append-to-body destroy-on-close>
      <div class="preference-tip">{{ t('rpmMessage.preferenceTip') }}</div>
      <div v-for="item in preferenceList" :key="item.bizType" class="preference-row">
        <span>{{ bizTypeLabel(item.bizType) }}</span>
        <el-switch :model-value="item.enabled" :loading="item.saving" @change="(v: boolean) => savePreference(item, v)" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="RpmMessageInbox">
import {
  clearMyMessages,
  getMyNotifyPreferences,
  listMyMessages,
  markAllMessagesRead,
  markMessageRead,
  saveMyNotifyPreference,
  type NotifyPreferenceVO,
  type RpmUserMessageVO
} from '@/api/rpm/message';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { useNoticeStore } from '@/store/modules/notice';
import { useI18n } from 'vue-i18n';
import router from '@/router';

const { t } = useI18n();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const noticeStore = useNoticeStore();

const loading = ref(false);
const dataList = ref<RpmUserMessageVO[]>([]);
const total = ref(0);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  readFlag: undefined as string | undefined,
  bizType: undefined as string | undefined
});

const bizTypeLabel = (bizType?: string) => {
  if (bizType === 'ANNOUNCEMENT') return t('rpmMessage.bizAnnouncement');
  if (bizType === 'MILESTONE_REMIND') return t('rpmMessage.bizMilestone');
  if (bizType === 'PERIOD_REMIND') return t('rpmMessage.bizPeriod');
  if (bizType === 'BUDGET_WARN') return t('rpmMessage.bizBudgetWarn');
  if (bizType === 'APPROVAL_URGE') return t('rpmMessage.bizApprovalUrge');
  return bizType || '';
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listMyMessages(queryParams);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleRead = async (row: RpmUserMessageVO) => {
  await markMessageRead(row.messageId!);
  await noticeStore.refreshUnreadCount();
  getList();
};

const handleReadAll = async () => {
  await markAllMessagesRead();
  await noticeStore.refreshUnreadCount();
  proxy?.$modal.msgSuccess(t('common.success'));
  getList();
};

const handleClear = () => {
  proxy?.$modal
    .confirm(t('rpmMessage.clearConfirm'))
    .then(async () => {
      await clearMyMessages();
      await noticeStore.refreshUnreadCount();
      proxy?.$modal.msgSuccess(t('common.success'));
      getList();
    })
    .catch(() => {});
};

// 通知偏好（5.6）
const preferenceVisible = ref(false);
const preferenceList = ref<(NotifyPreferenceVO & { saving?: boolean })[]>([]);

const openPreferenceDialog = async () => {
  preferenceVisible.value = true;
  const res = await getMyNotifyPreferences();
  preferenceList.value = res.data || [];
};

const savePreference = async (item: NotifyPreferenceVO & { saving?: boolean }, enabled: boolean) => {
  if (!item.bizType) return;
  item.saving = true;
  try {
    await saveMyNotifyPreference(item.bizType, enabled);
    item.enabled = enabled;
    proxy?.$modal.msgSuccess(t('common.success'));
  } finally {
    item.saving = false;
  }
};

const handleOpen = async (row: RpmUserMessageVO) => {
  if (row.readFlag !== '1') {
    await markMessageRead(row.messageId!);
    await noticeStore.refreshUnreadCount();
  }
  if (row.linkUrl) {
    router.push(row.linkUrl);
  }
};

onMounted(() => {
  getList();
});
</script>

<style scoped>
.preference-tip {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 12px;
}

.preference-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.preference-row:last-child {
  border-bottom: none;
}
</style>
