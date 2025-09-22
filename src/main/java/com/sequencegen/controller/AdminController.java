package com.sequencegen.controller;

import com.sequencegen.core.SequenceManager;
import com.sequencegen.model.BusinessType;
import com.sequencegen.service.BusinessTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin controller for system management
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    @Autowired
    private SequenceManager sequenceManager;

    @Autowired
    private BusinessTypeService businessTypeService;

    /**
     * Get system status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getSystemStatus() {
        Map<String, Object> status = new HashMap<>();
        
        status.put("primaryDbHealthy", sequenceManager.isDatabaseHealthy(true));
        status.put("secondaryDbHealthy", sequenceManager.isDatabaseHealthy(false));
        status.put("usingPrimaryDb", sequenceManager.isUsingPrimaryDB());
        status.put("timestamp", System.currentTimeMillis());
        
        return ResponseEntity.ok(status);
    }

    /**
     * Switch database manually
     */
    @PostMapping("/switch-database")
    public ResponseEntity<Map<String, Object>> switchDatabase() {
        log.info("Manual database switch requested");
        
        boolean beforeSwitch = sequenceManager.isUsingPrimaryDB();
        sequenceManager.switchDatabase();
        boolean afterSwitch = sequenceManager.isUsingPrimaryDB();
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("beforeSwitch", beforeSwitch ? "primary" : "secondary");
        result.put("afterSwitch", afterSwitch ? "primary" : "secondary");
        
        return ResponseEntity.ok(result);
    }

    /**
     * Get business types configuration
     */
    @GetMapping("/business-types")
    public ResponseEntity<List<BusinessType>> getBusinessTypes() {
        return ResponseEntity.ok(businessTypeService.getAllBusinessTypes());
    }

    /**
     * Database health check
     */
    @GetMapping("/health/database")
    public ResponseEntity<Map<String, Boolean>> checkDatabaseHealth() {
        Map<String, Boolean> health = new HashMap<>();
        health.put("primary", sequenceManager.isDatabaseHealthy(true));
        health.put("secondary", sequenceManager.isDatabaseHealthy(false));
        
        return ResponseEntity.ok(health);
    }
}