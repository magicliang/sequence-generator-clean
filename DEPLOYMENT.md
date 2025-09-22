# 序列号生成器部署指南

## 概述

这是一个高性能的分布式序列号生成系统，支持Docker和Kubernetes部署。

## 功能特性

- ✅ **多业务类型支持**: ORDER, PAYMENT, REFUND, USER
- ✅ **Set化部署**: 支持多机房部署隔离
- ✅ **压测隔离**: 8000天时间偏移，避免影响生产数据
- ✅ **双数据源**: 主备数据库自动切换
- ✅ **高性能缓冲**: 三级缓存架构
- ✅ **批量生成**: 支持批量序列号生成
- ✅ **健康检查**: 完整的监控和健康检查
- ✅ **水平扩展**: 支持HPA自动扩缩容

## 快速开始

### 1. 本地运行

```bash
# 编译和运行
mvn clean package -DskipTests
java -jar target/sequence-generator-clean-1.0.0.jar

# 访问应用
curl http://localhost:8080/api/v1/sequences/health
```

### 2. Docker部署

```bash
# 构建镜像
docker build -t sequence-generator:latest .

# 使用Docker Compose运行
docker-compose up -d

# 检查状态
docker-compose ps
docker-compose logs -f sequence-generator
```

### 3. Kubernetes部署

```bash
# 进入k8s目录
cd k8s

# 一键部署
./deploy.sh

# 检查部署状态
kubectl get all -n sequence-generator

# 端口转发访问
kubectl port-forward svc/sequence-generator-service 8080:80 -n sequence-generator
```

## API使用示例

### 生成单个序列号

```bash
curl -X POST http://localhost:8080/api/v1/sequences/generate \
  -H "Content-Type: application/json" \
  -d '{
    "businessType": "ORDER",
    "source": "WEB",
    "setId": 1
  }'
```

### 批量生成序列号

```bash
curl -X POST http://localhost:8080/api/v1/sequences/batch \
  -H "Content-Type: application/json" \
  -d '{
    "businessType": "PAYMENT",
    "batchSize": 10,
    "source": "MOBILE"
  }'
```

### 系统管理

```bash
# 系统状态
curl http://localhost:8080/api/v1/admin/status

# 业务类型列表
curl http://localhost:8080/api/v1/admin/business-types

# 数据库健康检查
curl http://localhost:8080/api/v1/admin/health/database

# 切换数据库
curl -X POST http://localhost:8080/api/v1/admin/switch-database
```

## 配置说明

### 环境变量

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| `SEQUENCE_LOAD_TEST_ENABLED` | `true` | 是否启用压测模式 |
| `SEQUENCE_SET_ENABLED` | `true` | 是否启用Set化部署 |
| `SPRING_PROFILES_ACTIVE` | `default` | Spring配置文件 |

### 业务类型配置

| 业务类型 | 代码 | 步长 | 说明 |
|----------|------|------|------|
| ORDER | 1 | 1000 | 订单序列号 |
| PAYMENT | 2 | 500 | 支付序列号 |
| REFUND | 3 | 100 | 退款序列号 |
| USER | 4 | 200 | 用户序列号 |

## 架构设计

### 系统架构

```mermaid
graph TB
    Client[客户端] --> LB[负载均衡器]
    LB --> App1[应用实例1]
    LB --> App2[应用实例2]
    LB --> App3[应用实例3]
    
    App1 --> Buffer1[缓冲区1]
    App2 --> Buffer2[缓冲区2]
    App3 --> Buffer3[缓冲区3]
    
    Buffer1 --> DB1[主数据库]
    Buffer2 --> DB1
    Buffer3 --> DB1
    
    DB1 -.-> DB2[备数据库]
    
    subgraph "监控"
        HPA[水平扩缩容]
        Health[健康检查]
        Metrics[指标监控]
    end
```

### 序列号格式

```
格式: [业务类型码][Set ID][序列值]
示例: 1010000001234 (ORDER业务, Set 1, 序列号1234)
```

### 缓冲区机制

1. **三级缓存**: 应用缓存 → 数据库缓存 → 持久化存储
2. **异步刷新**: 当缓存使用率达到80%时异步刷新
3. **故障降级**: 缓存失败时直接访问数据库

## 运维指南

### 监控指标

- **QPS**: 每秒请求数
- **响应时间**: P99延迟
- **缓存命中率**: 缓冲区命中率
- **数据库连接**: 主备数据库状态
- **错误率**: 失败请求比例

### 故障处理

1. **数据库故障**: 自动切换到备数据库
2. **缓存故障**: 降级到直接数据库访问
3. **高负载**: HPA自动扩容
4. **网络分区**: Set化部署保证可用性

### 扩容策略

```yaml
# HPA配置
minReplicas: 3
maxReplicas: 10
targetCPUUtilization: 70%
targetMemoryUtilization: 80%
```

## 性能测试

### 压测命令

```bash
# 单个序列号生成压测
ab -n 10000 -c 100 -p post_data.json -T application/json \
   http://localhost:8080/api/v1/sequences/generate

# 批量序列号生成压测
ab -n 1000 -c 50 -p batch_data.json -T application/json \
   http://localhost:8080/api/v1/sequences/batch
```

### 性能指标

- **单机QPS**: > 10,000
- **P99延迟**: < 10ms
- **缓存命中率**: > 95%
- **可用性**: 99.9%

## 清理部署

### Docker清理

```bash
docker-compose down -v
docker rmi sequence-generator:latest
```

### Kubernetes清理

```bash
cd k8s
./undeploy.sh
```

## 故障排查

### 常见问题

1. **序列号重复**: 检查数据库同步状态
2. **性能下降**: 检查缓冲区配置和数据库连接
3. **启动失败**: 检查数据库连接和配置文件
4. **内存溢出**: 调整JVM参数和容器资源限制

### 日志查看

```bash
# Docker日志
docker-compose logs -f sequence-generator

# Kubernetes日志
kubectl logs -f deployment/sequence-generator -n sequence-generator

# 应用日志级别
logging.level.com.sequencegen=DEBUG
```

## 联系支持

如有问题，请查看：
- 项目文档: `README.md`
- 系统设计: `SYSTEM_DESIGN.md`
- API文档: `http://localhost:8080/swagger-ui.html`