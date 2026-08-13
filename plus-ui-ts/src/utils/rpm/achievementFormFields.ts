/** 成果登记表单：按类型切换标签/必填（复用现有 achvNo / achvLevel / publishOrg / authors 字段，不改表结构）。 */

export const RPM_ACHV_TYPES = ['PAPER', 'PATENT', 'SOFTWARE_COPYRIGHT', 'BOOK', 'AWARD', 'STANDARD', 'OTHER'] as const;

export type RpmAchvType = (typeof RPM_ACHV_TYPES)[number];

export function normalizeRpmAchvType(type: string | undefined | null): RpmAchvType {
  switch (type) {
    case 'PAPER':
    case 'PATENT':
    case 'SOFTWARE_COPYRIGHT':
    case 'BOOK':
    case 'AWARD':
    case 'STANDARD':
    case 'OTHER':
      return type;
    default:
      return 'OTHER';
  }
}

export interface AchievementTypeFieldSpec {
  noRequired: boolean;
  levelRequired: boolean;
}

export function achievementTypeFieldSpec(type: string | undefined | null): AchievementTypeFieldSpec {
  const normalized = normalizeRpmAchvType(type);
  switch (normalized) {
    case 'PAPER':
      return { noRequired: false, levelRequired: false };
    case 'PATENT':
      return { noRequired: true, levelRequired: false };
    case 'SOFTWARE_COPYRIGHT':
      return { noRequired: true, levelRequired: false };
    case 'BOOK':
      return { noRequired: false, levelRequired: false };
    case 'AWARD':
      return { noRequired: false, levelRequired: true };
    case 'STANDARD':
      return { noRequired: false, levelRequired: false };
    case 'OTHER':
      return { noRequired: false, levelRequired: false };
    default: {
      const _exhaustive: never = normalized;
      return _exhaustive;
    }
  }
}

export function achievementTypeFieldI18nKey(
  type: string | undefined | null,
  field: 'achvNo' | 'achvNoPh' | 'achvLevel' | 'achvLevelPh' | 'publishOrg' | 'publishOrgPh' | 'publishDate' | 'authors' | 'authorsPh'
): string {
  return `rpmAchievement.typeFields.${normalizeRpmAchvType(type)}.${field}`;
}
