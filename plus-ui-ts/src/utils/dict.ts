import { getDicts } from '@/api/system/dict/data';
import { useDictStore } from '@/store/modules/dict';
import i18n from '@/lang/index';

/** Translate a backend dict_label via dictLabel.* language keys */
export const translateDictLabel = (label?: string | null): string => {
  if (label == null || label === '') {
    return '';
  }
  const key = `dictLabel.${label}`;
  if (i18n.global.te(key)) {
    return String(i18n.global.t(key));
  }
  return label;
};

const localizeOptions = (list: DictDataOption[]): DictDataOption[] =>
  list.map((item) => ({
    ...item,
    label: translateDictLabel(item.label)
  }));

/**
 * 获取字典数据（缓存原始中文 label；展示时按当前语言翻译，切换语言自动刷新）
 */
export const useDict = (...args: string[]): { [key: string]: DictDataOption[] } => {
  const res = reactive<{
    [key: string]: DictDataOption[];
  }>({});
  const rawMap: Record<string, DictDataOption[]> = {};

  const refreshLocalized = () => {
    args.forEach((dictType) => {
      const raw = rawMap[dictType] ?? [];
      res[dictType] = localizeOptions(raw);
    });
  };

  args.forEach((dictType) => {
    res[dictType] = [];
    const cached = useDictStore().getDict(dictType);
    if (cached) {
      rawMap[dictType] = cached;
      res[dictType] = localizeOptions(cached);
    } else {
      getDicts(dictType).then((resp) => {
        const raw = resp.data.map(
          (p): DictDataOption => ({ label: p.dictLabel, value: p.dictValue, elTagType: p.listClass, elTagClass: p.cssClass })
        );
        useDictStore().setDict(dictType, raw);
        rawMap[dictType] = raw;
        res[dictType] = localizeOptions(raw);
      });
    }
  });

  watch(
    () => i18n.global.locale.value,
    () => {
      refreshLocalized();
    }
  );

  return res;
};
