package com.sequencegen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Sequence Generator Application
 * 
 * A high-performance distributed sequence generator supporting:
 * - Multi-business type sequences
 * - High availability with dual-database failover
 * - Set-based deployment support
 * - Load testing isolation
 * - In-memory buffer optimization
 */
@SpringBootApplication
@EnableScheduling
public class SequenceGeneratorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SequenceGeneratorApplication.class, args);
    }
}