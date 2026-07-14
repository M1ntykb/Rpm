<template>
  <div class="upload-file">
    <el-upload
      ref="fileUploadRef"
      multiple
      :action="uploadFileUrl"
      :data="data"
      :before-upload="handleBeforeUpload"
      :file-list="fileList"
      :limit="limit"
      :accept="fileAccept"
      :on-error="handleUploadError"
      :on-exceed="handleExceed"
      :on-success="handleUploadSuccess"
      :show-file-list="false"
      :headers="headers"
      class="upload-file-uploader"
      v-if="!disabled"
    >
      <!-- 上传按钮 -->
      <el-button type="primary">{{ t('upload.chooseFile') }}</el-button>
    </el-upload>
    <!-- 上传提示 -->
    <div v-if="showTip && !disabled" class="el-upload__tip">
      {{ t('upload.tipStart') }}
      <template v-if="fileSize">
        {{ t('upload.tipSizeLead') }} <b style="color: #f56c6c">{{ fileSize }}MB</b>
      </template>
      <template v-if="fileType">
        {{ t('upload.tipTypeLead') }} <b style="color: #f56c6c">{{ fileType.join('/') }}</b>
      </template>
      {{ t('upload.tipEnd') }}
    </div>
    <!-- 文件列表 -->
    <transition-group class="upload-file-list el-upload-list el-upload-list--text" name="el-fade-in-linear" tag="ul">
      <li v-for="(file, index) in fileList" :key="file.uid" class="el-upload-list__item ele-upload-list__item-content">
        <el-link :underline="false" :title="t('upload.downloadTitle')" @click="handleFileNameClick(file)">
          <span class="el-icon-document"> {{ getFileName(file.name) }} </span>
        </el-link>
        <div class="ele-upload-list__item-content-action">
          <el-button v-if="canPreviewFile(file)" type="primary" link @click="handlePreview(file, 'window')">{{ t('upload.preview') }}</el-button>
          <el-button
            v-if="canPreviewFile(file)"
            type="primary"
            link
            :title="t('upload.previewInDialog')"
            @click="handlePreview(file, 'dialog')"
          >
            <el-icon><Monitor /></el-icon>
          </el-button>
          <el-button type="danger" v-if="!disabled" link @click="handleDelete(index)">{{ t('upload.delete') }}</el-button>
        </div>
      </li>
    </transition-group>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { propTypes } from '@/utils/propTypes';
import { delOss, listByIds } from '@/api/system/oss';
import { globalHeaders } from '@/utils/request';
import { isPreviewableFileName, isPreviewEnabled, openFilePreview, type FilePreviewMode } from '@/utils/filePreview';
import { Monitor } from '@element-plus/icons-vue';

interface UploadFileItem {
  name: string;
  url?: string;
  ossId?: string | number;
  uid?: number;
}

const props = defineProps({
  modelValue: {
    type: [String, Object, Array],
    default: () => []
  },
  // 数量限制
  limit: propTypes.number.def(5),
  // 大小限制(MB)
  fileSize: propTypes.number.def(5),
  // 文件类型, 例如['png', 'jpg', 'jpeg']
  fileType: propTypes.array.def(['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'pdf']),
  // 是否显示提示
  isShowTip: propTypes.bool.def(true),
  // 禁用组件（仅查看文件）
  disabled: propTypes.bool.def(false),
  // 预览模式：window 新窗口 / dialog 弹窗 / both 两种都支持（默认新窗口，both 时显示弹窗入口）
  previewMode: propTypes.string.def('both'),
  // 自定义上传地址；空则用系统 /resource/oss/upload
  uploadUrl: propTypes.string.def(''),
  // 额外表单字段，如 { projectId, category, docTypeId }
  data: {
    type: Object,
    default: () => ({})
  }
});

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const emit = defineEmits(['update:modelValue']);
const number = ref(0);
const uploadList = ref<UploadFileItem[]>([]);

const baseUrl = import.meta.env.VITE_APP_BASE_API;
const uploadFileUrl = computed(() =>
  props.uploadUrl ? props.uploadUrl : baseUrl + '/resource/oss/upload'
);
const headers = ref(globalHeaders());

const fileList = ref<UploadFileItem[]>([]);
const showTip = computed(() => props.isShowTip && (props.fileType || props.fileSize));

const fileUploadRef = ref<ElUploadInstance>();

// 监听 fileType 变化，更新 fileAccept
const fileAccept = computed(() => props.fileType.map((type) => `.${type}`).join(','));

// 生成文件 uid：优先用原生 UUID，回退到时间戳+随机数+自增，避免同毫秒多文件撞 uid
const generateUid = (salt: number): number => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    // 取 UUID 前段哈希成数字，满足 el-upload uid 数字约定
    const hex = crypto.randomUUID().replace(/-/g, '').slice(0, 8);
    return parseInt(hex, 16) + salt;
  }
  return Math.floor(Date.now() + Math.random() * 1e6) + salt;
};

