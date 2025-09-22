package com.sequencegen;

import com.sequencegen.model.SequenceRequest;
import com.sequencegen.model.SequenceResponse;
import com.sequencegen.service.SequenceGeneratorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class SequenceGeneratorApplicationTests {

    @Autowired
    private SequenceGeneratorService sequenceGeneratorService;

    @Test
    void contextLoads() {
        assertNotNull(sequenceGeneratorService);
    }

    @Test
    void testSequenceGeneration() {
        SequenceRequest request = SequenceRequest.builder()
                .businessType("ORDER")
                .source("WEB")
                .build();

        SequenceResponse response = sequenceGeneratorService.generateSequence(request);

        assertTrue(response.isSuccess());
        assertNotNull(response.getSequenceId());
        assertEquals("ORDER", response.getBusinessType());
    }

    @Test
    void testBatchSequenceGeneration() {
        SequenceRequest request = SequenceRequest.builder()
                .businessType("PAYMENT")
                .batchSize(5)
                .source("MOBILE")
                .build();

        List<SequenceResponse> responses = sequenceGeneratorService.generateBatchSequences(request);

        assertEquals(5, responses.size());
        responses.forEach(response -> {
            assertTrue(response.isSuccess());
            assertNotNull(response.getSequenceId());
        });
    }
}