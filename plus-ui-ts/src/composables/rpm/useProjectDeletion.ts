import { delProject } from '@/api/rpm/project';
import type { ProjectVO } from '@/api/rpm/project/types';
import modal from '@/plugins/modal';
import { useTagsViewStore } from '@/store/modules/tagsView';
import { getDeletableProjectIds, isDeletedProjectView, isProjectDeletionRelatedView } from '@/utils/rpm/projectDeletion';
import { ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRoute } from 'vue-router';

export const useProjectDeletion = () => {
  const { t } = useI18n();
  const route = useRoute();
  const tagsView = useTagsViewStore();
  const deleting = ref(false);

  const deleteProjects = async (rows: ProjectVO[], remove: (ids: string[]) => Promise<unknown> = delProject): Promise<boolean> => {
    const ids = getDeletableProjectIds(rows);
    if (!ids.length || deleting.value) return false;
    deleting.value = true;
    try {
      const confirmation =
        rows.length === 1
          ? t('projectApply.modal.confirm.deleteOne', { projectName: rows[0].projectName || rows[0].projectNo || ids[0] })
          : t('projectApply.modal.confirm.deleteSelected', { count: ids.length });
      await modal.confirm(confirmation);
      await remove(ids);

      const deletedIds = new Set(ids);
      for (const view of [...tagsView.getVisitedViews()]) {
        if (!isProjectDeletionRelatedView(view.path)) continue;
        if (view.name !== route.name) void tagsView.delCachedView(view);
        if (view.path !== route.path && isDeletedProjectView(view, deletedIds)) void tagsView.delVisitedView(view);
      }
      modal.msgSuccess(t('projectApply.modal.success.delete'));
      return true;
    } catch (error) {
      if (error === 'cancel' || error === 'close') return false;
      throw error;
    } finally {
      deleting.value = false;
    }
  };

  return { deleting, deleteProjects };
};
