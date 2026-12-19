package com.jobquench.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Works out which folders an earlier run of the application may have saved uploaded files in.
 *
 * <p>Earlier versions saved files under {@code ../uploads}, a path that is relative to the folder the server was started
 * from. Starting the server from another folder, from an IDE, or from a freshly unzipped copy of the project then looked
 * in a different (empty) folder while the database still listed the files, which showed up as "file not found".
 *
 * <p>This class only lists candidate folders. It does not read, write or delete anything in them.
 */
public final class UploadLocations {
    private UploadLocations() { }

    /**
     * @param uploadDir    the folder files are saved in now (absolute and normalised); it is never part of the result
     * @param configured   folders named by the user, separated by {@code ;} or line breaks (may be null)
     * @param guess        also try the places earlier versions used
     * @param workingDir   the folder the server was started from (may be null)
     * @param codeLocation where the application's classes or jar are, as a URL string (may be null)
     * @return absolute, normalised folders without duplicates, the user's own list first
     */
    public static List<Path> legacyLocations(Path uploadDir, String configured, boolean guess, Path workingDir, String codeLocation) {
        Set<Path> out = new LinkedHashSet<>();
        for (String part : split(configured)) add(out, part);
        if (guess) {
            if (workingDir != null) {
                add(out, workingDir.resolve("..").resolve("uploads"));
                add(out, workingDir.resolve("uploads"));
            }
            Path module = moduleFolder(codeLocation);
            if (module != null) {
                add(out, module.resolve("..").resolve("uploads"));
                add(out, module.resolve("uploads"));
            }
        }
        out.remove(uploadDir);
        return List.copyOf(out);
    }

    /** Splits a user-written list on semicolons and line breaks and drops surrounding quotes. */
    static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        if (text == null) return parts;
        for (String raw : text.split("[;\\r\\n]+")) {
            String t = raw.trim();
            if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) t = t.substring(1, t.length() - 1).trim();
            if (!t.isEmpty()) parts.add(t);
        }
        return parts;
    }

    /**
     * The backend module folder: the one that holds the Maven {@code target} folder the classes or jar sit in. For
     * anything outside a build folder, the folder that holds the jar or classes.
     */
    static Path moduleFolder(String codeLocation) {
        Path p = toPath(codeLocation);
        if (p == null) return null;
        for (Path cur = p; cur != null; cur = cur.getParent()) {
            Path name = cur.getFileName();
            if (name != null && "target".equals(name.toString()) && cur.getParent() != null) return cur.getParent();
        }
        return Files.isDirectory(p) ? p : p.getParent();
    }

    /**
     * Turns a code-source URL into a path. Understands a classes folder ({@code file:/dir/target/classes/}), a plain jar
     * ({@code jar:file:/dir/app.jar!/}) and a Spring Boot executable jar ({@code jar:nested:/dir/app.jar/!BOOT-INF/classes/!/}).
     * Returns null for anything else.
     */
    static Path toPath(String codeLocation) {
        if (codeLocation == null || codeLocation.isBlank()) return null;
        try {
            String spec = codeLocation.trim();
            if (spec.startsWith("jar:")) {
                spec = spec.substring(4);
                int bang = spec.indexOf('!');
                if (bang >= 0) spec = spec.substring(0, bang);
                if (spec.startsWith("nested:")) spec = "file:" + spec.substring("nested:".length());
            }
            while (spec.endsWith("/") && spec.length() > "file:/".length()) spec = spec.substring(0, spec.length() - 1);
            URI uri;
            try {
                uri = new URI(spec);
            } catch (URISyntaxException e) {
                uri = new URI(spec.replace(" ", "%20")); // a folder name with spaces that was not encoded
            }
            if (!"file".equalsIgnoreCase(uri.getScheme())) return null;
            return Paths.get(uri).toAbsolutePath().normalize();
        } catch (Exception e) {
            return null;
        }
    }

    private static void add(Set<Path> out, String text) {
        try {
            add(out, Paths.get(text));
        } catch (InvalidPathException ignored) {
            // not a usable path: skip it
        }
    }

    private static void add(Set<Path> out, Path path) {
        out.add(path.toAbsolutePath().normalize());
    }
}
