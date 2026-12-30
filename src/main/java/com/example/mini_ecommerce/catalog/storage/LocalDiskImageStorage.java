package com.example.mini_ecommerce.catalog.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

// Lưu trữ ảnh trên ổ đĩa local cho môi trường dev
@Slf4j
@Component
public class LocalDiskImageStorage implements ImageStorage {

    private final Path rootDir;

    public LocalDiskImageStorage(@Value("${app.media.local-dir:./data/uploads}") String localDir) {
        this.rootDir = Paths.get(localDir).toAbsolutePath().normalize();
    }

    @Override
    public void save(String storageKey, byte[] content) {
        Path target = resolveSafe(storageKey);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException ex) {
            throw new UncheckedIOException("Không thể lưu file ảnh: " + storageKey, ex);
        }
    }

    @Override
    public void delete(String storageKey) {
        Path target = resolveSafe(storageKey);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("Không thể xóa file ảnh {}: {}", storageKey, ex.getMessage());
        }
    }

    private Path resolveSafe(String storageKey) {
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new SecurityException("Phát hiện path traversal không hợp lệ: " + storageKey);
        }
        return resolved;
    }
}
