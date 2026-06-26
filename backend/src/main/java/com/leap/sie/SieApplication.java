package com.leap.sdi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Scholar Decision Intelligence — Spring Boot entry point.
 * Standalone AI-hackathon product (NOT a production Leap service).
 */
@SpringBootApplication
public class SdiApplication {

    public static void main(String[] args) {
        SpringApplication.run(SdiApplication.class, args);
    }
}
