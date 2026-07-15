<template>
  <div class="page-container" />
</template>

<script setup name="RpmProjectTerminate" lang="ts">
/** 终止申请已并入「状态与终止」页；保留本路由以兼容旧菜单/书签。 */
const route = useRoute();
const router = useRouter();

onMounted(() => {
  const candidates = ['/rpm/projectChange/statusRequest', '/rpm/statusRequest'];
  const target = candidates.find((p) => router.resolve({ path: p }).matched.length > 0) || candidates[0];
  router.replace({
    path: target,
    query: { ...route.query, tab: 'terminate' }
  });
});
</script>
