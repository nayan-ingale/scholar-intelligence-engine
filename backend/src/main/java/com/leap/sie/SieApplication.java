package com.leap.sie;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Scholar Intelligence Engine — Spring Boot entry point.
 * Standalone AI-hackathon product (NOT a production Leap service).
 */
@SpringBootApplication
public class SieApplication {

    public static void main(String[] args) {
        SpringApplication.run(SieApplication.class, args);
    }
}
