package com.terrawatch.disaster;

import com.terrawatch.disaster.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class TerraWatchApplication {
    public static void main(String[] args) {
        SpringApplication.run(TerraWatchApplication.class, args);
    }
}
