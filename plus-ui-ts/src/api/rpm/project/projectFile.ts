import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectDocTypeVO {
  docTypeId?: string | number;
  typeCode?: string;
  typeName?: string;
  bizPhase?: string;
  sortOrder?: number;
  status?: string;
}

export interface ProjectFileVO {
  fileId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  docTypeId?: string | number;
  docTypeName?: string;
  ossId?: string | number;
  ossUrl?: string;
  fileName?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

export interface ProjectFileForm {
  fileId?: string | number;
  projectId?: string | number;
  docTypeId?: string | number;
  ossId?: string | number;
  fileName?: string;
  remark?: string;
}

export interface ProjectFileQuery {
  projectId?: string | number;
  pageNum?: number;
  pageSize?: number;
}

export const listProjectDocTypes = (): AxiosPromise<ProjectDocTypeVO[]> => {
  return request({ url: '/rpm/project/file/docTypes', method: 'get' });
};

export const listProjectFile = (query: ProjectFileQuery) => {
  return request({ url: '/rpm/project/file/list', method: 'get', params: query });
};

export const getProjectFile = (fileId: string | number): AxiosPromise<ProjectFileVO> => {
  return request({ url: '/rpm/project/file/' + fileId, method: 'get' });
};

export const addProjectFile = (data: ProjectFileForm) => {
  return request({ url: '/rpm/project/file', method: 'post', data });
};

export const updateProjectFile = (data: ProjectFileForm) => {
  return request({ url: '/rpm/project/file', method: 'put', data });
};

export const delProjectFile = (fileId: string | number | Array<string | number>) => {
  return request({ url: '/rpm/project/file/' + fileId, method: 'delete' });
};
