<template>
  <el-dropdown v-if="menuVisible" trigger="click" placement="bottom-end" @command="(cmd: ProjectChangeNavKind) => onCommand(cmd)" @click.stop>
    <el-button :link="linkStyle" :type="buttonType" :size="size" :plain="plain">
      {{ triggerLabel || t('projectManage.card.changeMenu.label') }}
      <el-icon class="el-icon--right"><ArrowDown /></el-icon>
    </el-button>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item v-for="item in visibleItems" :key="item.kind" :command="item.kind">
          {{ t(item.labelKey) }}
        </el-dropdown-item>
        <slot />
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup lang="ts">
import { ArrowDown } from '@element-plus/icons-vue';
import { useI18n } from 'vue-i18n';
import { navigateProjectChange, type ProjectChangeNavKind } from '@/composables/rpm/useProjectChangeNavigation';
import auth from '@/plugins/auth';

const props = withDefaults(
  defineProps<{
    projectId?: string | number;
    linkStyle?: boolean;
    plain?: boolean;
    buttonType?: '' | 'default' | 'primary' | 'success' | 'warning' | 'info' | 'danger' | 'text';
    size?: 'default' | 'small' | 'large';
    triggerLabel?: string;
  }>(),
  { linkStyle: true, plain: false, buttonType: 'primary', size: 'small', triggerLabel: '' }
);

const slots = useSlots();

const { t } = useI18n();
const router = useRouter();

const menuDefs: Array<{ kind: ProjectChangeNavKind; labelKey: string; perm: string | string[] }> = [
  { kind: 'field', labelKey: 'projectManage.card.changeMenu.field', perm: 'rpm:changeReq:list' },
  { kind: 'member', labelKey: 'projectManage.card.changeMenu.member', perm: 'rpm:changeReq:list' },
  { kind: 'status', labelKey: 'projectManage.card.changeMenu.statusHub', perm: 'rpm:statusReq:list' },
  { kind: 'collection', labelKey: 'projectManage.card.changeMenu.collection', perm: ['rpm:changeReq:list', 'rpm:collectionSubmit:add'] }
];

const hasPerm = (perm: string | string[]) => (Array.isArray(perm) ? perm.some((p) => auth.hasPermi(p)) : auth.hasPermi(perm));

const visibleItems = computed(() => menuDefs.filter((item) => hasPerm(item.perm)));
const menuVisible = computed(() => visibleItems.value.length > 0 || !!slots.default);

const onCommand = (kind: ProjectChangeNavKind) => {
  if (props.projectId === undefined || props.projectId === null || props.projectId === '') {
    return;
  }
  navigateProjectChange(router, props.projectId, kind);
};
</script>
