package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.service.IRpmOssUploadService;
import org.dromara.system.domain.vo.SysOssUploadVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * RPM 业务附件 OSS 上传（项目级 MinIO 路径）。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/oss")
public class RpmOssUploadController extends BaseController {

    private final IRpmOssUploadService ossUploadService;

    /**
     * 上传 RPM 业务附件到项目固化的 MinIO 路径。
     */
    @SaCheckPermission(value = {
        "rpm:project:edit",
        "rpm:projectFile:add",
        "rpm:projectFile:edit",
        "rpm:milestone:add",
        "rpm:milestone:edit",
        "rpm:projectArchive:edit",
        "rpm:projectArchive:supplement",
        "rpm:projectArchive:add",
        "rpm:contract:add",
        "rpm:contract:edit",
        "rpm:invoice:add",
        "rpm:invoice:edit"
    }, mode = SaMode.OR)
    @Log(title = "RPM附件上传", businessType = BusinessType.INSERT)
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<SysOssUploadVo> upload(
        @RequestPart("file") MultipartFile file,
        @NotNull(message = "项目ID不能为空") @RequestParam Long projectId,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) Long docTypeId,
        @RequestParam(value = "zone", required = false) String zone) {
        SysOssVo oss = ossUploadService.upload(file, projectId, category, docTypeId, zone);
        SysOssUploadVo uploadVo = new SysOssUploadVo();
        uploadVo.setUrl(oss.getUrl());
        uploadVo.setFileName(oss.getOriginalName());
        uploadVo.setOssId(oss.getOssId().toString());
        return R.ok(uploadVo);
    }
}
