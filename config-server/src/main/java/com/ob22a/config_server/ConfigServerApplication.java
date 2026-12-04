package com.ob22a.config_server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Centralized configuration server for Lab 10.
 * Serves the YAML files in {@code ead-lab10-config/} over HTTP, for example
 * {@code http://localhost:8888/customer-service/default}.
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    static {
        if (System.getProperty("CONFIG_NATIVE_SEARCH") == null && System.getenv("CONFIG_NATIVE_SEARCH") == null) {
            Path cwd = Path.of("").toAbsolutePath().normalize();
            Path configDir = cwd.resolve("ead-lab10-config");
            if (!Files.isDirectory(configDir) && cwd.getParent() != null) {
                configDir = cwd.getParent().resolve("ead-lab10-config");
            }
            if (Files.isDirectory(configDir)) {
                System.setProperty("CONFIG_NATIVE_SEARCH", configDir.toUri().toASCIIString());
            }
        }
    }

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
