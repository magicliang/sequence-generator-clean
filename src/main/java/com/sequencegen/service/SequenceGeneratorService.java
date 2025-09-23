package com.sequencegen.service;

import com.sequencegen.core.SequenceBuffer;
import com.sequencegen.core.SequenceManager;
import com.sequencegen.entity.SequenceEntity;
import com.sequencegen.model.BusinessType;
import com.sequencegen.model.SequenceRequest;
import com.sequencegen.model.SequenceResponse;
import com.sequencegen.util.LoadTestUtils;
import com.sequencegen.util.SetUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Main sequence generator service
 * 
 * Features:
 * - Multi-business type support
 * - Set-based deployment support
 * - Load testing isolation
 * - High-performance buffer management
 * - Batch sequence generation
 */
@Slf4j
@Service
public class SequenceGeneratorService {

    @Autowired
    private SequenceManager sequenceManager;

    @Autowired
    private SequenceBuffer sequenceBuffer;

    @Autowired
    private BusinessTypeService businessTypeService;

    @Value("${sequence.load-test.enabled:true}")
    private boolean loadTestEnabled;

    @Value("${sequence.set.enabled:true}")
    private boolean setEnabled;

    /**
     * Generate single sequence number
     */
    public SequenceResponse generateSequence(SequenceRequest request) {
        try {
            // Validate business type
            BusinessType businessType = businessTypeService.getBusinessType(request.getBusinessType());
            if (businessType == null) {
                throw new IllegalArgumentException("Invalid business type: " + request.getBusinessType());
            }

            // Build sequence name
            String sequenceName = buildSequenceName(request, businessType);
            
            // Get sequence from buffer
            Long sequenceValue = getSequenceFromBuffer(sequenceName, businessType);
            
            // Format final sequence number
            Long finalSequence = formatSequenceNumber(sequenceValue, request, businessType);

            return SequenceResponse.builder()
                    .sequenceId(finalSequence)
                    .businessType(request.getBusinessType())
                    .setId(request.getSetId())
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Failed to generate sequence for request: {}", request, e);
            return SequenceResponse.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    /**
     * Generate batch sequences
     */
    public List<SequenceResponse> generateBatchSequences(SequenceRequest request) {
        List<SequenceResponse> responses = new ArrayList<>();
        int batchSize = request.getBatchSize() != null ? request.getBatchSize() : 1;

        for (int i = 0; i < batchSize; i++) {
            SequenceResponse response = generateSequence(request);
            responses.add(response);
        }

        return responses;
    }

    /**
     * Get sequence from buffer with automatic refresh
     */
    private Long getSequenceFromBuffer(String sequenceName, BusinessType businessType) {
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        
        // Try to get from buffer
        Long value = buffer.getNextValue();
        
        if (value == null || buffer.needsRefresh()) {
            // Buffer needs refresh - do it synchronously for reliability
            refreshBuffer(buffer, businessType);
            
            // Try again after refresh
            value = buffer.getNextValue();
            if (value == null) {
                // Fallback: get directly from database
                return getSequenceFromDatabase(sequenceName, businessType);
            }
        }
        
        return value;
    }

    /**
     * Refresh buffer synchronously
     */
    private void refreshBuffer(SequenceBuffer.BufferSegment buffer, BusinessType businessType) {
        try {
            SequenceEntity entity = sequenceManager.getNextSequenceRange(
                    buffer.getSequenceName(), 
                    businessType.getName(), 
                    businessType.getStep()
            );
            
            long newStart = entity.getCurrentValue() - entity.getStepSize();
            long newEnd = entity.getCurrentValue();
            
            buffer.refreshBuffer(newStart, newEnd);
            
        } catch (Exception e) {
            log.error("Failed to refresh buffer for: {}", buffer.getSequenceName(), e);
            throw e; // Re-throw to allow fallback handling
        }
    }

    /**
     * Get sequence directly from database (fallback)
     */
    private Long getSequenceFromDatabase(String sequenceName, BusinessType businessType) {
        SequenceEntity entity = sequenceManager.getNextSequenceRange(
                sequenceName, 
                businessType.getName(), 
                businessType.getStep()
        );
        return entity.getCurrentValue();
    }

    /**
     * Build sequence name based on request parameters
     */
    private String buildSequenceName(SequenceRequest request, BusinessType businessType) {
        StringBuilder nameBuilder = new StringBuilder();
        
        // Add time prefix (with load test offset if needed)
        long timePrefix = LoadTestUtils.getTimePrefix(loadTestEnabled);
        nameBuilder.append(timePrefix);
        
        // Add business type code
        nameBuilder.append("_").append(businessType.getCode());
        
        // Add set ID if set-based deployment is enabled
        if (setEnabled && request.getSetId() != null) {
            nameBuilder.append("_SET").append(request.getSetId());
        }
        
        // Add source identifier
        if (request.getSource() != null) {
            nameBuilder.append("_").append(request.getSource());
        }
        
        return nameBuilder.toString();
    }

    /**
     * Format final sequence number
     */
    private Long formatSequenceNumber(Long sequenceValue, SequenceRequest request, BusinessType businessType) {
        // Format: [BusinessTypeCode][SetId][SequenceValue]
        String businessCode = businessType.getCode();
        int setId = (setEnabled && request.getSetId() != null) ? request.getSetId() : 0;
        
        // Use a simpler format to avoid overflow: businessCode + setId + last 8 digits of sequence
        String sequenceStr = String.format("%s%02d%08d", businessCode, setId, sequenceValue % 100000000L);
        
        try {
            return Long.parseLong(sequenceStr);
        } catch (NumberFormatException e) {
            // Fallback: return original sequence value if formatting fails
            log.warn("Failed to format sequence number, using original value: {}", sequenceValue);
            return sequenceValue;
        }
    }
}