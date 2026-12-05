package com.example.myapp.config;

import com.example.myapp.service.ImejService;
import jakarta.servlet.MultipartConfigElement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    private final ImejService imej;

    public WebMvcConfig(ImejService imej) { this.imej = imej; }

    /** Hidangkan gambar muat naik di /uploads/** */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String loc = imej.root().toUri().toString();
        if (!loc.endsWith("/")) loc += "/";
        registry.addResourceHandler("/uploads/**").addResourceLocations(loc).setCachePeriod(3600);
    }

    /** Had muat naik: 5MB sefail, 6MB sepermintaan. */
    @Bean
    MultipartConfigElement multipartConfigElement() {
        return new MultipartConfigElement("", ImejService.MAKS_BYTE, ImejService.MAKS_BYTE + 1024 * 1024, 0);
    }
}
