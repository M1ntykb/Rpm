package org.dromara.system.service.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.system.config.properties.LibreOfficePreviewProperties;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 本机 LibreOffice 将 Office 文档转为 PDF（本地试验预览）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LibreOfficePdfConverter {

    private final LibreOfficePreviewProperties properties;

    public boolean isAvailable() {
        if (!properties.isEnabled()) {
            return false;
        }
        String exe = properties.getExecutable();
        if (StringUtils.isBlank(exe)) {
            return false;
        }
        return Files.isRegularFile(Path.of(exe));
    }

    /**
     * 将源文件转为 PDF，返回生成的 PDF 路径（位于 outDir 下）。
     */
    public Path convertToPdf(Path sourceFile, Path outDir) {
        if (!isAvailable()) {
            throw new ServiceException("LibreOffice 预览未启用或未找到 soffice");
        }
        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new ServiceException("待转换文件不存在");
        }
        try {
            Files.createDirectories(outDir);
            Path userProfile = outDir.resolve("lo-profile");
            Files.createDirectories(userProfile);
            String userInstallation = userProfile.toAbsolutePath().toUri().toString();

            List<String> cmd = new ArrayList<>();
            cmd.add(properties.getExecutable());
            cmd.add("--headless");
            cmd.add("--nologo");
            cmd.add("--nolockcheck");
            cmd.add("--nodefault");
            cmd.add("--norestore");
            cmd.add("-env:UserInstallation=" + userInstallation);
            cmd.add("--convert-to");
            cmd.add("pdf");
            cmd.add("--outdir");
            cmd.add(outDir.toAbsolutePath().toString());
            cmd.add(sourceFile.toAbsolutePath().toString());

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            pb.directory(outDir.toFile());
            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes());
            long timeout = Math.max(30, properties.getTimeoutSeconds());
            boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ServiceException("LibreOffice 转换超时（>" + timeout + "s）");
            }
            if (process.exitValue() != 0) {
                log.warn("LibreOffice convert exit={} output={}", process.exitValue(), abbreviate(output));
                throw new ServiceException("LibreOffice 转换失败，exit=" + process.exitValue());
            }

            String baseName = stripExtension(sourceFile.getFileName().toString());
            Path pdf = outDir.resolve(baseName + ".pdf");
            if (!Files.isRegularFile(pdf)) {
                // 偶发文件名大小写/多段后缀差异：扫描 outDir 下最新 pdf
                pdf = Files.list(outDir)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".pdf"))
                    .findFirst()
                    .orElseThrow(() -> new ServiceException("LibreOffice 未生成 PDF 文件"));
            }
            log.info("LibreOffice convert ok source={} pdf={} tookHint={}",
                sourceFile.getFileName(), pdf.getFileName(), Duration.ofSeconds(timeout));
            return pdf;
        } catch (ServiceException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ServiceException("LibreOffice 转换被中断");
        } catch (IOException ex) {
            throw new ServiceException("LibreOffice 转换失败: " + ex.getMessage());
        }
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String abbreviate(String raw) {
        if (raw == null) {
            return "";
        }
        String t = raw.trim().replaceAll("\\s+", " ");
        return t.length() > 500 ? t.substring(0, 500) + "..." : t;
    }

}
