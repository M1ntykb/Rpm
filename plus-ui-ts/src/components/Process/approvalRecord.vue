<template>
  <div class="container">
    <el-dialog
      v-model="visible"
      draggable
      :title="t('workflowProcessComponents.approvalRecordTitle')"
      :width="props.width"
      :height="props.height"
      :close-on-click-modal="false"
    >
      <el-tabs v-model="tabActiveName" class="demo-tabs">
        <el-tab-pane v-loading="loading" :label="t('workflowProcessComponents.tabFlowChart')" name="image" style="height: 68vh">
          <flowChart :ins-id="insId" v-if="insId" />
        </el-tab-pane>
        <el-tab-pane v-loading="loading" :label="t('workflowProcessComponents.tabApprovalInfo')" name="info">
          <div class="approval-record-body">
            <approval-flow-timeline class="mb-4" :nodes="timelineNodes" />
            <el-table :data="historyList" style="width: 100%" border stripe fit>
              <el-table-column type="index" :label="t('workflowTaskWait.index')" align="center" width="60"></el-table-column>
              <el-table-column prop="nodeName" :label="t('workflowTaskWait.taskName')" sortable align="center"></el-table-column>
              <el-table-column prop="approveName" :show-overflow-tooltip="true" :label="t('workflowTaskWait.assignee')" sortable align="center">
                <template #default="scope">
                  <template v-if="scope.row.approveName">
                    <el-tag v-for="(item, index) in scope.row.approveName.split(',')" :key="index" type="success" round>{{ item }}</el-tag>
                  </template>
                  <template v-else>
                    <el-tag type="success" round>{{ t('workflowTaskWait.assigneeNone') }}</el-tag></template
                  >
                </template>
              </el-table-column>
              <el-table-column prop="flowStatus" :label="t('workflowMyDocument.instanceState')" width="80" sortable align="center">
                <template #default="scope">
                  <dict-tag :options="wf_task_status" :value="scope.row.flowStatus"></dict-tag>
                </template>
              </el-table-column>
              <el-table-column
                prop="message"
                :label="t('workflowProcessComponents.approvalComment')"
                :show-overflow-tooltip="true"
                sortable
                align="center"
              ></el-table-column>
              <el-table-column
                prop="createTime"
                :label="t('workflowLeave.startTime')"
                width="160"
                :show-overflow-tooltip="true"
                sortable
                align="center"
              ></el-table-column>
              <el-table-column
                prop="updateTime"
                :label="t('workflowLeave.endTime')"
                width="160"
                :show-overflow-tooltip="true"
                sortable
                align="center"
              ></el-table-column>
              <el-table-column
                prop="runDuration"
                :label="t('workflowProcessComponents.runDuration')"
                width="140"
                :show-overflow-tooltip="true"
                sortable
                align="center"
              ></el-table-column>
              <el-table-column prop="attachmentList" width="120" :label="t('workflowProcessComponents.attachment')" align="center">
                <template #default="scope">
                  <el-popover v-if="scope.row.attachmentList && scope.row.attachmentList.length > 0" placement="right" :width="310" trigger="click">
                    <template #reference>
                      <el-button type="primary" style="margin-right: 16px">{{ t('workflowProcessComponents.attachmentBtn') }}</el-button>
                    </template>
                    <el-table border :data="scope.row.attachmentList">
                      <el-table-column
                        prop="originalName"
                        width="202"
                        :show-overflow-tooltip="true"
                        :label="t('workflowProcessComponents.attachmentName')"
                      ></el-table-column>
                      <el-table-column prop="name" width="180" align="center" :show-overflow-tooltip="true" :label="t('workflowTaskWait.actions')">
                        <template #default="tool">
                          <el-button v-if="canPreviewAttachment(tool.row)" type="text" @click="handlePreview(tool.row.ossId, 'window')">
                            {{ t('upload.preview') }}
                          </el-button>
                          <el-button v-if="canPreviewAttachment(tool.row)" type="text" :title="t('upload.previewInDialog')" @click="handlePreview(tool.row.ossId, 'dialog')">
                            <el-icon><Monitor /></el-icon>
                          </el-button>
                          <el-button type="text" @click="handleDownload(tool.row.ossId)">{{ t('workflowProcessComponents.download') }}</el-button>
                        </template>
                      </el-table-column>
                    </el-table>
                  </el-popover>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { flowHisTaskList } from '@/api/workflow/instance';
