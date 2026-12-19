package com.jobquench.service;

import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.util.UploadLocations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.CodeSource;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Private file storage on disk. Files are stored under random names outside any public web path and are only
 * served through authorised controller endpoints.
 *
 * <p>The database keeps only the relative name ({@code resumes/8/uuid.pdf}); the folder it is relative to is
 * {@code app.upload.dir}. That folder must not change between runs, so it defaults to a fixed place in the user's home
 * folder instead of a path relative to wherever the server happened to be started. If a file is not in the upload
 * directory, the folders an earlier version may have used are checked, and a file found there is copied across.
 */
@Service
public class FileStorageService {
    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    public static final String MISSING_FILE = "This file is missing on the server. Please upload it again.";

    public static final Set<String> PDF_ONLY = Set.of("pdf");
    public static final Set<String> DOCUMENTS = Set.of("pdf", "png", "jpg", "jpeg");
    public static final Set<String> IMAGES = Set.of("png", "jpg", "jpeg");

    private final Path root;
    private final List<Path> legacyRoots;
    private final long maxSize;

    public FileStorageService(@Value("${app.upload.dir}") String dir,
                              @Value("${app.upload.max-size-bytes}") long maxSize,
                              @Value("${app.upload.legacy-dirs:}") String legacyDirs,
                              @Value("${app.upload.search-legacy-locations:true}") boolean searchLegacyLocations) {
        Path configured = Paths.get(dir);
        this.root = configured.toAbsolutePath().normalize();
        this.maxSize = maxSize;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory " + root, e);
        }
        this.legacyRoots = UploadLocations.legacyLocations(root, legacyDirs, searchLegacyLocations,
                Paths.get("").toAbsolutePath(), codeLocation());

        log.info("Uploaded files are stored in {}", root);
        if (!configured.isAbsolute()) {
            log.warn("app.upload.dir ({}) is a relative path, so it depends on the folder the server is started from. "
                    + "Set UPLOAD_DIR to an absolute path to keep uploaded files across restarts.", dir);
        }
        List<Path> present = legacyRoots.stream().filter(Files::isDirectory).toList();
        if (!present.isEmpty()) {
            log.info("Older upload folders found: {}. A file missing from the upload directory is copied from there when it is opened.", present);
        }
    }

    public Path getRoot() { return root; }

    /** Validates and stores a file. Returns the relative stored name (subDir/uuid.ext). */
    public String store(MultipartFile file, String subDir, Set<String> allowedExtensions) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please choose a file to upload");
        if (file.getSize() > maxSize) {
            throw new BadRequestException("File is too large. Maximum allowed size is " + (maxSize / (1024 * 1024)) + " MB");
        }
        String ext = extensionOf(file.getOriginalFilename());
        if (!allowedExtensions.contains(ext)) {
            throw new BadRequestException("Unsupported file type. Allowed: " + String.join(", ", allowedExtensions));
        }
        validateSignature(file, ext);
        String stored = subDir + "/" + UUID.randomUUID() + "." + ext;
        Path target = inside(root, stored);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not store file", e);
        }
        return stored;
    }

    /** True if the file is in the upload directory or in one of the older folders. */
    public boolean exists(String storedName) {
        try {
            return locate(storedName) != null;
        } catch (BadRequestException e) {
            return false;
        }
    }

    public Resource load(String storedName) {
        Path found = locate(storedName);
        if (found == null) {
            log.warn("File '{}' was not found in the upload directory {} or in the older folders checked ({}).", storedName, root, legacyRoots);
            throw new ResourceNotFoundException(MISSING_FILE);
        }
        if (!found.startsWith(root)) found = copyIntoUploadDir(storedName, found);
        try {
            Resource resource = new UrlResource(found.toUri());
            if (!resource.exists() || !resource.isReadable()) throw new ResourceNotFoundException(MISSING_FILE);
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException(MISSING_FILE);
        }
    }

    public void delete(String storedName) {
        try {
            Files.deleteIfExists(inside(root, storedName));
        } catch (IOException ignored) {
            // best effort
        }
    }

    public static String contentTypeFor(String filename) {
        String ext = extensionOf(filename);
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            default -> "application/octet-stream";
        };
    }

    public static String sanitizeName(String original) {
        if (original == null || original.isBlank()) return "file";
        String name = original.replace("\\", "/");
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private static String extensionOf(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    /** The stored file's place on disk: the upload directory first, then the older folders. Null if it is nowhere. */
    private Path locate(String storedName) {
        if (storedName == null || storedName.isBlank()) return null;
        Path current = inside(root, storedName);
        if (Files.isRegularFile(current)) return current;
        for (Path older : legacyRoots) {
            Path candidate = inside(older, storedName);
            if (Files.isRegularFile(candidate)) return candidate;
        }
        return null;
    }

    /** Copies a file found in an older folder into the upload directory, so the next request finds it straight away. */
    private Path copyIntoUploadDir(String storedName, Path found) {
        Path target = inside(root, storedName);
        Path temp = null;
        try {
            Files.createDirectories(target.getParent());
            temp = Files.createTempFile(target.getParent(), "restore-", ".tmp");
            Files.copy(found, temp, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            log.info("Copied {} from {} into the upload directory.", storedName, found);
            return target;
        } catch (IOException e) {
            log.warn("Could not copy {} into {} ({}). Serving it from where it was found.", found, root, e.toString());
            return found;
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // best effort
                }
            }
        }
    }

    private static Path inside(Path base, String stored) {
        Path p = base.resolve(stored).normalize();
        if (!p.startsWith(base)) throw new BadRequestException("Invalid file path");
        return p;
    }

    private static String codeLocation() {
        try {
            CodeSource source = FileStorageService.class.getProtectionDomain().getCodeSource();
            return source == null || source.getLocation() == null ? null : source.getLocation().toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void validateSignature(MultipartFile file, String ext) {
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(8);
            boolean ok = switch (ext) {
                case "pdf" -> head.length >= 4 && head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F';
                case "png" -> head.length >= 4 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G';
                case "jpg", "jpeg" -> head.length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8;
                default -> false;
            };
            if (!ok) throw new BadRequestException("File content does not match its extension (." + ext + ")");
        } catch (IOException e) {
            throw new BadRequestException("Could not read the uploaded file");
        }
    }
}
