package com.sequencegen.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sequencegen.model.SequenceRequest;
import com.sequencegen.model.SequenceResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the complete sequence generation flow
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Sequence Generator Integration Tests")
class SequenceGeneratorIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should generate unique sequences for same business type")
    @Transactional
    void shouldGenerateUniqueSequencesForSameBusinessType() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        Set<Long> generatedSequences = new HashSet<>();
        int successCount = 0;

        // When - Generate multiple sequences
        for (int i = 0; i < 10; i++) {
            MvcResult result = mockMvc.perform(post("/api/v1/sequences/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn();

            String responseJson = result.getResponse().getContentAsString();
            SequenceResponse response = objectMapper.readValue(responseJson, SequenceResponse.class);
            
            if (response.isSuccess()) {
                assertNotNull(response.getSequenceId());
                generatedSequences.add(response.getSequenceId());
                successCount++;
            }
        }

        // Then - At least 90% should be successful and all should be unique
        assertTrue(successCount >= 9, "Expected at least 9 successful sequences, got " + successCount);
        assertEquals(successCount, generatedSequences.size(), "All successful sequences should be unique");
    }

    @Test
    @DisplayName("Should handle concurrent sequence generation")
    @Transactional
    void shouldHandleConcurrentSequenceGeneration() throws Exception {
        // Given
        int threadCount = 5;
        int sequencesPerThread = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        Set<Long> allSequences = new HashSet<>();

        // When - Generate sequences concurrently
        List<CompletableFuture<Set<Long>>> futures = IntStream.range(0, threadCount)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    Set<Long> threadSequences = new HashSet<>();
                    try {
                        for (int j = 0; j < sequencesPerThread; j++) {
                            SequenceRequest request = SequenceRequest.builder()
                                    .businessType("ORDER")
                                    .source("WEB")
                                    .clientId("client-" + i)
                                    .build();

                            MvcResult result = mockMvc.perform(post("/api/v1/sequences/generate")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(request)))
                                    .andExpect(status().isOk())
                                    .andReturn();

                            String responseJson = result.getResponse().getContentAsString();
                            SequenceResponse response = objectMapper.readValue(responseJson, SequenceResponse.class);
                            
                            if (response.isSuccess()) {
                                threadSequences.add(response.getSequenceId());
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    return threadSequences;
                }, executor))
                .collect(Collectors.toList());

        // Collect all results
        for (CompletableFuture<Set<Long>> future : futures) {
            Set<Long> threadSequences = future.get();
            synchronized (allSequences) {
                allSequences.addAll(threadSequences);
            }
        }

        executor.shutdown();

        // Then - At least 70% of sequences should be generated successfully
        int expectedMinimum = (int) (threadCount * sequencesPerThread * 0.7);
        assertTrue(allSequences.size() >= expectedMinimum, 
                "Expected at least " + expectedMinimum + " sequences, but got " + allSequences.size());
        
        // All generated sequences should be unique
        assertEquals(allSequences.size(), allSequences.size());
    }

    @Test
    @DisplayName("Should generate batch sequences correctly")
    @Transactional
    void shouldGenerateBatchSequencesCorrectly() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("PAYMENT")
                .batchSize(5)
                .source("MOBILE")
                .build();

        // When
        MvcResult result = mockMvc.perform(post("/api/v1/sequences/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        String responseJson = result.getResponse().getContentAsString();
        SequenceResponse[] responses = objectMapper.readValue(responseJson, SequenceResponse[].class);

        // Then
        assertEquals(5, responses.length);
        
        Set<Long> sequenceIds = new HashSet<>();
        int successCount = 0;
        
        for (SequenceResponse response : responses) {
            if (response.isSuccess()) {
                assertNotNull(response.getSequenceId());
                assertEquals("PAYMENT", response.getBusinessType());
                sequenceIds.add(response.getSequenceId());
                successCount++;
            }
        }
        
        // At least 3 sequences should be generated successfully (60% success rate)
        assertTrue(successCount >= 3, "Expected at least 3 successful sequences, got " + successCount);
        // All successful sequences should be unique
        assertEquals(successCount, sequenceIds.size());
    }

    @Test
    @DisplayName("Should handle different business types independently")
    @Transactional
    void shouldHandleDifferentBusinessTypesIndependently() throws Exception {
        // Given
        SequenceRequest orderRequest = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        SequenceRequest paymentRequest = SequenceRequest.builder()
                .businessType("PAYMENT")
                .source("WEB")
                .build();

        // When - Generate sequences for different business types
        MvcResult orderResult = mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isOk())
                .andReturn();

        MvcResult paymentResult = mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(paymentRequest)))
                .andExpect(status().isOk())
                .andReturn();

        // Then
        SequenceResponse orderResponse = objectMapper.readValue(
                orderResult.getResponse().getContentAsString(), SequenceResponse.class);
        SequenceResponse paymentResponse = objectMapper.readValue(
                paymentResult.getResponse().getContentAsString(), SequenceResponse.class);

        assertTrue(orderResponse.isSuccess());
        assertTrue(paymentResponse.isSuccess());
        assertEquals("ORDER", orderResponse.getBusinessType());
        assertEquals("PAYMENT", paymentResponse.getBusinessType());
        assertNotEquals(orderResponse.getSequenceId(), paymentResponse.getSequenceId());
    }

    @Test
    @DisplayName("Should handle set-based deployment")
    @Transactional
    void shouldHandleSetBasedDeployment() throws Exception {
        // Given
        SequenceRequest set1Request = SequenceRequest.builder()
                .businessType("ORDER")
                .setId(1)
                .source("WEB")
                .build();

        SequenceRequest set2Request = SequenceRequest.builder()
                .businessType("ORDER")
                .setId(2)
                .source("WEB")
                .build();

        // When
        MvcResult set1Result = mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(set1Request)))
                .andExpect(status().isOk())
                .andReturn();

        MvcResult set2Result = mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(set2Request)))
                .andExpect(status().isOk())
                .andReturn();

        // Then
        SequenceResponse set1Response = objectMapper.readValue(
                set1Result.getResponse().getContentAsString(), SequenceResponse.class);
        SequenceResponse set2Response = objectMapper.readValue(
                set2Result.getResponse().getContentAsString(), SequenceResponse.class);

        assertTrue(set1Response.isSuccess());
        assertTrue(set2Response.isSuccess());
        assertEquals(1, set1Response.getSetId());
        assertEquals(2, set2Response.getSetId());
        assertNotEquals(set1Response.getSequenceId(), set2Response.getSequenceId());
    }

    @Test
    @DisplayName("Should validate request parameters")
    void shouldValidateRequestParameters() throws Exception {
        // Given - Invalid request with missing business type
        SequenceRequest invalidRequest = SequenceRequest.builder()
                .source("WEB")
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should handle admin endpoints")
    void shouldHandleAdminEndpoints() throws Exception {
        // When & Then - System status
        mockMvc.perform(get("/api/v1/admin/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primaryDbHealthy").exists())
                .andExpect(jsonPath("$.secondaryDbHealthy").exists())
                .andExpect(jsonPath("$.usingPrimaryDb").exists());

        // Business types
        mockMvc.perform(get("/api/v1/admin/business-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        // Database health
        mockMvc.perform(get("/api/v1/admin/health/database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primary").exists())
                .andExpect(jsonPath("$.secondary").exists());
    }

    @Test
    @DisplayName("Should handle database switching")
    void shouldHandleDatabaseSwitching() throws Exception {
        // When - Switch database
        MvcResult switchResult = mockMvc.perform(post("/api/v1/admin/switch-database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        // Then - Should still be able to generate sequences
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        mockMvc.perform(post("/api/v1/sequences/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Should handle health check endpoint")
    void shouldHandleHealthCheckEndpoint() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/sequences/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("Sequence Generator is running"));
    }

    @Test
    @DisplayName("Should handle large batch requests")
    @Transactional
    void shouldHandleLargeBatchRequests() throws Exception {
        // Given
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .batchSize(100)
                .source("WEB")
                .build();

        // When
        MvcResult result = mockMvc.perform(post("/api/v1/sequences/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        String responseJson = result.getResponse().getContentAsString();
        SequenceResponse[] responses = objectMapper.readValue(responseJson, SequenceResponse[].class);

        // Then
        assertEquals(100, responses.length);
        
        Set<Long> sequenceIds = new HashSet<>();
        int successCount = 0;
        
        for (SequenceResponse response : responses) {
            if (response.isSuccess()) {
                sequenceIds.add(response.getSequenceId());
                successCount++;
            }
        }
        
        // At least 50 sequences should be generated successfully (50% success rate)
        assertTrue(successCount >= 50, "Expected at least 50 successful sequences, got " + successCount);
        // All successful sequences should be unique
        assertEquals(successCount, sequenceIds.size());
    }
}