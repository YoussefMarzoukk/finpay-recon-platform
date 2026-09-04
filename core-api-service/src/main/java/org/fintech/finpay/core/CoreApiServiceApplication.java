package org.fintech.finpay.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CoreApiServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreApiServiceApplication.class, args);
    }
}
