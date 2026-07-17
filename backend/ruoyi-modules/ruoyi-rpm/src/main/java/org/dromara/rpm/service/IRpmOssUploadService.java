package org.dromara.rpm.service;

import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.web.multipart.MultipartFile;

/**
 * RPM 业务附件 OSS 上传（项目级 MinIO 路径）。
 */
public interface IRpmOssUploadService {

    /**
     * 上传附件到项目固化的 MinIO 路径。
     *
     * @param file       上传文件
     * @param projectId  项目 ID（必填）
     * @param category   可选类别编码（{@link org.dromara.rpm.enums.RpmOssCategory}）
     * @param docTypeId  可选材料类型 ID，用于类别映射
     * @param zone       可选存储分区（{@link org.dromara.rpm.enums.OssStorageZone}），默认 {@code rpm}
     * @return OSS 元数据
     */
    SysOssVo upload(MultipartFile file, Long projectId, String category, Long docTypeId, String zone);
}
