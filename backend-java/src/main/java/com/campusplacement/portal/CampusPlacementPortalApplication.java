package com.campusplacement.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Campus Placement Portal - Main Entry Point.
 * Simplified two-role variant: Student + Admin.
 */
@SpringBootApplication
public class CampusPlacementPortalApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusPlacementPortalApplication.class, args);
    }
}
