package org.dromara.web.security;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

@Tag("dev")
class ProdDemoMappingExclusionTest {

    private static final Pattern DEMO_MAPPING = Pattern.compile(
        "@(?:RequestMapping|GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping)"
            + "\\s*\\(\\s*(?:value\\s*=\\s*)?\"/demo");

    @Test
    void productionSourcesMustNotMapDemoPaths() throws IOException {
        Path backendRoot = resolveBackendRoot();
        List<Path> hits = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(backendRoot)) {
            stream.filter(path -> path.toString().endsWith(".java"))
                .filter(path -> !containsPart(path, "ruoyi-demo"))
                .filter(path -> !containsPart(path, "target"))
                .filter(path -> containsPart(path, "src") && containsPart(path, "main"))
                .forEach(path -> {
                    try {
                        String text = Files.readString(path);
                        if (DEMO_MAPPING.matcher(text).find() || text.contains("package org.dromara.demo")) {
                            hits.add(backendRoot.relativize(path));
                        }
                    } catch (IOException e) {
                        fail("无法读取 " + path + ": " + e.getMessage());
                    }
                });
        }
        assertTrue(hits.isEmpty(), () -> "非 demo 模块不得暴露 /demo 或 org.dromara.demo: " + hits);
    }

    @Test
    void demoModuleStillOwnsDemoMappings() {
        Path demoController = resolveBackendRoot()
            .resolve("ruoyi-modules/ruoyi-demo/src/main/java/org/dromara/demo/controller/TestDemoController.java");
        assertTrue(Files.isRegularFile(demoController), "应能定位 ruoyi-demo 示例控制器，避免门禁误扫空树");
    }

    private static Path resolveBackendRoot() {
        Path cwd = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        List<Path> candidates = List.of(
            cwd,
            cwd.getParent() == null ? cwd : cwd.getParent(),
            cwd.resolve("backend"),
            cwd.resolve("..").normalize()
        );
        for (Path candidate : candidates) {
            if (candidate != null
                && Files.isDirectory(candidate.resolve("ruoyi-admin"))
                && Files.isDirectory(candidate.resolve("ruoyi-modules"))) {
                return candidate;
            }
        }
        fail("无法从 " + cwd + " 定位 backend 根目录");
        return cwd;
    }

    private static boolean containsPart(Path path, String part) {
        for (Path current : path) {
            if (part.equals(current.toString())) {
                return true;
            }
        }
        return false;
    }
}