watch(
  () => props.modelValue,
  async (val) => {
    if (val) {
      let temp = 1;
      // 首先将值转为数组
      let list: UploadFileItem[] = [];
      if (Array.isArray(val)) {
        list = val as UploadFileItem[];
      } else {
        const res = await listByIds(val);
        list = res.data.map((oss) => {
          return {
            name: oss.originalName,
            url: oss.url,
            ossId: oss.ossId
          };
        });
      }
      // 然后将数组转为对象数组
      fileList.value = list.map((item) => {
        const next: UploadFileItem = { name: item.name, url: item.url, ossId: item.ossId };
        next.uid = item.uid ?? generateUid(temp++);
        return next;
      });
    } else {
      fileList.value = [];
      return [];
    }
  },
  { immediate: true }
);

// 上传前校检格式和大小
const handleBeforeUpload = (file: any) => {
  // 校检文件类型
  if (props.fileType.length) {
    const fileName = file.name.split('.');
    const fileExt = fileName[fileName.length - 1];
    const isTypeOk = props.fileType.indexOf(fileExt) >= 0;
    if (!isTypeOk) {
      proxy?.$modal.msgError(t('upload.errTypeFile', { types: props.fileType.join('/') }));
      return false;
    }
  }
  // 校检文件名是否包含特殊字符
  if (file.name.includes(',')) {
    proxy?.$modal.msgError(t('upload.errCommaName'));
    return false;
  }
  // 校检文件大小
  if (props.fileSize) {
    const isLt = file.size / 1024 / 1024 < props.fileSize;
    if (!isLt) {
      proxy?.$modal.msgError(t('upload.errMaxSizeFile', { size: props.fileSize }));
      return false;
    }
  }
  proxy?.$modal.loading(t('upload.uploadingFile'));
  number.value++;
  return true;
};

// 文件个数超出
const handleExceed = () => {
  proxy?.$modal.msgError(t('upload.errMaxCount', { limit: props.limit }));
};

// 上传失败
const handleUploadError = () => {
  proxy?.$modal.msgError(t('upload.failFile'));
};

// 上传成功回调
const handleUploadSuccess = (res: any, file: UploadFile) => {
  if (res.code === 200) {
    uploadList.value.push({
      name: res.data.fileName,
      url: res.data.url,
      ossId: res.data.ossId
    });
    uploadedSuccessfully();
  } else {
    number.value--;
    proxy?.$modal.closeLoading();
    proxy?.$modal.msgError(res.msg);
    fileUploadRef.value?.handleRemove(file);
    uploadedSuccessfully();
  }
};

// 删除文件
const handleDelete = async (index: number) => {
  const ossId = fileList.value[index].ossId;
  if (ossId === undefined || ossId === null || ossId === '') {
    fileList.value.splice(index, 1);
    emit('update:modelValue', listToString(fileList.value));
    return;
  }
  try {
    await delOss(ossId);
    fileList.value.splice(index, 1);
    emit('update:modelValue', listToString(fileList.value));
  } catch {
    proxy?.$modal.msgError(t('upload.failFile'));
  }
};

// 上传结束处理
const uploadedSuccessfully = () => {
  if (number.value > 0 && uploadList.value.length === number.value) {
    fileList.value = fileList.value.filter((f) => f.url !== undefined).concat(uploadList.value);
    uploadList.value = [];
    number.value = 0;
    emit('update:modelValue', listToString(fileList.value));
    proxy?.$modal.closeLoading();
  }
};

// 获取文件名称
const getFileName = (name: string) => {
  // 如果是url那么取最后的名字 如果不是直接返回
  if (name.lastIndexOf('/') > -1) {
    return name.slice(name.lastIndexOf('/') + 1);
  } else {
    return name;
  }
};

const canPreviewFile = (file: { name?: string; ossId?: string | number }) => {
  return isPreviewEnabled() && !!file.ossId && isPreviewableFileName(file.name);
};

const resolvePreviewMode = (mode?: FilePreviewMode): FilePreviewMode => {
  if (mode) {
    return mode;
  }
  if (props.previewMode === 'dialog') {
    return 'dialog';
  }
  return 'window';
};

const handlePreview = async (file: { ossId?: string | number }, mode?: FilePreviewMode) => {
  if (!file.ossId) {
    return;
  }
  await openFilePreview(file.ossId, resolvePreviewMode(mode));
};

// 点击文件名：始终触发下载（文件名与列表显示一致）
const handleFileNameClick = (file: { ossId?: string | number }) => {
  if (!file.ossId) {
    return;
  }
  proxy?.$download.oss(file.ossId);
};

// 对象转成指定字符串分隔
const listToString = (list: UploadFileItem[], separator?: string) => {
  let strs = '';
  separator = separator || ',';
  list.forEach((item) => {
    if (item.ossId) {
      strs += item.ossId + separator;
    }
  });
  return strs != '' ? strs.substring(0, strs.length - 1) : '';
};
</script>

<style lang="scss" scoped>
.upload-file-uploader {
  margin-bottom: 5px;
}

.upload-file-list .el-upload-list__item {
  border: 1px solid #e4e7ed;
  line-height: 2;
  margin-bottom: 10px;
  position: relative;
}

.upload-file-list .ele-upload-list__item-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: inherit;
}

.ele-upload-list__item-content-action .el-link {
  margin-right: 10px;
}
</style>
