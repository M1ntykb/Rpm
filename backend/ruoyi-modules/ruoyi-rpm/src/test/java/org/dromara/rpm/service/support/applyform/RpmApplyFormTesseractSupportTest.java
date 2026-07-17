package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormTesseractSupportTest {

    @TempDir
    Path tempDir;

    @Test
    void resolveDatapathUsesExplicitPath() throws Exception {
        Path tessdata = tempDir.resolve("tessdata");
        Files.createDirectories(tessdata);
        String resolved = RpmApplyFormTesseractSupport.resolveDatapath(tessdata.toString());
        assertEquals(tessdata.toAbsolutePath().normalize().toString().replace('\\', '/'), resolved);
    }

    @Test
    void resolveDatapathReturnsNullWhenMissing() {
        assertNull(RpmApplyFormTesseractSupport.resolveDatapath("/path/does/not/exist/tessdata"));
    }

    @Test
    void missingLanguageFilesDetectsGaps() throws Exception {
        Path tessdata = tempDir.resolve("tessdata");
        Files.createDirectories(tessdata);
        Files.createFile(tessdata.resolve("eng.traineddata"));
        List<String> missing = RpmApplyFormTesseractSupport.missingLanguageFiles(
            tessdata.toString(), "chi_sim+eng");
        assertEquals(List.of("chi_sim.traineddata"), missing);
    }

    @Test
    void missingLanguageFilesEmptyWhenAllPresent() throws Exception {
        Path tessdata = tempDir.resolve("tessdata");
        Files.createDirectories(tessdata);
        Files.createFile(tessdata.resolve("eng.traineddata"));
        Files.createFile(tessdata.resolve("chi_sim.traineddata"));
        List<String> missing = RpmApplyFormTesseractSupport.missingLanguageFiles(
            tessdata.toString(), "chi_sim+eng");
        assertTrue(missing.isEmpty());
    }

    @Test
    void splitLanguagesParsesPlusSeparated() {
        List<String> langs = RpmApplyFormTesseractSupport.splitLanguages("chi_sim+eng");
        assertEquals(List.of("chi_sim", "eng"), langs);
    }
}
