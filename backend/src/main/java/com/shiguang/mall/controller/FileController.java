package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.common.SecurityUtils;
import com.shiguang.mall.service.FileService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/images")
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file, @RequestParam("scene") String scene) {
        String url = fileService.uploadImage(SecurityUtils.requireAny(), file, scene);
        return ApiResponse.ok(Map.of("url", url));
    }
}
