package com.colectiva.api.controllers.system;

import java.time.Instant;

public record BackupInfo(String filename, long sizeBytes, Instant lastModified) {}
