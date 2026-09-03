package com.colectiva.api.services.system.impl;

import com.colectiva.api.services.system.BackupService;
import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class BackupServiceImpl implements BackupService {

    @Value("${BACKUP_DIR}")
    private String BACKUP_DIR;
    @Value("${DB_PASS}")
    private String DB_PASS;
    @Value("${DB_USER}")
    private String DB_USER;
    @Value("${DB_DATABASE}")
    private String DB_DATABASE;

    private final Driver neo4jDriver;

    @Autowired
    public BackupServiceImpl(Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    @Async
    public void generateBackup() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        try {
            ProcessBuilder pbPg = new ProcessBuilder(
                    "pg_dump", "-U", DB_USER, "-d", DB_DATABASE, "-F", "c", "-f", BACKUP_DIR + "pg_" + timestamp + ".dump"
            );
            pbPg.environment().put("PGPASSWORD", DB_PASS);
            pbPg.start().waitFor();
            /* ProcessBuilder pbNeo = new ProcessBuilder(
                    "neo4j-admin", "database", "dump", "neo4j", "--to-path=" + BACKUP_DIR, "--overwrite-destination=true"
            );
            pbNeo.start().waitFor(); //*/

            String neo4jFilePath = BACKUP_DIR + "neo4j_" + timestamp + ".graphml";
            try (var session = neo4jDriver.session()) {
                session.run("CALL apoc.export.graphml.all($file, {})", Map.of("file", neo4jFilePath));
            }

        } catch (Exception e) {
            // Log de error
        }
    }
}