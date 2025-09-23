package com.sequencegen.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 业务类型配置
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