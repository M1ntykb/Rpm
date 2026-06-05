import request from '@/utils/request';

export interface CollectionSubmitForm {
  projectId?: string | number;
  collectionType?: 'BUDGET' | 'ACHIEVEMENT' | 'BOTH';
  applyReason?: string;
  exportOssId?: string | number;
}

export const submitCollectionSubmit = (data: CollectionSubmitForm) => {
  return request({
    url: '/rpm/project/changeRequest/collectionSubmit',
    method: 'post',
    data
  });
};
