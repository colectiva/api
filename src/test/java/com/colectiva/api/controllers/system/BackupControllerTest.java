package com.colectiva.api.controllers.system;

import com.colectiva.api.services.system.BackupService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BackupControllerTest {
    @TempDir
    Path temp;

    @Test
    void downloadsOnlyRegularFilesInsideBackupDirectory() throws Exception {
        Path root = Files.createDirectory(temp.resolve("backups"));
        Files.writeString(root.resolve("backup.dump"), "backup");
        Files.writeString(temp.resolve("outside.dump"), "outside");
        BackupController controller = new BackupController(mock(BackupService.class), root.toString());

        assertEquals(HttpStatus.OK, controller.downloadBackup("backup.dump").getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.downloadBackup("missing.dump").getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.downloadBackup("../outside.dump").getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.downloadBackup(".").getStatusCode());
        assertEquals("backup.dump", controller.listBackups().getBody().getFirst().filename());
    }

    @Test
    void triggeringBackupDelegatesToService() {
        BackupService service = mock(BackupService.class);
        assertEquals(HttpStatus.ACCEPTED, new BackupController(service, temp.toString()).triggerBackup().getStatusCode());
        verify(service).generateBackup();
    }

    @Test
    void refusesSymlinksOutsideBackupDirectory() throws Exception {
        Path root = Files.createDirectory(temp.resolve("backups"));
        Path outside = Files.writeString(temp.resolve("outside.dump"), "outside");
        try {
            Files.createSymbolicLink(root.resolve("link.dump"), outside);
        } catch (UnsupportedOperationException | java.io.IOException | SecurityException e) {
            Assumptions.abort("Symbolic links unavailable: " + e.getMessage());
        }
        BackupController controller = new BackupController(mock(BackupService.class), root.toString());
        assertEquals(HttpStatus.NOT_FOUND, controller.downloadBackup("link.dump").getStatusCode());
    }

    @Test
    void missingBackupDirectoryListsNothing() throws Exception {
        BackupController controller = new BackupController(mock(BackupService.class), temp.resolve("none").toString());
        assertEquals(java.util.List.of(), controller.listBackups().getBody());
    }
}
