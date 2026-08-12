<template>
  <div class="user-info-head" @click="editCropper()">
    <img :src="options.img" :title="t('profile.uploadAvatarTitle')" class="img-circle img-lg" @error="handleAvatarLoadError" />
    <el-dialog
      v-model="open"
      :title="title"
      :width="dialogWidth"
      :top="dialogTop"
      append-to-body
      :class="{ 'avatar-dialog--mobile': isMobile }"
      class="avatar-dialog"
      @opened="modalOpened"
      @close="closeDialog"
    >
      <div class="avatar-cropper-wrap">
        <div class="avatar-cropper-col avatar-cropper-col--edit">
          <vue-cropper
            v-if="visible"
            ref="cropper"
            :img="options.img"
            :info="true"
            :auto-crop="options.autoCrop"
            :auto-crop-width="options.autoCropWidth"
            :auto-crop-height="options.autoCropHeight"
            :fixed-box="options.fixedBox"
            :output-type="options.outputType"
            @real-time="realTime"
          />
        </div>
        <div class="avatar-cropper-col avatar-cropper-col--preview">
          <div class="avatar-upload-preview">
            <img :src="options.previews.url" :style="options.previews.img" />
          </div>
        </div>
      </div>
      <div class="avatar-toolbar">
        <el-upload
          action="#"
          :http-request="requestUpload"
          :show-file-list="false"
          :before-upload="beforeUpload"
          class="avatar-toolbar__upload"
        >
          <el-button>
            {{ t('common.choose') }}
            <el-icon class="el-icon--right">
              <Upload />
            </el-icon>
          </el-button>
        </el-upload>
        <el-button icon="Plus" @click="changeScale(1)"></el-button>
        <el-button icon="Minus" @click="changeScale(-1)"></el-button>
        <el-button icon="RefreshLeft" @click="rotateLeft()"></el-button>
        <el-button icon="RefreshRight" @click="rotateRight()"></el-button>
        <el-button type="primary" class="avatar-toolbar__submit" @click="uploadImg()">{{ t('common.submit') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import 'vue-cropper/dist/index.css';
import { VueCropper } from 'vue-cropper';
import { useI18n } from 'vue-i18n';
import { uploadAvatar } from '@/api/system/user';
import { useUserStore } from '@/store/modules/user';
import { useAppStore } from '@/store/modules/app';
import { UploadRawFile } from 'element-plus';

interface Options {
  img: string | any; // 裁剪图片的地址
  autoCrop: boolean; // 是否默认生成截图框
  autoCropWidth: number; // 默认生成截图框宽度
  autoCropHeight: number; // 默认生成截图框高度
  fixedBox: boolean; // 固定截图框大小 不允许改变
  fileName: string;
  previews: any; // 预览数据
  outputType: string;
  visible: boolean;
}

const userStore = useUserStore();
const appStore = useAppStore();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();

const open = ref(false);
const visible = ref(false);
const title = computed(() => t('profile.editAvatar'));

const isMobile = computed(() => appStore.device === 'mobile');
const dialogWidth = computed(() => (isMobile.value ? '94vw' : '800px'));
const dialogTop = computed(() => (isMobile.value ? '3vh' : '15vh'));

const cropper = ref<any>({});
const avatarUrlRetried = ref(false);

/** 预签名 URL 过期时刷新头像（仅重试一次，避免死循环） */
const handleAvatarLoadError = async () => {
  if (avatarUrlRetried.value) {
    return;
  }
  avatarUrlRetried.value = true;
  try {
    await userStore.refreshAvatar();
    options.img = userStore.avatar;
  } catch {
    // 保持默认占位，由用户重新上传
  }
};
//图片裁剪数据
const options = reactive<Options>({
  img: userStore.avatar,
  autoCrop: true,
  autoCropWidth: 200,
  autoCropHeight: 200,
  fixedBox: true,
  outputType: 'png',
  fileName: '',
  previews: {},
  visible: false
});

/** 编辑头像 */
const editCropper = () => {
  open.value = true;
};
/** 打开弹出层结束时的回调 */
const modalOpened = () => {
  visible.value = true;
};
/** 覆盖默认上传行为 */
const requestUpload = (): any => {};
/** 向左旋转 */
const rotateLeft = () => {
  cropper.value.rotateLeft();
};
/** 向右旋转 */
const rotateRight = () => {
  cropper.value.rotateRight();
};
/** 图片缩放 */
const changeScale = (num: number) => {
  num = num || 1;
  cropper.value.changeScale(num);
};
/** 上传预处理 */
const beforeUpload = (file: UploadRawFile): any => {
  if (file.type.indexOf('image/') == -1) {
    proxy?.$modal.msgError(t('profile.avatarTypeError'));
  } else {
    const reader = new FileReader();
    reader.readAsDataURL(file);
    reader.onload = () => {
      options.img = reader.result;
      options.fileName = file.name;
    };
  }
};
/** 上传图片 */
const uploadImg = async () => {
  cropper.value.getCropBlob(async (data: any) => {
    const formData = new FormData();
    formData.append('avatarfile', data, options.fileName);
    try {
      const res = await uploadAvatar(formData);
      open.value = false;
      options.img = res.data.imgUrl;
      userStore.setAvatar(res.data.imgUrl);
      avatarUrlRetried.value = false;
      proxy?.$modal.msgSuccess(t('common.success'));
      visible.value = false;
    } catch (error: any) {
      const errMsg = error?.msg || error?.message || t('profile.avatarUploadFail');
      proxy?.$modal.msgError(errMsg);
    }
  });
};
/** 实时预览 */
const realTime = (data: any) => {
  options.previews = data;
};
/** 关闭窗口 */
const closeDialog = () => {
  options.img = userStore.avatar;
  options.visible = false;
};
</script>

<style lang="scss" scoped>
.user-info-head {
  position: relative;
  display: inline-block;
  height: 120px;
}

.user-info-head:hover:after {
  content: '+';
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  color: #fff;
  background: rgba(0, 0, 0, 0.5);
  font-size: 24px;
  font-style: normal;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  cursor: pointer;
  line-height: 110px;
  border-radius: 50%;
}

/* ===== 头像裁剪弹窗：桌面端保持原两栏布局 ===== */
.avatar-dialog :deep(.el-dialog__body) {
  padding: 16px 20px;
}

.avatar-cropper-wrap {
  display: flex;
  flex-wrap: wrap;
  align-items: stretch;
  gap: 16px;
}

.avatar-cropper-col--edit {
  flex: 1 1 360px;
  min-width: 0;
  height: 350px;
}

.avatar-cropper-col--preview {
  flex: 0 0 200px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-upload-preview {
  width: 200px;
  height: 200px;
  border-radius: 50%;
  overflow: hidden;
  background: var(--bg-elevated, #f5f5f5);
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-upload-preview img {
  max-width: 100%;
  max-height: 100%;
}

/* 工具栏：横向排列、触摸目标 ≥40px */
.avatar-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
}

.avatar-toolbar :deep(.el-button) {
  min-height: 40px;
  min-width: 40px;
  padding: 8px 12px;
}

.avatar-toolbar__upload {
  display: inline-flex;
}

.avatar-toolbar__submit {
  margin-left: auto;
}

/* ===== 移动端（@media max-width: 991px 与 appStore.device==='mobile' 双保险） ===== */
@media (max-width: 991px) {
  .avatar-dialog :deep(.el-dialog) {
    width: 94vw !important;
    margin-top: 3vh !important;
    max-height: 90vh;
  }

  .avatar-dialog :deep(.el-dialog__body) {
    padding: 12px 14px;
    max-height: calc(90vh - 110px);
    overflow-y: auto;
  }

  .avatar-cropper-wrap {
    flex-direction: column;
    gap: 12px;
  }

  /* 裁剪区宽度 100%、高度自适应（不写死 px），保证不溢出 */
  .avatar-cropper-col--edit {
    flex: 1 1 auto;
    width: 100%;
    height: 56vw;
    max-height: 60vh;
    min-height: 240px;
  }

  /* 预览圆与裁剪区纵向排列，避免重叠 */
  .avatar-cropper-col--preview {
    flex: 0 0 auto;
    width: 100%;
    justify-content: flex-start;
  }

  .avatar-upload-preview {
    width: 120px;
    height: 120px;
  }

  /* 按钮横向排列在底部，触摸目标 ≥40px */
  .avatar-toolbar {
    gap: 8px;
  }

  .avatar-toolbar :deep(.el-button) {
    min-height: 40px;
    min-width: 44px;
    font-size: 14px;
  }

  .avatar-toolbar__submit {
    margin-left: 0;
    flex: 1 1 100%;
    height: 44px;
  }
}

/* 当 JS 判定为 mobile 时（通过 class 钩子）复用同一套移动样式 */
.avatar-dialog--mobile :deep(.el-dialog) {
  width: 94vw !important;
  margin-top: 3vh !important;
  max-height: 90vh;
}
.avatar-dialog--mobile :deep(.el-dialog__body) {
  padding: 12px 14px;
  max-height: calc(90vh - 110px);
  overflow-y: auto;
}
.avatar-dialog--mobile .avatar-cropper-wrap {
  flex-direction: column;
  gap: 12px;
}
.avatar-dialog--mobile .avatar-cropper-col--edit {
  flex: 1 1 auto;
  width: 100%;
  height: 56vw;
  max-height: 60vh;
  min-height: 240px;
}
.avatar-dialog--mobile .avatar-cropper-col--preview {
  flex: 0 0 auto;
  width: 100%;
  justify-content: flex-start;
}
.avatar-dialog--mobile .avatar-upload-preview {
  width: 120px;
  height: 120px;
}
.avatar-dialog--mobile .avatar-toolbar__submit {
  margin-left: 0;
  flex: 1 1 100%;
  height: 44px;
}
</style>
