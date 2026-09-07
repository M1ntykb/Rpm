package org.dromara.rpm.service.support.applyform;

import java.nio.file.Path;

/**
 * 申报表样表路径：Windows 认 {@code TEMP}；Linux/CI 回落到 {@code java.io.tmpdir}，避免 {@code Path.of(null, ...)}。
 */
final class RpmApplyFormTestPaths {

    private RpmApplyFormTestPaths() {
    }

    static Path tempDir() {
        String dir = System.getenv("TEMP");
        if (dir == null || dir.isBlank()) {
            dir = System.getenv("TMP");
        }
        if (dir == null || dir.isBlank()) {
            dir = System.getProperty("java.io.tmpdir");
        }
        return Path.of(dir);
    }

    static Path tempFile(String name) {
        return tempDir().resolve(name);
    }
}
