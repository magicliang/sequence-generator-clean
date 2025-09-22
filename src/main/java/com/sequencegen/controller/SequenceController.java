package com.sequencegen.controller;

import com.sequencegen.model.SequenceRequest;
import com.sequencegen.model.SequenceResponse;
import com.sequencegen.service.SequenceGeneratorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * REST API controller for sequence generation
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/sequences")
@Validated
public class SequenceController {

    @Autowired
    private SequenceGeneratorService sequenceGeneratorService;

    /**
     * Generate single sequence number
     */
    @PostMapping("/generate")
    public ResponseEntity<SequenceResponse> generateSequence(@Valid @RequestBody SequenceRequest request) {
        log.info("Generating sequence for request: {}", request);
        
        SequenceResponse response = sequenceGeneratorService.generateSequence(request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Generate batch sequences
     */
    @PostMapping("/batch")
    public ResponseEntity<List<SequenceResponse>> generateBatchSequences(@Valid @RequestBody SequenceRequest request) {
        log.info("Generating batch sequences for request: {}", request);
        
        List<SequenceResponse> responses = sequenceGeneratorService.generateBatchSequences(request);
        
        return ResponseEntity.ok(responses);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Sequence Generator is running");
    }
}