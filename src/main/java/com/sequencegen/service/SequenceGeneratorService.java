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
 * 主要的序列生成器服务
 * 
 * 特性：
 * - 多业务类型支持
 * - 基于集合的部署支持
 * - 负载测试隔离
 * - 高性能缓冲区管理
 * - 批量序列生成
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
     * 生成单个序列号
     */
    public SequenceResponse generateSequence(SequenceRequest request) {
        try {
            // 验证业务类型
            BusinessType businessType = businessTypeService.getBusinessType(request.getBusinessType());
            if (businessType == null) {
                throw new IllegalArgumentException("无效的业务类型: " + request.getBusinessType());
            }

            // 构建序列名称
            String sequenceName = buildSequenceName(request, businessType);
            
            // 从缓冲区获取序列
            Long sequenceValue = getSequenceFromBuffer(sequenceName, businessType);
            
            // 格式化最终序列号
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
     * 生成批量序列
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
     * 从缓冲区获取序列，支持自动刷新
     */
    private Long getSequenceFromBuffer(String sequenceName, BusinessType businessType) {
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        
        // 尝试从缓冲区获取
        Long value = buffer.getNextValue();
        
        if (value == null || buffer.needsRefresh()) {
            // 缓冲区需要刷新 - 为了可靠性同步执行
            refreshBuffer(buffer, businessType);
            
            // 刷新后再次尝试
            value = buffer.getNextValue();
            if (value == null) {
                // 回退方案：直接从数据库获取
                return getSequenceFromDatabase(sequenceName, businessType);
            }
        }
        
        return value;
    }

    /**
     * 同步刷新缓冲区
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
            log.error("刷新缓冲区失败: {}", buffer.getSequenceName(), e);
            throw e; // 重新抛出以允许回退处理
        }
    }

    /**
     * 直接从数据库获取序列（回退方案）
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
     * 根据请求参数构建序列名称
     */
    private String buildSequenceName(SequenceRequest request, BusinessType businessType) {
        StringBuilder nameBuilder = new StringBuilder();
        
        // 添加时间前缀（如需要，包含负载测试偏移）
        long timePrefix = LoadTestUtils.getTimePrefix(loadTestEnabled);
        nameBuilder.append(timePrefix);
        
        // 添加业务类型代码
        nameBuilder.append("_").append(businessType.getCode());
        
        // 如果启用了基于集合的部署，添加集合ID
        if (setEnabled && request.getSetId() != null) {
            nameBuilder.append("_SET").append(request.getSetId());
        }
        
        // 添加源标识符
        if (request.getSource() != null) {
            nameBuilder.append("_").append(request.getSource());
        }
        
        return nameBuilder.toString();
    }

    /**
     * 格式化最终序列号
     */
    private Long formatSequenceNumber(Long sequenceValue, SequenceRequest request, BusinessType businessType) {
        // 格式：[业务类型代码][集合ID][序列值]
        String businessCode = businessType.getCode();
        int setId = (setEnabled && request.getSetId() != null) ? request.getSetId() : 0;
        
        // 使用更简单的格式避免溢出：业务代码 + 集合ID + 序列的后8位数字
        String sequenceStr = String.format("%s%02d%08d", businessCode, setId, sequenceValue % 100000000L);
        
        try {
            return Long.parseLong(sequenceStr);
        } catch (NumberFormatException e) {
            // 回退方案：如果格式化失败，返回原始序列值
            log.warn("格式化序列号失败，使用原始值: {}", sequenceValue);
            return sequenceValue;
        }
    }
}