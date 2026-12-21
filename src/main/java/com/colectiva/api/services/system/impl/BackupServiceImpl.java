package com.colectiva.api.services.system.impl;

import com.colectiva.api.services.system.BackupService;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.exceptions.Neo4jException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class BackupServiceImpl implements BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupServiceImpl.class);
    private static final String NEO4J_EXPORT =
            "CALL apoc.export.graphml.all(null, {stream: true}) YIELD data RETURN data";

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
        Path dir = Path.of(BACKUP_DIR);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            log.error("No se pudo crear la carpeta de backups {}", dir.toAbsolutePath(), e);
            return;
        }
        backupPostgres(dir.resolve("pg_" + timestamp + ".dump"));
        backupNeo4j(dir.resolve("neo4j_" + timestamp + ".graphml"));
    }

    private void backupPostgres(Path target) {
        try {
            ProcessBuilder pbPg = new ProcessBuilder(
                    "pg_dump", "-U", DB_USER, "-d", DB_DATABASE, "-F", "c", "-f", target.toString());
            pbPg.environment().put("PGPASSWORD", DB_PASS);
            pbPg.redirectErrorStream(true);
            Process process = pbPg.start();
            String output = readAll(process.getInputStream());
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.error("Falló el backup de PostgreSQL (pg_dump salió con código {}): {}", exitCode, output);
            } else {
                log.info("Backup de PostgreSQL guardado en {}", target);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Backup de PostgreSQL interrumpido", e);
        } catch (IOException e) {
            log.error("No se pudo ejecutar pg_dump para el backup de PostgreSQL", e);
        }
    }

    /** Exporta en modo stream y escribe el archivo en el host de la API (no en el servidor Neo4j). */
    private void backupNeo4j(Path target) {
        try (var session = neo4jDriver.session();
             BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            var result = session.run(NEO4J_EXPORT);
            while (result.hasNext()) {
                Record row = result.next();
                if (!row.get("data").isNull()) {
                    writer.write(row.get("data").asString());
                }
            }
            log.info("Backup de Neo4j guardado en {}", target);
        } catch (IOException | Neo4jException e) {
            log.error("Falló el backup de Neo4j", e);
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
                log.warn("No se pudo borrar el backup incompleto {}", target);
            }
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) return "";
        try (stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).trim();
        }
    }
}
