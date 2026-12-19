package com.jobquench.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UploadLocationsTest {
    @TempDir
    Path tmp;

    private static Path norm(Path p) {
        return p.toAbsolutePath().normalize();
    }

    @Test
    void checksWhereTheOldDefaultPointedFromTheFolderTheServerStartedIn() {
        Path started = tmp.resolve("project/backend");
        List<Path> found = UploadLocations.legacyLocations(norm(tmp.resolve("data")), null, true, started, null);
        assertEquals(List.of(norm(tmp.resolve("project/uploads")), norm(tmp.resolve("project/backend/uploads"))), found);
    }

    @Test
    void findsTheProjectFromItsClassesEvenWhenTheServerStartedElsewhere() {
        Path classes = tmp.resolve("proj/backend/target/classes");
        Path elsewhere = tmp.resolve("somewhere/else");
        List<Path> found = UploadLocations.legacyLocations(norm(tmp.resolve("data")), null, true, elsewhere, classes.toUri().toString());
        assertTrue(found.contains(norm(tmp.resolve("proj/uploads"))));
        assertTrue(found.contains(norm(tmp.resolve("proj/backend/uploads"))));
    }

    @Test
    void understandsPlainAndSpringBootJarLocations() {
        Path jar = tmp.resolve("proj/backend/target/jobquench-backend-1.0.0.jar");
        String plain = "jar:" + jar.toUri() + "!/";
        String boot = "jar:nested:" + jar.toUri().getRawPath() + "/!BOOT-INF/classes/!/";
        assertEquals(norm(jar), UploadLocations.toPath(plain));
        assertEquals(norm(jar), UploadLocations.toPath(boot));
        assertEquals(norm(tmp.resolve("proj/backend")), UploadLocations.moduleFolder(boot));
    }

    @Test
    void usesTheFoldersTheUserListsAndNeverTheUploadDirectoryItself() {
        Path data = norm(tmp.resolve("data"));
        String listed = "\"" + tmp.resolve("old copy/uploads") + "\" ; " + data + "\n" + tmp.resolve("other");
        List<Path> found = UploadLocations.legacyLocations(data, listed, false, null, null);
        assertEquals(List.of(norm(tmp.resolve("old copy/uploads")), norm(tmp.resolve("other"))), found);
    }

    @Test
    void guessingCanBeTurnedOff() {
        Path started = tmp.resolve("project/backend");
        List<Path> found = UploadLocations.legacyLocations(norm(tmp.resolve("data")), null, false, started, "file:///x/target/classes");
        assertTrue(found.isEmpty());
    }

    @Test
    void ignoresCodeLocationsItCannotUse() {
        Path data = norm(tmp.resolve("data"));
        assertTrue(UploadLocations.legacyLocations(data, "", true, null, "http://example.com/app.jar").isEmpty());
        assertTrue(UploadLocations.legacyLocations(data, "", true, null, "not a url at all").isEmpty());
    }
}
