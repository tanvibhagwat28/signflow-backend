package com.signflow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FileResourceConfig implements WebMvcConfigurer {

    public FileResourceConfig() {
        System.out.println("FILE RESOURCE CONFIG LOADED");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        System.out.println("REGISTERING UPLOAD HANDLER");

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:./signflow-uploads/");
    }
}
