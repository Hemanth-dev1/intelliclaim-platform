package com.intelliclaim.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class IntelliClaimApplicationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntelliClaimApplicationServiceApplication.class, args);
    }
}
