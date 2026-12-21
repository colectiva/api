package com.colectiva.api.services.system;

import com.colectiva.api.services.system.impl.BackupServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedConstruction;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.neo4j.driver.Value;
import org.neo4j.driver.exceptions.ServiceUnavailableException;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BackupServiceImplTest {
    @TempDir
    Path temp;

    @Test
    void streamsNeo4jExportIntoBackupDirectoryOfTheApiHost() throws Exception {
        Driver driver = mock(Driver.class);
        Session session = mock(Session.class);
        Result result = mock(Result.class);
        Record first = row("<graphml>");
        Record second = row("</graphml>");
        when(driver.session()).thenReturn(session);
        when(session.run(anyString())).thenReturn(result);
        when(result.hasNext()).thenReturn(true, true, false);
        when(result.next()).thenReturn(first, second);
        Path dir = temp.resolve("backups");
        BackupServiceImpl service = service(driver, dir);

        try (MockedConstruction<ProcessBuilder> builders = processBuilders(0)) {
            service.generateBackup();
            ProcessBuilder builder = builders.constructed().getFirst();
            verify(builder).start();
        }
        verify(session).run(contains("stream: true"));
        verify(session).close();
        List<Path> graphml;
        try (Stream<Path> files = Files.list(dir)) {
            graphml = files.filter(p -> p.getFileName().toString().endsWith(".graphml")).toList();
        }
        assertEquals(1, graphml.size());
        assertEquals("<graphml></graphml>", Files.readString(graphml.getFirst()));
    }

    @Test
    void failedNeo4jExportLeavesNoPartialFile() throws Exception {
        Driver driver = mock(Driver.class);
        Session session = mock(Session.class);
        when(driver.session()).thenReturn(session);
        when(session.run(anyString())).thenThrow(new ServiceUnavailableException("down"));
        Path dir = temp.resolve("backups");

        try (MockedConstruction<ProcessBuilder> ignored = processBuilders(1)) {
            assertDoesNotThrow(() -> service(driver, dir).generateBackup());
        }
        try (Stream<Path> files = Files.list(dir)) {
            assertTrue(files.noneMatch(p -> p.getFileName().toString().endsWith(".graphml")));
        }
    }

    private static BackupServiceImpl service(Driver driver, Path dir) {
        BackupServiceImpl service = new BackupServiceImpl(driver);
        ReflectionTestUtils.setField(service, "BACKUP_DIR", dir.toString());
        ReflectionTestUtils.setField(service, "DB_PASS", "test-password");
        ReflectionTestUtils.setField(service, "DB_USER", "test-user");
        ReflectionTestUtils.setField(service, "DB_DATABASE", "test-db");
        return service;
    }

    private static MockedConstruction<ProcessBuilder> processBuilders(int exitCode) throws Exception {
        Process process = mock(Process.class);
        when(process.waitFor()).thenReturn(exitCode);
        when(process.getInputStream()).thenReturn(new ByteArrayInputStream("pg_dump output".getBytes()));
        return mockConstruction(ProcessBuilder.class, (builder, context) -> {
            when(builder.environment()).thenReturn(new HashMap<>());
            when(builder.start()).thenReturn(process);
        });
    }

    private static Record row(String data) {
        Record record = mock(Record.class);
        Value value = mock(Value.class);
        when(value.isNull()).thenReturn(false);
        when(value.asString()).thenReturn(data);
        when(record.get("data")).thenReturn(value);
        return record;
    }
}
