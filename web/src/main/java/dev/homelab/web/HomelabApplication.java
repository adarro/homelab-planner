package dev.homelab.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "dev.homelab")
public class HomelabApplication {
    public static void main(String[] args) {
        SpringApplication.run(HomelabApplication.class, args);
    }
}
