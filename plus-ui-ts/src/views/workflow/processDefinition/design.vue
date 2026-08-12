<template>
  <div ref="container" class="w-full h-[calc(100vh-88px)]">
    <iframe
      ref="iframe"
      :src="iframeUrl"
      frameborder="0"
      height="100%"
      style="height: 100%; width: inherit"
      sandbox="allow-scripts allow-same-origin allow-forms allow-popups allow-downloads"
      referrerpolicy="strict-origin-when-cross-origin"
    ></iframe>
  </div>
</template>

<script setup name="WarmFlow" lang="ts">
const { proxy } = getCurrentInstance();
import { onMounted } from 'vue';

// definitionId为需要查询的流程定义id，
// disabled为是否可编辑, 例如：查看的时候不可编辑，不可保存
const iframeUrl = ref('');
const baseUrl = import.meta.env.VITE_APP_BASE_API;
const iframeLoaded = () => {
  // iframe监听组件内设计器保存事件
  window.onmessage = (event) => {
    // 安全：仅接受同源 iframe 消息，防任意窗口伪造事件触发页面动作
    if (event.origin !== window.location.origin) {
      return;
    }
    switch (event.data.method) {
      case 'close':
        close();
        break;
    }
  };
};
const open = async (definitionId, disabled) => {
  // disabled=true 时设计器只读（查看定义图）；未传参时默认只读，避免误改已发布定义
  const readOnly = disabled === true || disabled === 'true' || disabled === undefined || disabled === null;
  const url = baseUrl + `/warm-flow-ui/index.html?id=${definitionId}&disabled=${readOnly}&onlyDesignShow=true`;
  iframeUrl.value = url;
};
/** 关闭按钮 */
function close() {
  const obj = { path: '/workflow/processDefinition', query: { activeName: proxy.$route.query.activeName } };
  proxy.$tab.closeOpenPage(obj);
}

onMounted(() => {
  iframeLoaded();
  open(proxy.$route.query.definitionId, proxy.$route.query.disabled);
});
/**
 * 对外暴露子组件方法
 */
defineExpose({
  open
});
</script>
