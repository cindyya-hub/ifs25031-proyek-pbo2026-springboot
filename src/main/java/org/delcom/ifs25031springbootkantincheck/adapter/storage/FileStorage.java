package org.delcom.ifs25031springbootkantincheck.adapter.storage;

import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Penyimpanan berkas unggahan (foto menu) ke folder lokal {@code uploads/}.
 * Berkas dipublikasikan lewat mapping {@code /uploads/**}.
 */
@Component
public class FileStorage {

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("png", "jpg", "jpeg", "webp");
    private static final long MAX_SIZE_BYTES = 2_500_000L;

    private final Path root;

    public FileStorage(@Value("${UPLOAD_DIR:uploads}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public String store(String originalFilename, byte[] data) {
        if (data == null || data.length == 0) {
            throw new ValidationException("Berkas gambar kosong.");
        }
        if (data.length > MAX_SIZE_BYTES) {
            throw new ValidationException("Ukuran gambar maksimal 2.5 MB.");
        }

        String extension = extensionOf(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ValidationException("Hanya mendukung format gambar PNG, JPG, atau WEBP.");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Files.createDirectories(root);
            Path target = root.resolve(filename).normalize();
            if (!target.startsWith(root)) {
                throw new ValidationException("Nama berkas tidak valid.");
            }
            Files.write(target, data);
            return "/uploads/" + filename;
        } catch (IOException exception) {
            throw new ValidationException("Gagal menyimpan gambar: " + exception.getMessage());
        }
    }

    public String store(String originalFilename, InputStream stream) {
        try (stream) {
            return store(originalFilename, stream.readAllBytes());
        } catch (IOException exception) {
            throw new ValidationException("Gagal membaca berkas gambar.");
        }
    }

    public void copyInto(Path targetDirectory) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        Files.createDirectories(targetDirectory);
        try (var paths = Files.list(root)) {
            for (Path path : paths.toList()) {
                Files.copy(path, targetDirectory.resolve(path.getFileName()),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
