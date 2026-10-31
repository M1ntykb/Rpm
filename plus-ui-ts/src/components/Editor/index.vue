<template>
  <div :class="['editor-i18n', isEnLocale ? 'editor-i18n--en' : 'editor-i18n--zh']">
    <div>
      <el-upload
        v-if="type === 'url'"
        :action="upload.url"
        :before-upload="handleBeforeUpload"
        :on-success="handleUploadSuccess"
        :on-error="handleUploadError"
        class="editor-img-uploader"
        name="file"
        :show-file-list="false"
        :headers="upload.headers"
      >
        <i ref="uploadRef"></i>
      </el-upload>
    </div>
    <div class="editor">
      <quill-editor
        ref="quillEditorRef"
        v-model:content="content"
        content-type="html"
        :options="quillOptions"
        :style="styles"
        @text-change="(e: any) => $emit('update:modelValue', content)"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import '@vueup/vue-quill/dist/vue-quill.snow.css';

import { QuillEditor } from '@vueup/vue-quill';
import { computed, toRaw } from 'vue';
import { useI18n } from 'vue-i18n';
import { propTypes } from '@/utils/propTypes';
import { globalHeaders } from '@/utils/request';

defineEmits(['update:modelValue']);

const props = defineProps({
  /* 编辑器的内容 */
  modelValue: propTypes.string,
  /* 高度 */
  height: propTypes.number.def(400),
  /* 最小高度 */
  minHeight: propTypes.number.def(400),
  /* 只读 */
  readOnly: propTypes.bool.def(false),
  /* 上传文件大小限制(MB) */
  fileSize: propTypes.number.def(5),
  /* 类型（base64格式、url格式） */
  type: propTypes.string.def('url')
});

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t, locale } = useI18n();
const isEnLocale = computed(() => locale.value === 'en_US');

const upload = reactive<UploadOption>({
  headers: globalHeaders(),
  url: import.meta.env.VITE_APP_BASE_API + '/resource/oss/upload'
});
const quillEditorRef = ref();
const uploadRef = ref<HTMLDivElement>();

const quillOptions = computed(() => ({
  theme: 'snow',
  bounds: document.body,
  debug: 'warn',
  modules: {
    toolbar: {
      container: [
        ['bold', 'italic', 'underline', 'strike'],
        ['blockquote', 'code-block'],
        [{ list: 'ordered' }, { list: 'bullet' }],
        [{ indent: '-1' }, { indent: '+1' }],
        [{ size: ['small', false, 'large', 'huge'] }],
        [{ header: [1, 2, 3, 4, 5, 6, false] }],
        [{ color: [] }, { background: [] }],
        [{ align: [] }],
        ['clean'],
        ['link', 'image', 'video']
      ],
      handlers: {
        image: (value: boolean) => {
          if (value) {
            uploadRef.value?.click();
          } else {
            const quill = quillEditorRef.value?.getQuill?.();
            quill?.format('image', true);
          }
        }
      }
    }
  },
  placeholder: t('editor.placeholder'),
  readOnly: props.readOnly
}));

const styles = computed(() => {
  const style: any = {};
  if (props.minHeight) {
    style.minHeight = `${props.minHeight}px`;
  }
  if (props.height) {
    style.height = `${props.height}px`;
  }
  return style;
});

const content = ref('');
watch(
  () => props.modelValue,
  (v: string) => {
    if (v !== content.value) {
      content.value = v || '<p></p>';
    }
  },
  { immediate: true }
);

// 图片上传成功返回图片地址
const handleUploadSuccess = (res: any) => {
  // 如果上传成功
  if (res.code === 200) {
    // 获取富文本实例
    const quill = toRaw(quillEditorRef.value).getQuill();
    // 获取光标位置
    const length = quill.selection.savedRange.index;
    // 插入图片，res为服务器返回的图片链接地址
    quill.insertEmbed(length, 'image', res.data.url);
    // 调整光标到最后
    quill.setSelection(length + 1);
    proxy?.$modal.closeLoading();
  } else {
    proxy?.$modal.msgError(t('editor.imageInsertFail'));
    proxy?.$modal.closeLoading();
  }
};

