package com.colectiva.api.controllers.system;

import com.colectiva.api.services.system.BackupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/backups")
public class BackupController {

    private final BackupService backupService;
    private final Path backupStorage;

    @Autowired
    public BackupController(BackupService backupService, @Value("${BACKUP_DIR}") String backupDir) {
        this.backupService = backupService;
        this.backupStorage = Path.of(backupDir);
    }

    @PostMapping("/export")
    @PreAuthorize("hasAuthority('Backup.Start')")
    public ResponseEntity<Map<String, String>> triggerBackup() {
        backupService.generateBackup();
        return ResponseEntity.accepted().body(Map.of("message", "Exportación iniciada en segundo plano"));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('Backup.Manage')")
    public ResponseEntity<List<BackupInfo>> listBackups() throws IOException {
        if (!Files.isDirectory(backupStorage)) {
            return ResponseEntity.ok(List.of());
        }
        try (Stream<Path> stream = Files.list(backupStorage)) {
            List<BackupInfo> files = stream
                    .filter(file -> !Files.isDirectory(file))
                    .map(file -> {
                        try {
                            return new BackupInfo(
                                    file.getFileName().toString(),
                                    Files.size(file),
                                    Files.getLastModifiedTime(file).toInstant()
                            );
                        } catch (IOException e) {
                            throw new RuntimeException("Error leyendo atributos del archivo", e);
                        }
                    })
                    .sorted(Comparator.comparing(BackupInfo::lastModified).reversed()) // Orden descendente
                    .toList();

            return ResponseEntity.ok(files);
        }
    }

    @GetMapping("/download/{filename}")
    @PreAuthorize("hasAuthority('Backup.Download')")
    public ResponseEntity<Resource> downloadBackup(@PathVariable String filename) throws IOException {
        Path root = backupStorage.toAbsolutePath().normalize();
        Path file = root.resolve(filename).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        if (!file.toRealPath().startsWith(root.toRealPath())) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new UrlResource(file.toUri());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}