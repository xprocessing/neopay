package com.neopay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NeoPayApplication {

    public static void main(String[] args) {
        SpringApplication.run(NeoPayApplication.class, args);
    }
}
