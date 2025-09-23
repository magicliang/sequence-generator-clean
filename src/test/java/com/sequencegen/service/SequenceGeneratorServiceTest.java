package com.sequencegen.service;

import com.sequencegen.core.SequenceBuffer;
import com.sequencegen.core.SequenceManager;
import com.sequencegen.entity.SequenceEntity;
import com.sequencegen.model.BusinessType;
import com.sequencegen.model.SequenceRequest;
import com.sequencegen.model.SequenceResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SequenceGeneratorService
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SequenceGeneratorService Tests")
class SequenceGeneratorServiceTest {

    @Mock
    private SequenceManager sequenceManager;

    @Mock
    private SequenceBuffer sequenceBuffer;

    @Mock
    private BusinessTypeService businessTypeService;

    @InjectMocks
    private SequenceGeneratorService sequenceGeneratorService;

    private BusinessType orderBusinessType;
    private SequenceEntity testSequenceEntity;
    private SequenceBuffer.BufferSegment mockBufferSegment;

    @BeforeEach
    void setUp() {
        // Set up test data
        orderBusinessType = new BusinessType("ORDER", "01", "Order sequence", 1000);
        
        testSequenceEntity = new SequenceEntity();
        testSequenceEntity.setSequenceName("TEST_SEQUENCE");
        testSequenceEntity.setCurrentValue(11000L);
        testSequenceEntity.setStepSize(1000);
        testSequenceEntity.setBusinessType("ORDER");

        // Mock buffer segment
        mockBufferSegment = mock(SequenceBuffer.BufferSegment.class);
        
        // Set configuration properties
        ReflectionTestUtils.setField(sequenceGeneratorService, "loadTestEnabled", true);
        ReflectionTestUtils.setField(sequenceGeneratorService, "setEnabled", true);
    }

    @Test
    @DisplayName("Should generate sequence successfully")
    void shouldGenerateSequenceSuccessfully() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .setId(1)
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(10001L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        assertNotNull(response.getSequenceId());
        assertEquals("ORDER", response.getBusinessType());
        assertEquals(1, response.getSetId());
        assertNull(response.getErrorMessage());
    }

    @Test
    @DisplayName("Should handle invalid business type")
    void shouldHandleInvalidBusinessType() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("INVALID")
                .source("WEB")
                .build();

        when(businessTypeService.getBusinessType("INVALID")).thenReturn(null);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertFalse(response.isSuccess());
        assertNull(response.getSequenceId());
        assertNotNull(response.getErrorMessage());
        assertTrue(response.getErrorMessage().contains("Invalid business type"));
    }

    @Test
    @DisplayName("Should refresh buffer when needed")
    void shouldRefreshBufferWhenNeeded() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(null, 10001L);
        lenient().when(mockBufferSegment.needsRefresh()).thenReturn(true);
        when(mockBufferSegment.getSequenceName()).thenReturn("TEST_SEQUENCE");
        when(sequenceManager.getNextSequenceRange(anyString(), anyString(), anyInt()))
                .thenReturn(testSequenceEntity);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        verify(sequenceManager).getNextSequenceRange(anyString(), eq("ORDER"), eq(1000));
    }

    @Test
    @DisplayName("Should fallback to database when buffer fails")
    void shouldFallbackToDatabaseWhenBufferFails() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(null, null, 10001L);
        lenient().when(mockBufferSegment.needsRefresh()).thenReturn(true);
        when(mockBufferSegment.getSequenceName()).thenReturn("TEST_SEQUENCE");
        when(sequenceManager.getNextSequenceRange(anyString(), anyString(), anyInt()))
                .thenReturn(testSequenceEntity);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        assertNotNull(response.getSequenceId());
        verify(sequenceManager, atLeastOnce()).getNextSequenceRange(anyString(), eq("ORDER"), eq(1000));
    }

    @Test
    @DisplayName("Should generate batch sequences")
    void shouldGenerateBatchSequences() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .batchSize(5)
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(10001L, 10002L, 10003L, 10004L, 10005L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        List<SequenceResponse> responses = sequenceGeneratorService.generateBatchSequences(request);

        // Then
        assertEquals(5, responses.size());
        responses.forEach(response -> {
            assertTrue(response.isSuccess());
            assertNotNull(response.getSequenceId());
            assertEquals("ORDER", response.getBusinessType());
        });
    }

    @Test
    @DisplayName("Should handle batch generation with some failures")
    void shouldHandleBatchGenerationWithSomeFailures() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .batchSize(3)
                .build();

        // Mock business type service to return null on second call
        when(businessTypeService.getBusinessType("ORDER"))
                .thenReturn(orderBusinessType)
                .thenReturn(null) // Second call fails
                .thenReturn(orderBusinessType);
        
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(10001L, 10003L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        List<SequenceResponse> responses = sequenceGeneratorService.generateBatchSequences(request);

        // Then
        assertEquals(3, responses.size());
        assertTrue(responses.get(0).isSuccess());
        assertFalse(responses.get(1).isSuccess());
        assertTrue(responses.get(2).isSuccess());
        
        // Verify error message for failed request
        assertNotNull(responses.get(1).getErrorMessage());
        assertTrue(responses.get(1).getErrorMessage().contains("Invalid business type"));
    }

    @Test
    @DisplayName("Should build sequence name correctly with all parameters")
    void shouldBuildSequenceNameCorrectly() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .setId(2)
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(10001L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        verify(sequenceBuffer).getBuffer(argThat(sequenceName -> 
                sequenceName.contains("01") && // Business type code
                sequenceName.contains("SET2") && // Set ID
                sequenceName.contains("WEB") // Source
        ));
    }

    @Test
    @DisplayName("Should handle null set ID correctly")
    void shouldHandleNullSetIdCorrectly() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .setId(null)
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(10001L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        assertNull(response.getSetId());
    }

    @Test
    @DisplayName("Should handle null source correctly")
    void shouldHandleNullSourceCorrectly() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source(null)
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(10001L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        assertNotNull(response.getSequenceId());
    }

    @Test
    @DisplayName("Should handle service exceptions gracefully")
    void shouldHandleServiceExceptionsGracefully() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenThrow(new RuntimeException("Buffer error"));

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertFalse(response.isSuccess());
        assertNull(response.getSequenceId());
        assertNotNull(response.getErrorMessage());
        assertTrue(response.getErrorMessage().contains("Buffer error"));
    }

    @Test
    @DisplayName("Should format sequence number correctly")
    void shouldFormatSequenceNumberCorrectly() {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .setId(1)
                .build();

        when(businessTypeService.getBusinessType("ORDER")).thenReturn(orderBusinessType);
        when(sequenceBuffer.getBuffer(anyString())).thenReturn(mockBufferSegment);
        when(mockBufferSegment.getNextValue()).thenReturn(123L);
        when(mockBufferSegment.needsRefresh()).thenReturn(false);

        // When
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        // Then
        assertTrue(response.isSuccess());
        String sequenceStr = response.getSequenceId().toString();
        
        // Should contain business type code "01"
        assertTrue(sequenceStr.contains("01"));
        // Should contain set ID "01" and sequence number "00000123"
        assertTrue(sequenceStr.contains("0100000123"));
    }
}