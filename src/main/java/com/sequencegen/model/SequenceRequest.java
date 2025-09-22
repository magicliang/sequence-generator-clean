package com.sequencegen.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

/**
 * Sequence generation request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SequenceRequest {

    @NotBlank(message = "Business type is required")
    private String businessType;

    private Integer setId;

    private String source;

    @Min(value = 1, message = "Batch size must be at least 1")
    @Max(value = 1000, message = "Batch size cannot exceed 1000")
    private Integer batchSize;

    private String clientId;

    private String requestId;
}