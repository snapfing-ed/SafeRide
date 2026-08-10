package com.saferide.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "saferide.places")
@Getter
@Setter
public class PlacesProperties {
    private String apiKey;
}
