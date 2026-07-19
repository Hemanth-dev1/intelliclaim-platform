package com.intelliclaim.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

@SpringBootApplication
@EnableConfigServer
public class IntelliClaimConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntelliClaimConfigServerApplication.class, args);
    }
}
