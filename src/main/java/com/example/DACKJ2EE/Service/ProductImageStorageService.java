package com.example.DACKJ2EE.Service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

@Service
public class ProductImageStorageService {

    private static final Path UPLOAD_ROOT = Paths.get("uploads");

    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }

        Files.createDirectories(UPLOAD_ROOT);

        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "image");
        String ext = "";
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex >= 0) {
            ext = originalName.substring(dotIndex);
        }

        String fileName = UUID.randomUUID() + ext;
        Path target = UPLOAD_ROOT.resolve(fileName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return fileName;
    }

    public void deleteIfManaged(String imageName) {
        if (imageName == null || imageName.isEmpty()) {
            return;
        }

        try {
            Files.deleteIfExists(UPLOAD_ROOT.resolve(imageName));
        } catch (IOException ignored) {
            // Non-fatal: product records remain valid even if cleanup fails.
        }
    }
}

