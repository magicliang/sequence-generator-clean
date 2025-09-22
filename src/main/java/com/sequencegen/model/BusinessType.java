package com.sequencegen.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Business type configuration
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BusinessType {
    private String name;
    private String code;
    private String description;
    private Integer step;
}