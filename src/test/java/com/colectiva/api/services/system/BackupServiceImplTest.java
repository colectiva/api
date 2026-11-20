package com.colectiva.api.services.system;

import com.colectiva.api.services.system.impl.BackupServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BackupServiceImplTest {
    @Test
    void consumesNeo4jResultUsingMockedProcessAndDriver() throws Exception {
        Driver driver = mock(Driver.class);
        Session session = mock(Session.class);
        Result result = mock(Result.class);
        Process process = mock(Process.class);
        when(driver.session()).thenReturn(session);
        when(session.run(anyString(), anyMap())).thenReturn(result);
        when(process.waitFor()).thenReturn(0);
        BackupServiceImpl service = new BackupServiceImpl(driver);
        ReflectionTestUtils.setField(service, "BACKUP_DIR", "test-dir");
        ReflectionTestUtils.setField(service, "DB_PASS", "test-password");
        ReflectionTestUtils.setField(service, "DB_USER", "test-user");
        ReflectionTestUtils.setField(service, "DB_DATABASE", "test-db");

        try (MockedConstruction<ProcessBuilder> builders = mockConstruction(ProcessBuilder.class,
                (builder, context) -> {
                    when(builder.environment()).thenReturn(new HashMap<>());
                    when(builder.start()).thenReturn(process);
                })) {
            service.generateBackup();
            verify(builders.constructed().getFirst()).start();
            verify(result).consume();
            verify(session).close();
        }
    }
}
