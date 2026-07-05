package com.campusplacement.portal.service;

import com.campusplacement.portal.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

/** Local disk storage for resumes and profile pictures. */
@Service
public class FileStorageService {

    private static final Set<String> PDF_TYPES = Set.of("application/pdf");
    private static final Set<String> IMG_TYPES = Set.of("image/png", "image/jpeg", "image/jpg", "image/webp");

    private final Path root;

    public FileStorageService(@Value("${app.storage.upload-dir}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath();
        try { Files.createDirectories(root); }
        catch (IOException e) { throw new IllegalStateException("Cannot init upload dir", e); }
    }

    public String saveResume(MultipartFile file) {
        validate(file, PDF_TYPES, "Only PDF resumes allowed");
        return store(file, "resumes");
    }

    public String saveProfilePicture(MultipartFile file) {
        validate(file, IMG_TYPES, "Only PNG/JPG/WEBP images allowed");
        return store(file, "avatars");
    }

    private void validate(MultipartFile f, Set<String> allowed, String msg) {
        if (f == null || f.isEmpty()) throw new ApiException(400, "Empty file");
        if (!allowed.contains(f.getContentType())) throw new ApiException(415, msg);
    }

    private String store(MultipartFile f, String subdir) {
        try {
            Path dir = root.resolve(subdir);
            Files.createDirectories(dir);
            String ext = "";
            String orig = f.getOriginalFilename();
            if (orig != null && orig.contains(".")) ext = orig.substring(orig.lastIndexOf('.'));
            String name = UUID.randomUUID() + ext;
            Path target = dir.resolve(name);
            Files.copy(f.getInputStream(), target);
            return "/uploads/" + subdir + "/" + name;
        } catch (IOException e) {
            throw new ApiException(500, "File save failed: " + e.getMessage());
        }
    }
}
