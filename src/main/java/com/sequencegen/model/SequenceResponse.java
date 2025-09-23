package com.sequencegen.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

/**
 * 序列生成响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SequenceResponse {

    private Long sequenceId;

    private String businessType;

    private Integer setId;

    private boolean success;

    private String errorMessage;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    private String requestId;
}