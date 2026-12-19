package com.bhuvan.energypulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. @SpringBootApplication turns on component scanning (finds our
 * @RestController, @Service and @Repository classes) and auto-configuration
 * (sets up Tomcat, Jackson for JSON and Bean Validation for us).
 */
@SpringBootApplication
public class EnergyPulseApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnergyPulseApplication.class, args);
    }
}
