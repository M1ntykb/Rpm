export interface OssVO extends BaseEntity {
  ossId: string | number;
  fileName: string;
  originalName: string;
  fileSuffix: string;
  url: string;
  createByName: string;
  service: string;
}

export interface OssQuery extends PageQuery {
  fileName: string;
  originalName: string;
  fileSuffix: string;
  createTime: string;
  service: string;
  orderByColumn: string;
  isAsc: string;
}
export interface OssForm {
  file: undefined | string;
}

export interface OssPreviewVO {
  previewMode?: 'native-pdf' | 'native-image' | 'content-html' | 'content-text' | 'docx-preview' | 'office-pdf';
  previewUrl?: string;
  nativeUrl?: string;
  contentHtml?: string;
  contentText?: string;
  ocrUsed?: boolean;
  previewHint?: string;
  originalName: string;
  fileSuffix: string;
}
