import { ProjectForm, ProjectMemberRow, ProjectQuery, ProjectVO } from '@/api/rpm/project/types';

export interface HistoricalArchiveClosureForm {
  closureSummary?: string;
  acceptanceResult?: string;
  acceptanceDate?: string;
  archiveBoxNo?: string;
  archiveLocation?: string;
  reportOssId?: string | number;
  digitalArchivePath?: string;
  closureRemark?: string;
}

export interface HistoricalArchiveSaveForm extends ProjectForm, HistoricalArchiveClosureForm {}

export interface HistoricalArchiveDetailVO extends ProjectVO, HistoricalArchiveClosureForm {
  closure?: HistoricalArchiveClosureForm & {
    archiveTime?: string;
    archiveUserName?: string;
  };
  entrySource?: string;
  archiveConfirmTime?: string;
  archiveConfirmBy?: string | number;
  archiveConfirmByName?: string;
}

export interface HistoricalArchiveQuery extends ProjectQuery {
  archiveTab?: 'draft' | 'archived';
}

export type HistoricalArchiveMode = 'draft' | 'supplement' | 'readonly';
