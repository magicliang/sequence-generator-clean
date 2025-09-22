package com.sequencegen.service;

import com.sequencegen.model.BusinessType;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Business type management service
 */
@Service
@ConfigurationProperties(prefix = "business")
public class BusinessTypeService {

    private List<BusinessType> types;
    private Map<String, BusinessType> typeMap = new HashMap<>();

    @PostConstruct
    public void init() {
        if (types != null) {
            for (BusinessType type : types) {
                typeMap.put(type.getName().toUpperCase(), type);
            }
        }
    }

    public BusinessType getBusinessType(String name) {
        return typeMap.get(name.toUpperCase());
    }

    public List<BusinessType> getAllBusinessTypes() {
        return types;
    }

    // Getters and setters for configuration binding
    public List<BusinessType> getTypes() {
        return types;
    }

    public void setTypes(List<BusinessType> types) {
        this.types = types;
    }
}