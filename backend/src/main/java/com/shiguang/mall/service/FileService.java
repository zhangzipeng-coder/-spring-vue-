package com.shiguang.mall.service;

import com.shiguang.mall.common.AuthUser;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.Ids;
import com.shiguang.mall.common.RateLimiterService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

@Service
public class FileService {
    private static final Set<String> SCENES = Set.of("avatar", "review", "product");
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    private final String uploadDir;
    private final RateLimiterService rateLimiterService;

    public FileService(@Value("${app.upload-dir:./uploads}") String uploadDir, RateLimiterService rateLimiterService) {
        this.uploadDir = uploadDir;
        this.rateLimiterService = rateLimiterService;
    }

    public String uploadImage(AuthUser user, MultipartFile file, String scene) {
        String sceneKey = scene == null ? "" : scene.trim();
        if (!SCENES.contains(sceneKey)) throw BizException.validation("scene 只能为 avatar、review 或 product");
        if ("product".equals(sceneKey)) {
            if (user == null || !user.isAdmin()) throw BizException.forbidden("ROLE_NOT_ALLOWED", "仅管理员可上传商品图片");
        } else {
            if (user == null || !user.isUser()) throw BizException.forbidden("ROLE_NOT_ALLOWED", "仅普通用户可上传头像或评价图片");
        }
        String key = "upload:" + user.id();
        if (!rateLimiterService.tryAcquire(key, 10, Duration.ofMinutes(1))) {
            throw BizException.tooMany("RATE_LIMITED", "上传过于频繁，请稍后再试", rateLimiterService.retryAfterSeconds(key, Duration.ofMinutes(1)));
        }
        if (file == null || file.isEmpty()) throw BizException.badRequest("FILE_INVALID_TYPE", "请选择要上传的图片");
        if (file.getSize() > MAX_SIZE) throw BizException.badRequest("FILE_TOO_LARGE", "图片大小不能超过 5MB");
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "图片文件名不能为空");
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!Set.of("jpg", "jpeg", "png").contains(ext)) {
            throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "仅支持 JPG、JPEG、PNG 图片");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        boolean png = ext.equals("png");
        if ((png && !contentType.equals("image/png")) || (!png && !contentType.equals("image/jpeg"))) {
            throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "图片类型与扩展名不匹配");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "图片读取失败");
        }
        if (bytes.length > MAX_SIZE) throw BizException.badRequest("FILE_TOO_LARGE", "图片大小不能超过 5MB");
        if (!matchesMagic(bytes, png)) {
            throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "图片文件头不合法");
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "图片无法解码");
            }
        } catch (IOException e) {
            throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "FILE_INVALID_TYPE", "图片无法解码");
        }
        String yyyymm = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String filename = Ids.uuid32() + "." + ext;
        Path dir = Path.of(uploadDir).toAbsolutePath().normalize().resolve(sceneKey).resolve(yyyymm);
        try {
            Files.createDirectories(dir);
            Files.write(dir.resolve(filename), bytes);
        } catch (IOException e) {
            throw new IllegalStateException("图片保存失败", e);
        }
        return "/uploads/" + sceneKey + "/" + yyyymm + "/" + filename;
    }

    private boolean matchesMagic(byte[] b, boolean png) {
        if (png) {
            if (b.length < 8) return false;
            int[] sig = {0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
            for (int i = 0; i < sig.length; i++) if ((b[i] & 0xFF) != sig[i]) return false;
            return true;
        }
        return b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }
}
