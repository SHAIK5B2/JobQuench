package com.jobquench.service;

import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers the bug where resumes showed "file not found" after the server was restarted. */
class FileStorageServiceTest {
    private static final byte[] PDF = "%PDF-1.4 resume".getBytes(StandardCharsets.US_ASCII);

    @TempDir
    Path tmp;

    private static FileStorageService service(Path uploadDir, String legacyDirs) {
        return new FileStorageService(uploadDir.toString(), 5_242_880L, legacyDirs, false);
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "cv.pdf", "application/pdf", PDF);
    }

    @Test
    void aSavedFileIsStillThereAfterARestart() throws Exception {
        Path uploads = tmp.resolve("uploads");
        String stored = service(uploads, "").store(pdf(), "resumes/7", FileStorageService.PDF_ONLY);

        FileStorageService afterRestart = service(uploads, "");

        assertTrue(afterRestart.exists(stored));
        assertEquals(PDF.length, afterRestart.load(stored).contentLength());
    }

    @Test
    void aFileLeftInAnOlderFolderIsFoundAndCopiedIntoTheUploadDirectory() throws Exception {
        Path older = tmp.resolve("old/uploads");
        String stored = service(older, "").store(pdf(), "resumes/7", FileStorageService.PDF_ONLY);
        Path uploads = tmp.resolve("new/uploads");
        FileStorageService s = service(uploads, older.toString());
        assertFalse(Files.exists(uploads.resolve(stored)));

        assertTrue(s.exists(stored));
        assertEquals(PDF.length, s.load(stored).contentLength());

        assertTrue(Files.isRegularFile(uploads.resolve(stored)), "copied into the upload directory");
        assertTrue(Files.isRegularFile(older.resolve(stored)), "the older folder is left as it was");
    }

    @Test
    void aMissingFileGivesAClearMessage() {
        FileStorageService s = service(tmp.resolve("uploads"), "");

        assertFalse(s.exists("resumes/7/missing.pdf"));
        ResourceNotFoundException e = assertThrows(ResourceNotFoundException.class, () -> s.load("resumes/7/missing.pdf"));
        assertEquals(FileStorageService.MISSING_FILE, e.getMessage());
    }

    @Test
    void pathsOutsideTheUploadDirectoryAreRefused() {
        FileStorageService s = service(tmp.resolve("uploads"), "");

        assertFalse(s.exists("../secret.txt"));
        assertThrows(BadRequestException.class, () -> s.load("../secret.txt"));
    }

    @Test
    void newFilesAreAlwaysSavedInTheUploadDirectory() throws Exception {
        Path older = tmp.resolve("old");
        Files.createDirectories(older);
        Path uploads = tmp.resolve("new");
        FileStorageService s = service(uploads, older.toString());

        String stored = s.store(pdf(), "resumes/3", FileStorageService.PDF_ONLY);

        assertTrue(Files.isRegularFile(uploads.resolve(stored)));
        assertFalse(Files.exists(older.resolve(stored)));
    }
}
