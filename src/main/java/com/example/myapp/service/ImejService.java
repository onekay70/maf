package com.example.myapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Simpan gambar di cakera (app.upload-dir). Nama fail dijana sistem; jenis disahkan melalui magic bytes. */
@Service
public class ImejService {
    public static final long MAKS_BYTE = 5L * 1024 * 1024;
    public static final String PREFIX = "/uploads/";

    private final Path root;

    public ImejService(@Value("${app.upload-dir:./uploads}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path root() { return root; }

    /** @throws IllegalArgumentException jika fail tidak sah (mesej sesuai dipaparkan kepada pengguna) */
    public String simpan(MultipartFile f) {
        if (f == null || f.isEmpty()) throw new IllegalArgumentException("Fail kosong");
        if (f.getSize() > MAKS_BYTE) throw new IllegalArgumentException("Saiz gambar maksimum 5MB");

        byte[] head;
        try (InputStream in = f.getInputStream()) {
            head = in.readNBytes(12);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String ext = jenis(head);
        if (ext == null) throw new IllegalArgumentException("Hanya gambar JPG, PNG, GIF atau WEBP dibenarkan");

        String nama = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try (InputStream in = f.getInputStream()) {
            Files.copy(in, root.resolve(nama));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return PREFIX + nama;
    }

    /** Padam fail jika url menunjuk ke /uploads/ tempatan. URL luar diabaikan. */
    public void padam(String url) {
        if (url == null || !url.startsWith(PREFIX)) return;
        String nama = url.substring(PREFIX.length());
        if (nama.isEmpty() || nama.contains("/") || nama.contains("\\") || nama.contains("..")) return;
        try {
            Path p = root.resolve(nama).normalize();
            if (p.startsWith(root)) Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // fail mungkin sudah tiada
        }
    }

    private String jenis(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        if (b.length >= 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
        if (b.length >= 4 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') return "gif";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "webp";
        return null;
    }
}
