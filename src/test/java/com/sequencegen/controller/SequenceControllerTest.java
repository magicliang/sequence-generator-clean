package com.sequencegen.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sequencegen.model.SequenceRequest;
import com.sequencegen.model.SequenceResponse;
import com.sequencegen.service.SequenceGeneratorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for SequenceController
 */
@WebMvcTest(SequenceController.class)
@DisplayName("SequenceController Tests")
class SequenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SequenceGeneratorService sequenceGeneratorService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should generate sequence successfully")
    void shouldGenerateSequenceSuccessfully() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .setId(1)
                .build();

        SequenceResponse response = SequenceResponse.builder()
                .sequenceId(1818501011000001001L)
                .businessType("ORDER")
                .setId(1)
                .success(true)
                .build();

        when(sequenceGeneratorService.generateSequence(any(SequenceRequest.class)))
                .thenReturn(response);

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.sequenceId").value(1818501011000001001L))
                .andExpect(jsonPath("$.businessType").value("ORDER"))
                .andExpect(jsonPath("$.setId").value(1));
    }

    @Test
    @DisplayName("Should return bad request for invalid business type")
    void shouldReturnBadRequestForInvalidBusinessType() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("INVALID")
                .source("WEB")
                .build();

        SequenceResponse response = SequenceResponse.builder()
                .success(false)
                .errorMessage("Invalid business type: INVALID")
                .build();

        when(sequenceGeneratorService.generateSequence(any(SequenceRequest.class)))
                .thenReturn(response);

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorMessage").value("Invalid business type: INVALID"));
    }

    @Test
    @DisplayName("Should validate request parameters")
    void shouldValidateRequestParameters() throws Exception {
        // Given - Request with missing business type
        SequenceRequest request = SequenceRequest.builder()
                .source("WEB")
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should validate batch size limits")
    void shouldValidateBatchSizeLimits() throws Exception {
        // Given - Request with invalid batch size
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .batchSize(1001) // Exceeds maximum
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should generate batch sequences successfully")
    void shouldGenerateBatchSequencesSuccessfully() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .batchSize(3)
                .source("WEB")
                .build();

        List<SequenceResponse> responses = Arrays.asList(
                SequenceResponse.builder()
                        .sequenceId(1818501011000001001L)
                        .businessType("ORDER")
                        .success(true)
                        .build(),
                SequenceResponse.builder()
                        .sequenceId(1818501011000001002L)
                        .businessType("ORDER")
                        .success(true)
                        .build(),
                SequenceResponse.builder()
                        .sequenceId(1818501011000001003L)
                        .businessType("ORDER")
                        .success(true)
                        .build()
        );

        when(sequenceGeneratorService.generateBatchSequences(any(SequenceRequest.class)))
                .thenReturn(responses);

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].success").value(true))
                .andExpect(jsonPath("$[0].sequenceId").value(1818501011000001001L))
                .andExpect(jsonPath("$[1].sequenceId").value(1818501011000001002L))
                .andExpect(jsonPath("$[2].sequenceId").value(1818501011000001003L));
    }

    @Test
    @DisplayName("Should handle health check")
    void shouldHandleHealthCheck() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/sequences/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("Sequence Generator is running"));
    }

    @Test
    @DisplayName("Should handle malformed JSON")
    void shouldHandleMalformedJson() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid json}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should handle empty request body")
    void shouldHandleEmptyRequestBody() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should handle request with all optional parameters")
    void shouldHandleRequestWithAllOptionalParameters() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .setId(1)
                .batchSize(1)
                .clientId("test-client")
                .requestId("test-request-123")
                .build();

        SequenceResponse response = SequenceResponse.builder()
                .sequenceId(1818501011000001001L)
                .businessType("ORDER")
                .setId(1)
                .success(true)
                .requestId("test-request-123")
                .build();

        when(sequenceGeneratorService.generateSequence(any(SequenceRequest.class)))
                .thenReturn(response);

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.requestId").value("test-request-123"));
    }

    @Test
    @DisplayName("Should handle minimum valid batch size")
    void shouldHandleMinimumValidBatchSize() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .batchSize(1)
                .build();

        List<SequenceResponse> responses = Arrays.asList(
                SequenceResponse.builder()
                        .sequenceId(1818501011000001001L)
                        .businessType("ORDER")
                        .success(true)
                        .build()
        );

        when(sequenceGeneratorService.generateBatchSequences(any(SequenceRequest.class)))
                .thenReturn(responses);

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Should handle maximum valid batch size")
    void shouldHandleMaximumValidBatchSize() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .batchSize(1000)
                .build();

        // Create a list of 1000 responses (simplified for test)
        List<SequenceResponse> responses = Arrays.asList(
                SequenceResponse.builder()
                        .sequenceId(1818501011000001001L)
                        .businessType("ORDER")
                        .success(true)
                        .build()
        );

        when(sequenceGeneratorService.generateBatchSequences(any(SequenceRequest.class)))
                .thenReturn(responses);

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}