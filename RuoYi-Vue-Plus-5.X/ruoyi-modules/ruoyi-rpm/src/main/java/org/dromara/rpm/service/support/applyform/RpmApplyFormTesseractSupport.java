package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Tesseract tessdata 路径解析与语言包校验。
 */
final class RpmApplyFormTesseractSupport {

    private static final String AUTO = "auto";

    private RpmApplyFormTesseractSupport() {
    }

    static String resolveDatapath(String configured) {
        if (StringUtils.isNotBlank(configured) && !AUTO.equalsIgnoreCase(configured.trim())) {
            String resolved = normalizeExistingDir(configured.trim());
            if (resolved != null) {
                return resolved;
            }
        }
        String fromEnv = System.getenv("TESSDATA_PREFIX");
        if (StringUtils.isNotBlank(fromEnv)) {
            String resolved = normalizeExistingDir(fromEnv.trim());
            if (resolved != null) {
                return resolved;
            }
        }
        for (String candidate : defaultCandidates()) {
            String resolved = normalizeExistingDir(candidate);
            if (resolved != null) {
                return resolved;
            }
        }
        return null;
    }

    static List<String> missingLanguageFiles(String datapath, String languageSpec) {
        List<String> missing = new ArrayList<>();
        if (StringUtils.isBlank(datapath)) {
            missing.add("(tessdata path unresolved)");
            return missing;
        }
        Path base = Paths.get(datapath);
        for (String lang : splitLanguages(languageSpec)) {
            Path trained = base.resolve(lang + ".traineddata");
            if (!Files.isRegularFile(trained)) {
                missing.add(lang + ".traineddata");
            }
        }
        return missing;
    }

    static List<String> splitLanguages(String languageSpec) {
        Set<String> langs = new LinkedHashSet<>();
        if (StringUtils.isBlank(languageSpec)) {
            langs.add("chi_sim");
            langs.add("eng");
            return new ArrayList<>(langs);
        }
        for (String part : languageSpec.split("\\+")) {
            String lang = part.trim();
            if (!lang.isEmpty()) {
                langs.add(lang);
            }
        }
        return new ArrayList<>(langs);
    }

    private static List<String> defaultCandidates() {
        List<String> list = new ArrayList<>();
        list.add(projectScriptTessdata());
        if (isWindows()) {
            list.add("C:/Program Files/Tesseract-OCR/tessdata");
            list.add("C:/Program Files (x86)/Tesseract-OCR/tessdata");
            String localApp = System.getenv("LOCALAPPDATA");
            if (StringUtils.isNotBlank(localApp)) {
                list.add(localApp.replace('\\', '/') + "/Programs/Tesseract-OCR/tessdata");
            }
        } else {
            list.add("/usr/share/tesseract-ocr/4.00/tessdata");
            list.add("/usr/share/tesseract-ocr/5/tessdata");
            list.add("/usr/share/tessdata");
        }
        return list;
    }

    private static String projectScriptTessdata() {
        Path cwd = Paths.get("").toAbsolutePath();
        for (Path p = cwd; p != null; p = p.getParent()) {
            Path candidate = p.resolve("script").resolve("tessdata");
            if (Files.isDirectory(candidate)) {
                return candidate.toString().replace('\\', '/');
            }
        }
        return cwd.resolve("script").resolve("tessdata").toString().replace('\\', '/');
    }

    private static String normalizeExistingDir(String path) {
        try {
            Path dir = Paths.get(path).toAbsolutePath().normalize();
            if (Files.isDirectory(dir)) {
                return dir.toString().replace('\\', '/');
            }
        } catch (Exception ignored) {
            // invalid path
        }
        return null;
    }

    private static boolean isWindows() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.contains("win");
    }
}
