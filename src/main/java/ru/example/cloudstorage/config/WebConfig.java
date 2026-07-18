package ru.example.cloudstorage.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);
    private final AppProperties properties;

    public WebConfig(AppProperties properties) {
        this.properties = properties;
        log.debug("WebConfig initialized with CORS origins: {}", properties.cors().allowedOrigins());
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        log.debug("Adding CORS mappings");
        registry.addMapping("/**")
                .allowedOrigins(properties.cors().allowedOrigins())
                .allowedMethods("*")
                .allowedHeaders("*")
                .allowCredentials(true);
        log.debug("CORS mappings configured");
    }
}