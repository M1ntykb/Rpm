package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * 主库 {@code sys_oss} 访问（与科研从库默认 {@code @DS("slave")} 隔离）。
 *
 * <p>写入须 {@link Propagation#REQUIRES_NEW}：外层从库事务已占用连接时，仅切 DS 仍会落到
 * {@code rpm_research_project}，出现表不存在。</p>
 */
@Component
@RequiredArgsConstructor
public class RpmSysOssMasterHelper {

    private final ISysOssService ossService;

    @DS("master")
    public SysOssVo getById(Long ossId) {
        return ossService.getById(ossId);
    }

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public SysOssVo upload(MultipartFile file, String objectKey) {
        return ossService.upload(file, objectKey);
    }
}