// 图片上传前拦截
const handleBeforeUpload = (file: any) => {
  const type = ['image/jpeg', 'image/jpg', 'image/png', 'image/svg'];
  const isJPG = type.includes(file.type);
  //检验文件格式
  if (!isJPG) {
    proxy?.$modal.msgError(t('editor.imageTypeInvalid'));
    return false;
  }
  // 校检文件大小
  if (props.fileSize) {
    const isLt = file.size / 1024 / 1024 < props.fileSize;
    if (!isLt) {
      proxy?.$modal.msgError(t('editor.errMaxSize', { size: props.fileSize }));
      return false;
    }
  }
  proxy?.$modal.loading(t('editor.uploading'));
  return true;
};

// 图片失败拦截
const handleUploadError = (err: any) => {
  proxy?.$modal.msgError(t('editor.uploadFail'));
};
</script>

<style>
.editor-img-uploader {
  display: none;
}
.editor,
.ql-toolbar {
  white-space: pre-wrap !important;
  line-height: normal !important;
}
.quill-img {
  display: none;
}
.ql-snow .ql-picker.ql-size .ql-picker-label::before,
.ql-snow .ql-picker.ql-size .ql-picker-item::before {
  content: '14px';
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value='small']::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='small']::before {
  content: '10px';
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value='large']::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='large']::before {
  content: '18px';
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value='huge']::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='huge']::before {
  content: '32px';
}
.editor-i18n--zh .ql-snow .ql-tooltip[data-mode='link']::before {
  content: '请输入链接地址:';
}
.editor-i18n--zh .ql-snow .ql-tooltip.ql-editing a.ql-action::after {
  border-right: 0;
  content: '保存';
  padding-right: 0;
}
.editor-i18n--zh .ql-snow .ql-tooltip[data-mode='video']::before {
  content: '请输入视频地址:';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item::before {
  content: '文本';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='1']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='1']::before {
  content: '标题1';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='2']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='2']::before {
  content: '标题2';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='3']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='3']::before {
  content: '标题3';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='4']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='4']::before {
  content: '标题4';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='5']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='5']::before {
  content: '标题5';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='6']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='6']::before {
  content: '标题6';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-font .ql-picker-label::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-font .ql-picker-item::before {
  content: '标准字体';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-font .ql-picker-label[data-value='serif']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-font .ql-picker-item[data-value='serif']::before {
  content: '衬线字体';
}
.editor-i18n--zh .ql-snow .ql-picker.ql-font .ql-picker-label[data-value='monospace']::before,
.editor-i18n--zh .ql-snow .ql-picker.ql-font .ql-picker-item[data-value='monospace']::before {
  content: '等宽字体';
}
.editor-i18n--en .ql-snow .ql-tooltip[data-mode='link']::before {
  content: 'Enter link URL:';
}
.editor-i18n--en .ql-snow .ql-tooltip.ql-editing a.ql-action::after {
  border-right: 0;
  content: 'Save';
  padding-right: 0;
}
.editor-i18n--en .ql-snow .ql-tooltip[data-mode='video']::before {
  content: 'Enter video URL:';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item::before {
  content: 'Normal';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='1']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='1']::before {
  content: 'Heading 1';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='2']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='2']::before {
  content: 'Heading 2';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='3']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='3']::before {
  content: 'Heading 3';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='4']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='4']::before {
  content: 'Heading 4';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='5']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='5']::before {
  content: 'Heading 5';
}
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-label[data-value='6']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-header .ql-picker-item[data-value='6']::before {
  content: 'Heading 6';
}
.editor-i18n--en .ql-snow .ql-picker.ql-font .ql-picker-label::before,
.editor-i18n--en .ql-snow .ql-picker.ql-font .ql-picker-item::before {
  content: 'Sans serif';
}
.editor-i18n--en .ql-snow .ql-picker.ql-font .ql-picker-label[data-value='serif']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-font .ql-picker-item[data-value='serif']::before {
  content: 'Serif';
}
.editor-i18n--en .ql-snow .ql-picker.ql-font .ql-picker-label[data-value='monospace']::before,
.editor-i18n--en .ql-snow .ql-picker.ql-font .ql-picker-item[data-value='monospace']::before {
  content: 'Monospace';
}
</style>
