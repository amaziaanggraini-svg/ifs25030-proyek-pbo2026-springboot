package org.delcom.ifs25030springbootartchallenge.adapter.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

/**
 * Menyimpan file upload (foto profil / karya) ke folder lokal.
 */
public class FileStorage {
    private final Path root;

    public FileStorage(String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    /** Menyimpan konten ke {@code folder/<uuid>.<ext>} dan mengembalikan path relatif. */
    public String store(String folder, String originalFilename, InputStream content) throws IOException {
        Path directory = root.resolve(folder);
        Files.createDirectories(directory);

        String filename = UUID.randomUUID() + extensionOf(originalFilename);
        Files.copy(content, directory.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        return folder + "/" + filename;
    }

    /** Menghapus file di bawah root; path di luar root diabaikan. Mengembalikan true bila terhapus. */
    public boolean delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return false;
        }
        Path target = resolve(relativePath);
        if (!target.startsWith(root)) {
            return false;
        }
        try {
            return Files.deleteIfExists(target);
        } catch (IOException ex) {
            return false;
        }
    }

    public Path resolve(String relativePath) {
        return root.resolve(relativePath).normalize();
    }

    private static String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return ".bin";
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (ext.length() > 10) {
            return ".bin";
        }
        return ext;
    }
}
