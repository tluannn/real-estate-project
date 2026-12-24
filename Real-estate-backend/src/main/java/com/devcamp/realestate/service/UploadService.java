package com.devcamp.realestate.service;

import com.devcamp.realestate.exception.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UploadService {

    private static final Map<String, String> EXTENSIONS = Map.of("JPEG", ".jpg", "png", ".png", "gif", ".gif");

    private final Path folder;

    public UploadService(@Value("${app.upload-dir}") String dir) throws IOException {
        this.folder = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(folder);
    }

    /** Nhận dạng ảnh theo nội dung thật và tự đặt tên file, không tin tên file do người dùng gửi. */
    public String save(MultipartFile file) {
        String extension = detect(file);
        String name = UUID.randomUUID() + extension;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, folder.resolve(name));
        } catch (IOException e) {
            throw new IllegalStateException("Không lưu được ảnh", e);
        }
        return name;
    }

    private static String detect(MultipartFile file) {
        try (InputStream in = file.getInputStream(); ImageInputStream image = ImageIO.createImageInputStream(in)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(image);
            if (readers.hasNext()) {
                String extension = EXTENSIONS.get(readers.next().getFormatName());
                if (extension != null) {
                    return extension;
                }
            }
        } catch (IOException e) {
            throw ApiException.badRequest("Không đọc được ảnh");
        }
        throw ApiException.badRequest("Chỉ nhận ảnh JPG, PNG hoặc GIF");
    }

    public Path getFolder() {
        return folder;
    }
}
