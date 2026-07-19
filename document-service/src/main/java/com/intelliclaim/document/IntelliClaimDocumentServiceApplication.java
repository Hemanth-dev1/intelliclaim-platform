package com.intelliclaim.document;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class IntelliClaimDocumentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntelliClaimDocumentServiceApplication.class, args);
    }
}
