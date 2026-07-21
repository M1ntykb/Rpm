package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmNotice;
import org.dromara.rpm.domain.vo.RpmNoticeVo;

@DS("slave")
public interface RpmNoticeMapper extends BaseMapperPlus<RpmNotice, RpmNoticeVo> {
}
