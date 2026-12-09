package com.growthpath;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Application entry point for the public website and local administration UI. */
@SpringBootApplication
public class GrowthPathApplication {
    /**
     * Starts the embedded Spring Boot application.
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(GrowthPathApplication.class, args);
    }
}
