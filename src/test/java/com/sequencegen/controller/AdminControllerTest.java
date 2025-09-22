package com.sequencegen.controller;

import com.sequencegen.core.SequenceManager;
import com.sequencegen.model.BusinessType;
import com.sequencegen.service.BusinessTypeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for AdminController
 */
@WebMvcTest(AdminController.class)
@DisplayName("AdminController Tests")
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SequenceManager sequenceManager;

    @MockBean
    private BusinessTypeService businessTypeService;

    @Test
    @DisplayName("Should return system status")
    void shouldReturnSystemStatus() throws Exception {
        // Given
        when(sequenceManager.isDatabaseHealthy(true)).thenReturn(true);
        when(sequenceManager.isDatabaseHealthy(false)).thenReturn(true);
        when(sequenceManager.isUsingPrimaryDB()).thenReturn(true);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primaryDbHealthy").value(true))
                .andExpect(jsonPath("$.secondaryDbHealthy").value(true))
                .andExpect(jsonPath("$.usingPrimaryDb").value(true))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Should return system status with unhealthy databases")
    void shouldReturnSystemStatusWithUnhealthyDatabases() throws Exception {
        // Given
        when(sequenceManager.isDatabaseHealthy(true)).thenReturn(false);
        when(sequenceManager.isDatabaseHealthy(false)).thenReturn(true);
        when(sequenceManager.isUsingPrimaryDB()).thenReturn(false);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primaryDbHealthy").value(false))
                .andExpect(jsonPath("$.secondaryDbHealthy").value(true))
                .andExpect(jsonPath("$.usingPrimaryDb").value(false));
    }

    @Test
    @DisplayName("Should switch database successfully")
    void shouldSwitchDatabaseSuccessfully() throws Exception {
        // Given
        when(sequenceManager.isUsingPrimaryDB())
                .thenReturn(true)  // Before switch
                .thenReturn(false); // After switch

        // When & Then
        mockMvc.perform(post("/api/v1/admin/switch-database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.beforeSwitch").value("primary"))
                .andExpect(jsonPath("$.afterSwitch").value("secondary"));
    }

    @Test
    @DisplayName("Should return business types")
    void shouldReturnBusinessTypes() throws Exception {
        // Given
        List<BusinessType> businessTypes = Arrays.asList(
                new BusinessType("ORDER", "01", "Order sequence", 1000),
                new BusinessType("PAYMENT", "02", "Payment sequence", 500),
                new BusinessType("REFUND", "03", "Refund sequence", 200)
        );

        when(businessTypeService.getAllBusinessTypes()).thenReturn(businessTypes);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/business-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("ORDER"))
                .andExpect(jsonPath("$[0].code").value("01"))
                .andExpect(jsonPath("$[0].description").value("Order sequence"))
                .andExpect(jsonPath("$[0].step").value(1000))
                .andExpect(jsonPath("$[1].name").value("PAYMENT"))
                .andExpect(jsonPath("$[2].name").value("REFUND"));
    }

    @Test
    @DisplayName("Should return database health status")
    void shouldReturnDatabaseHealthStatus() throws Exception {
        // Given
        when(sequenceManager.isDatabaseHealthy(true)).thenReturn(true);
        when(sequenceManager.isDatabaseHealthy(false)).thenReturn(false);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/health/database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primary").value(true))
                .andExpect(jsonPath("$.secondary").value(false));
    }

    @Test
    @DisplayName("Should handle database health check when both databases are healthy")
    void shouldHandleDatabaseHealthCheckWhenBothDatabasesAreHealthy() throws Exception {
        // Given
        when(sequenceManager.isDatabaseHealthy(true)).thenReturn(true);
        when(sequenceManager.isDatabaseHealthy(false)).thenReturn(true);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/health/database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primary").value(true))
                .andExpect(jsonPath("$.secondary").value(true));
    }

    @Test
    @DisplayName("Should handle database health check when both databases are unhealthy")
    void shouldHandleDatabaseHealthCheckWhenBothDatabasesAreUnhealthy() throws Exception {
        // Given
        when(sequenceManager.isDatabaseHealthy(true)).thenReturn(false);
        when(sequenceManager.isDatabaseHealthy(false)).thenReturn(false);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/health/database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primary").value(false))
                .andExpect(jsonPath("$.secondary").value(false));
    }

    @Test
    @DisplayName("Should handle empty business types list")
    void shouldHandleEmptyBusinessTypesList() throws Exception {
        // Given
        when(businessTypeService.getAllBusinessTypes()).thenReturn(Arrays.asList());

        // When & Then
        mockMvc.perform(get("/api/v1/admin/business-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("Should handle switch from secondary to primary")
    void shouldHandleSwitchFromSecondaryToPrimary() throws Exception {
        // Given
        when(sequenceManager.isUsingPrimaryDB())
                .thenReturn(false) // Before switch (using secondary)
                .thenReturn(true); // After switch (using primary)

        // When & Then
        mockMvc.perform(post("/api/v1/admin/switch-database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.beforeSwitch").value("secondary"))
                .andExpect(jsonPath("$.afterSwitch").value("primary"));
    }

    @Test
    @DisplayName("Should handle multiple consecutive switches")
    void shouldHandleMultipleConsecutiveSwitches() throws Exception {
        // Given - First switch
        when(sequenceManager.isUsingPrimaryDB())
                .thenReturn(true)  // Before first switch
                .thenReturn(false); // After first switch

        // When & Then - First switch
        mockMvc.perform(post("/api/v1/admin/switch-database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.beforeSwitch").value("primary"))
                .andExpect(jsonPath("$.afterSwitch").value("secondary"));

        // Given - Second switch
        when(sequenceManager.isUsingPrimaryDB())
                .thenReturn(false) // Before second switch
                .thenReturn(true); // After second switch

        // When & Then - Second switch
        mockMvc.perform(post("/api/v1/admin/switch-database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.beforeSwitch").value("secondary"))
                .andExpect(jsonPath("$.afterSwitch").value("primary"));
    }

    @Test
    @DisplayName("Should handle business types with null values")
    void shouldHandleBusinessTypesWithNullValues() throws Exception {
        // Given
        List<BusinessType> businessTypes = Arrays.asList(
                new BusinessType("ORDER", "01", null, 1000),
                new BusinessType("PAYMENT", null, "Payment sequence", 500)
        );

        when(businessTypeService.getAllBusinessTypes()).thenReturn(businessTypes);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/business-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("ORDER"))
                .andExpect(jsonPath("$[0].description").isEmpty())
                .andExpect(jsonPath("$[1].name").value("PAYMENT"))
                .andExpect(jsonPath("$[1].code").isEmpty());
    }
}