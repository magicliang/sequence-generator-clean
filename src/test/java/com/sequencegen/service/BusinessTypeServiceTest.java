package com.sequencegen.service;

import com.sequencegen.model.BusinessType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BusinessTypeService
 */
@DisplayName("BusinessTypeService Tests")
class BusinessTypeServiceTest {

    private BusinessTypeService businessTypeService;

    @BeforeEach
    void setUp() {
        businessTypeService = new BusinessTypeService();
        
        // Set up test business types
        List<BusinessType> testTypes = Arrays.asList(
                new BusinessType("ORDER", "01", "Order sequence", 1000),
                new BusinessType("PAYMENT", "02", "Payment sequence", 500),
                new BusinessType("REFUND", "03", "Refund sequence", 200),
                new BusinessType("USER", "04", "User sequence", 100)
        );
        
        ReflectionTestUtils.setField(businessTypeService, "types", testTypes);
        businessTypeService.init();
    }

    @Test
    @DisplayName("Should return business type for valid name")
    void shouldReturnBusinessTypeForValidName() {
        // When
        BusinessType orderType = businessTypeService.getBusinessType("ORDER");
        BusinessType paymentType = businessTypeService.getBusinessType("PAYMENT");

        // Then
        assertNotNull(orderType);
        assertEquals("ORDER", orderType.getName());
        assertEquals("01", orderType.getCode());
        assertEquals("Order sequence", orderType.getDescription());
        assertEquals(1000, orderType.getStep());

        assertNotNull(paymentType);
        assertEquals("PAYMENT", paymentType.getName());
        assertEquals("02", paymentType.getCode());
        assertEquals(500, paymentType.getStep());
    }

    @Test
    @DisplayName("Should return null for invalid business type name")
    void shouldReturnNullForInvalidBusinessTypeName() {
        // When
        BusinessType invalidType = businessTypeService.getBusinessType("INVALID");

        // Then
        assertNull(invalidType);
    }

    @Test
    @DisplayName("Should be case insensitive")
    void shouldBeCaseInsensitive() {
        // When
        BusinessType lowerCase = businessTypeService.getBusinessType("order");
        BusinessType upperCase = businessTypeService.getBusinessType("ORDER");
        BusinessType mixedCase = businessTypeService.getBusinessType("OrDeR");

        // Then
        assertNotNull(lowerCase);
        assertNotNull(upperCase);
        assertNotNull(mixedCase);
        
        assertEquals(lowerCase.getName(), upperCase.getName());
        assertEquals(upperCase.getName(), mixedCase.getName());
    }

    @Test
    @DisplayName("Should return all business types")
    void shouldReturnAllBusinessTypes() {
        // When
        List<BusinessType> allTypes = businessTypeService.getAllBusinessTypes();

        // Then
        assertNotNull(allTypes);
        assertEquals(4, allTypes.size());
        
        assertTrue(allTypes.stream().anyMatch(type -> "ORDER".equals(type.getName())));
        assertTrue(allTypes.stream().anyMatch(type -> "PAYMENT".equals(type.getName())));
        assertTrue(allTypes.stream().anyMatch(type -> "REFUND".equals(type.getName())));
        assertTrue(allTypes.stream().anyMatch(type -> "USER".equals(type.getName())));
    }

    @Test
    @DisplayName("Should handle null business type name")
    void shouldHandleNullBusinessTypeName() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            businessTypeService.getBusinessType(null);
        });
    }

    @Test
    @DisplayName("Should handle empty business type name")
    void shouldHandleEmptyBusinessTypeName() {
        // When
        BusinessType emptyType = businessTypeService.getBusinessType("");

        // Then
        assertNull(emptyType);
    }

    @Test
    @DisplayName("Should handle whitespace business type name")
    void shouldHandleWhitespaceBusinessTypeName() {
        // When
        BusinessType whitespaceType = businessTypeService.getBusinessType("   ");

        // Then
        assertNull(whitespaceType);
    }

    @Test
    @DisplayName("Should initialize correctly with empty types list")
    void shouldInitializeCorrectlyWithEmptyTypesList() {
        // Given
        BusinessTypeService emptyService = new BusinessTypeService();
        ReflectionTestUtils.setField(emptyService, "types", Arrays.asList());

        // When
        emptyService.init();
        BusinessType result = emptyService.getBusinessType("ORDER");

        // Then
        assertNull(result);
    }

    @Test
    @DisplayName("Should initialize correctly with null types list")
    void shouldInitializeCorrectlyWithNullTypesList() {
        // Given
        BusinessTypeService nullService = new BusinessTypeService();
        ReflectionTestUtils.setField(nullService, "types", null);

        // When
        nullService.init();
        BusinessType result = nullService.getBusinessType("ORDER");

        // Then
        assertNull(result);
    }

    @Test
    @DisplayName("Should handle duplicate business type names")
    void shouldHandleDuplicateBusinessTypeNames() {
        // Given
        BusinessTypeService duplicateService = new BusinessTypeService();
        List<BusinessType> duplicateTypes = Arrays.asList(
                new BusinessType("ORDER", "01", "First order sequence", 1000),
                new BusinessType("ORDER", "02", "Second order sequence", 2000)
        );
        
        ReflectionTestUtils.setField(duplicateService, "types", duplicateTypes);

        // When
        duplicateService.init();
        BusinessType result = duplicateService.getBusinessType("ORDER");

        // Then
        assertNotNull(result);
        // Should return the last one due to map overwrite
        assertEquals("02", result.getCode());
        assertEquals("Second order sequence", result.getDescription());
        assertEquals(2000, result.getStep());
    }
}