package com.chat.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import com.chat.dto.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/file")
public class FileController {

    @Value("${file.upload.file-path:./uploads/files/}")
    private String fileUploadPath;

    @Value("${file.upload.image-path:./uploads/images/}")
    private String imageUploadPath;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                               @RequestParam(value = "type", defaultValue = "file") String type) {
        try {
            // 根据类型选择保存目录
            String basePath = "file".equals(type) ? fileUploadPath : imageUploadPath;
            String urlPrefix = "file".equals(type) ? "/uploads/files/" : "/uploads/images/";

            // 生成唯一文件名
            String originalName = file.getOriginalFilename();
            String suffix = FileUtil.getSuffix(originalName);
            String newFileName = IdUtil.fastSimpleUUID() + "." + suffix;

            // 创建日期目录
            String dateDir = cn.hutool.core.date.DateUtil.today().replace("-", "/");
            File dir = new File(basePath + dateDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 保存文件
            File destFile = new File(dir, newFileName);
            file.transferTo(destFile);

            // 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("fileUrl", urlPrefix + dateDir + "/" + newFileName);
            result.put("fileName", originalName);
            result.put("fileSize", file.getSize());

            return Result.success(result);
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    @PostMapping("/upload/file")
    public Result<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) {
        return upload(file, "file");
    }

    @PostMapping("/upload/image")
    public Result<Map<String, Object>> uploadImage(@RequestParam("file") MultipartFile file) {
        return upload(file, "image");
    }
}