import { propTypes } from '@/utils/propTypes';
import { listByIds } from '@/api/system/oss';
import FlowChart from '@/components/Process/flowChart.vue';
import ApprovalFlowTimeline, { type ApprovalFlowNode } from '@/components/Process/ApprovalFlowTimeline.vue';
import { isPreviewableFileName, isPreviewEnabled, openFilePreview, type FilePreviewMode } from '@/utils/filePreview';
import { Monitor } from '@element-plus/icons-vue';

const { t } = useI18n();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { wf_task_status } = toRefs<any>(proxy?.useDict('wf_task_status'));
const props = defineProps({
  width: propTypes.string.def('80%'),
  height: propTypes.string.def('100%')
});
const loading = ref(false);
const visible = ref(false);
const historyList = ref<Array<any>>([]);
const tabActiveName = ref('image');
const insId = ref<string | null>(null);

const timelineNodes = computed<ApprovalFlowNode[]>(() => {
  const list = historyList.value || [];
  return list.map((item, idx) => {
    const status = String(item.flowStatus ?? '');
    const done = ['pass', 'finish', 'completed', '2', '1'].includes(status) || !!item.updateTime;
    const reject = ['back', 'reject', 'termination', 'cancel', '9', '4'].includes(status);
    return {
      name: item.nodeName || '-',
      assignee: item.approveName || t('workflowTaskWait.assigneeNone'),
      time: item.updateTime || item.createTime,
      message: item.message,
      done: done && !reject,
      reject,
      active: !done && !reject && idx === list.length - 1
    };
  });
});

//初始化查询审批记录
const init = async (businessId: string | number) => {
  visible.value = true;
  loading.value = true;
  tabActiveName.value = 'image';
  historyList.value = [];
  insId.value = null;
  try {
    const resp = await flowHisTaskList(businessId);
    if (!resp.data) {
      return;
    }
    historyList.value = resp.data.list;
    insId.value = resp.data.instanceId;
    if (historyList.value.length > 0) {
      // 每个任务附件单独拉取并容错，避免单个失败影响整列
      await Promise.all(
        historyList.value.map(async (item) => {
          if (!item.ext) {
            item.attachmentList = [];
            return;
          }
          try {
            const res = await getIds(item.ext);
            item.attachmentList = res.data || [];
          } catch {
            item.attachmentList = [];
          }
        })
      );
    }
  } catch {
    historyList.value = [];
    proxy?.$modal.msgError(t('workflowProcessComponents.approvalRecordLoadFail'));
  } finally {
    loading.value = false;
  }
};
const getIds = async (ids: string | number) => {
  const res = await listByIds(ids);
  return res;
};

/** 下载按钮操作 */
const handleDownload = (ossId: string) => {
  proxy?.$download.oss(ossId);
};

const canPreviewAttachment = (row: { originalName?: string; fileName?: string }) => {
  return isPreviewEnabled() && isPreviewableFileName(row.originalName || row.fileName);
};

const handlePreview = async (ossId: string | number, mode: FilePreviewMode = 'window') => {
  await openFilePreview(ossId, mode);
};

/**
 * 对外暴露子组件方法
 */
defineExpose({
  init
});
</script>
<style lang="scss" scoped>
.container {
  :deep(.el-dialog .el-dialog__body) {
    max-height: calc(100vh - 170px) !important;
    min-height: calc(100vh - 170px) !important;
  }
}

.approval-record-body {
  padding: 4px 0;
}

.mb-4 {
  margin-bottom: 16px;
}
</style>
