package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25031springbootkantincheck.adapter.storage.FileStorage;

/** Field upload gambar tunggal (opsional). Data ditahan di memori sampai form disimpan. */
public class ImageUploadField extends Div {

    private final Upload upload;
    private String fileName;
    private byte[] data;

    public ImageUploadField() {
        upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            this.fileName = metadata.fileName();
            this.data = bytes;
        }));
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) FileStorage.MAX_BYTES);
        upload.addFileRemovedListener(e -> clear());
        add(upload);
    }

    public boolean hasFile() {
        return data != null && data.length > 0;
    }

    public void onUploaded(Runnable listener) {
        upload.addSucceededListener(event -> listener.run());
    }

    public void onCleared(Runnable listener) {
        upload.addFileRemovedListener(event -> listener.run());
    }

    public String dataUrl() {
        if (!hasFile()) {
            return null;
        }
        String lower = fileName == null ? "" : fileName.toLowerCase(java.util.Locale.ROOT);
        String mime = mimeTypeFor(lower);
        return "data:" + mime + ";base64,"
                + java.util.Base64.getEncoder().encodeToString(data);
    }

    public String fileName() {
        return fileName;
    }

    public byte[] data() {
        return data;
    }

    public void clear() {
        fileName = null;
        data = null;
        upload.clearFileList();
    }

    private static String mimeTypeFor(String lowerCaseFileName) {
        if (lowerCaseFileName.endsWith(".png")) {
            return "image/png";
        }
        if (lowerCaseFileName.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
