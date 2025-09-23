package com.sequencegen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 序列生成器应用程序
 * 
 * 高性能分布式序列生成器，支持：
 * - 多业务类型序列
 * - 双数据库故障转移的高可用性
 * - 基于集合的部署支持
 * - 负载测试隔离
 * - 内存缓冲区优化
 */
@SpringBootApplication
@EnableScheduling
public class SequenceGeneratorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SequenceGeneratorApplication.class, args);
    }
}