package com.defecttracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DefectTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(DefectTrackerApplication.class, args);
    }

}
