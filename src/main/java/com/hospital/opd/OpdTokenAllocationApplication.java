package com.hospital.opd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OpdTokenAllocationApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpdTokenAllocationApplication.class, args);
        System.out.println("\n--- OPD Token Allocation Engine Started ---");
    }
}
