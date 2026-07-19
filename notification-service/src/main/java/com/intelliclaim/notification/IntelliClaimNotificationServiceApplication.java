package com.intelliclaim.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class IntelliClaimNotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntelliClaimNotificationServiceApplication.class, args);
    }
}
