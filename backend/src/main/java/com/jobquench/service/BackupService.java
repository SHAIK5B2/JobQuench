package com.jobquench.service;

import com.jobquench.dto.AdminDtos.BackupInfo;
import com.jobquench.dto.FileDownload;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Database backups using the MySQL command-line tools (mysqldump / mysql), which must be installed and on the PATH
 * (or configured through MYSQLDUMP_PATH / MYSQL_PATH). The database password is passed through the MYSQL_PWD
 * environment variable of the child process so it never appears in a command line.
 */
@Service
public class BackupService {
    private static final Pattern NAME = Pattern.compile("^jobquench_backup_\\d{8}_\\d{6}\\.sql$");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final Path dir;
    private final String dumpCmd;
    private final String mysqlCmd;
    private final String host;
    private final String port;
    private final String database;
    private final String username;
    private final String password;
    private final AuditService audit;

    public BackupService(@Value("${app.backup.dir}") String dir, @Value("${app.backup.mysqldump}") String dumpCmd,
                         @Value("${app.backup.mysql}") String mysqlCmd, @Value("${spring.datasource.url}") String url,
                         @Value("${spring.datasource.username}") String username, @Value("${spring.datasource.password:}") String password,
                         AuditService audit) {
        this.dir = Paths.get(dir).toAbsolutePath().normalize();
        this.dumpCmd = dumpCmd;
        this.mysqlCmd = mysqlCmd;
        this.username = username;
        this.password = password;
        this.audit = audit;
        String h = "localhost", p = "3306", db = "jobquench_app";
        if (url.startsWith("jdbc:mysql:")) {
            URI uri = URI.create(url.substring(5));
            if (uri.getHost() != null) h = uri.getHost();
            if (uri.getPort() > 0) p = String.valueOf(uri.getPort());
            if (uri.getPath() != null && uri.getPath().length() > 1) db = uri.getPath().substring(1);
        }
        this.host = h;
        this.port = p;
        this.database = db;
    }

    public BackupInfo create() {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new BadRequestException("Cannot create the backup directory: " + e.getMessage());
        }
        String name = "jobquench_backup_" + LocalDateTime.now().format(FMT) + ".sql";
        Path target = dir.resolve(name);
        List<String> cmd = List.of(dumpCmd, "-h", host, "-P", port, "-u", username, "--single-transaction", "--routines",
                "--default-character-set=utf8mb4", "--result-file=" + target, database);
        run(cmd, null, "Backup failed");
        if (!Files.exists(target)) throw new BadRequestException("Backup failed: no file was produced");
        audit.log("BACKUP_CREATED", "Backup", null, name);
        return info(target);
    }

    public List<BackupInfo> list() {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.list(dir)) {
            List<BackupInfo> out = new ArrayList<>();
            s.filter(p -> NAME.matcher(p.getFileName().toString()).matches()).forEach(p -> out.add(info(p)));
            out.sort(Comparator.comparing(BackupInfo::name).reversed());
            return out;
        } catch (IOException e) {
            throw new BadRequestException("Cannot read the backup directory: " + e.getMessage());
        }
    }

    public FileDownload download(String name) {
        Path p = resolve(name);
        return new FileDownload(new FileSystemResource(p), name, "application/sql");
    }

    public void restore(String name) {
        Path p = resolve(name);
        run(List.of(mysqlCmd, "-h", host, "-P", port, "-u", username, "--default-character-set=utf8mb4", database), p, "Restore failed");
        audit.log("BACKUP_RESTORED", "Backup", null, name);
    }

    public void delete(String name) {
        Path p = resolve(name);
        try {
            Files.delete(p);
        } catch (IOException e) {
            throw new BadRequestException("Could not delete the backup: " + e.getMessage());
        }
        audit.log("BACKUP_DELETED", "Backup", null, name);
    }

    private Path resolve(String name) {
        if (name == null || !NAME.matcher(name).matches()) throw new BadRequestException("Invalid backup name");
        Path p = dir.resolve(name).normalize();
        if (!p.startsWith(dir) || !Files.isRegularFile(p)) throw new ResourceNotFoundException("Backup not found");
        return p;
    }

    private BackupInfo info(Path p) {
        try {
            return new BackupInfo(p.getFileName().toString(), Files.size(p),
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(Files.getLastModifiedTime(p).toMillis()), ZoneId.systemDefault()));
        } catch (IOException e) {
            throw new BadRequestException("Cannot read backup: " + e.getMessage());
        }
    }

    private void run(List<String> cmd, Path stdin, String failure) {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.environment().put("MYSQL_PWD", password == null ? "" : password);
        pb.redirectErrorStream(true);
        if (stdin != null) pb.redirectInput(stdin.toFile());
        try {
            Process proc = pb.start();
            String output = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!proc.waitFor(10, TimeUnit.MINUTES)) {
                proc.destroyForcibly();
                throw new BadRequestException(failure + ": the operation timed out");
            }
            if (proc.exitValue() != 0) throw new BadRequestException(failure + ": " + output.trim());
        } catch (IOException e) {
            throw new BadRequestException(failure + ": could not run '" + cmd.get(0) + "'. Install the MySQL client tools or set MYSQLDUMP_PATH / MYSQL_PATH. (" + e.getMessage() + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BadRequestException(failure + ": interrupted");
        }
    }
}
