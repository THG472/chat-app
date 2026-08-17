package com.chat.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    @Value("${file.upload.file-path:./uploads/files/}")
    private String fileUploadPath;

    @Value("${file.upload.image-path:./uploads/images/}")
    private String imageUploadPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 普通附件访问
        registry.addResourceHandler("/uploads/files/**")
                .addResourceLocations("file:" + fileUploadPath);
        // 图片访问
        registry.addResourceHandler("/uploads/images/**")
                .addResourceLocations("file:" + imageUploadPath);
    }
}
