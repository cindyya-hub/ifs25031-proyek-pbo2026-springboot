package org.delcom.ifs25031springbootkantincheck.adapter.storage;

import org.delcom.ifs25031springbootkantincheck.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void storeWritesFileAndReturnsPublicPath() throws IOException {
        FileStorage storage = new FileStorage(tempDir.resolve("uploads").toString());

        String path = storage.store("Foto.PNG", new byte[]{1, 2, 3});

        assertThat(path).startsWith("/uploads/").endsWith(".png");
        String name = path.substring("/uploads/".length());
        assertThat(Files.readAllBytes(storage.root().resolve(name))).containsExactly(1, 2, 3);
    }

    @Test
    void storeRejectsEmptyOversizedAndUnsupportedFiles() {
        FileStorage storage = new FileStorage(tempDir.toString());

        assertThatThrownBy(() -> storage.store("a.png", (byte[]) null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("a.png", new byte[0]))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("a.png", new byte[(int) FileStorage.MAX_BYTES + 1]))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("2.5 MB");
        assertThatThrownBy(() -> storage.store("a.gif", new byte[]{1}))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("tanpa-ekstensi", new byte[]{1}))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store(null, new byte[]{1}))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void storeFromStreamSavesContent() {
        FileStorage storage = new FileStorage(tempDir.toString());

        String path = storage.store("a.jpg", new ByteArrayInputStream(new byte[]{9, 8}));

        assertThat(path).endsWith(".jpg");
        assertThat(Files.exists(storage.root().resolve(path.substring("/uploads/".length()))))
                .isTrue();
    }

    @Test
    void storeFromStreamWrapsReadFailure() {
        FileStorage storage = new FileStorage(tempDir.toString());
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("gagal");
            }
        };

        assertThatThrownBy(() -> storage.store("a.png", broken))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("membaca");
    }

    @Test
    void storeWrapsWriteFailureWhenRootIsAFile() throws IOException {
        Path blocker = Files.writeString(tempDir.resolve("blocker"), "x");
        FileStorage storage = new FileStorage(blocker.toString());

        assertThatThrownBy(() -> storage.store("a.png", new byte[]{1}))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Gagal menyimpan");
    }

    @Test
    void copyIntoCopiesFilesAndIgnoresMissingRoot() throws IOException {
        FileStorage storage = new FileStorage(tempDir.resolve("src").toString());
        Path target = tempDir.resolve("target");

        storage.copyInto(target);
        assertThat(Files.exists(target)).isFalse();

        String path = storage.store("a.webp", new byte[]{5});
        storage.copyInto(target);

        assertThat(Files.exists(target.resolve(path.substring("/uploads/".length())))).isTrue();
    }
}
