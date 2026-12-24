package com.example.mini_ecommerce;

import org.springframework.boot.SpringApplication;

public class TestMiniEcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.from(MiniEcommerceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
