package com.example.mini_ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class MiniEcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiniEcommerceApplication.class, args);
    }

}
