# 测试指南

## 测试概述

本项目包含完整的单元测试和集成测试，确保代码质量和功能正确性。

## 测试结构

```
src/test/java/com/sequencegen/
├── core/                           # 核心组件测试
│   ├── SequenceBufferTest.java     # 缓存组件测试
│   └── SequenceManagerTest.java    # 序列管理器测试
├── service/                        # 服务层测试
│   ├── SequenceGeneratorServiceTest.java  # 主要业务逻辑测试
│   └── BusinessTypeServiceTest.java       # 业务类型服务测试
├── controller/                     # 控制器测试
│   ├── SequenceControllerTest.java # REST API测试
│   └── AdminControllerTest.java    # 管理接口测试
├── repository/                     # 数据访问层测试
│   └── SequenceRepositoryTest.java # 数据库操作测试
├── util/                          # 工具类测试
│   ├── LoadTestUtilsTest.java     # 压测工具测试
│   └── SetUtilsTest.java          # Set工具测试
├── config/                        # 配置测试
│   └── DatabaseConfigTest.java    # 数据库配置测试
├── entity/                        # 实体测试
│   └── SequenceEntityTest.java    # 实体类测试
├── integration/                   # 集成测试
│   └── SequenceGeneratorIntegrationTest.java
└── SequenceGeneratorApplicationTests.java  # 应用启动测试
```

## 测试类型

### 1. 单元测试 (Unit Tests)

#### 核心组件测试
- **SequenceBufferTest**: 测试多级缓存机制
  - 缓存创建和获取
  - 并发访问安全性
  - 缓存刷新机制
  - 缓存耗尽处理

- **SequenceManagerTest**: 测试序列管理器
  - 数据库故障切换
  - 序列范围分配
  - 健康检查
  - 并发创建处理

#### 服务层测试
- **SequenceGeneratorServiceTest**: 测试主要业务逻辑
  - 序列生成流程
  - 业务类型验证
  - 批量生成
  - 异常处理

- **BusinessTypeServiceTest**: 测试业务类型管理
  - 配置加载
  - 类型查询
  - 大小写不敏感
  - 边界条件处理

#### 控制器测试
- **SequenceControllerTest**: 测试REST API
  - 请求参数验证
  - 响应格式验证
  - 错误处理
  - 批量请求处理

- **AdminControllerTest**: 测试管理接口
  - 系统状态查询
  - 数据库切换
  - 健康检查
  - 配置查询

#### 工具类测试
- **LoadTestUtilsTest**: 测试压测工具
  - 时间偏移计算
  - 环境检测
  - 格式化输出

- **SetUtilsTest**: 测试Set工具
  - 源码映射
  - Set ID计算
  - 哈希分布
  - 参数验证

### 2. 集成测试 (Integration Tests)

#### 完整流程测试
- **SequenceGeneratorIntegrationTest**: 端到端测试
  - 完整序列生成流程
  - 并发访问测试
  - 数据库切换测试
  - 批量处理测试
  - 不同业务类型测试

#### 数据访问测试
- **SequenceRepositoryTest**: 数据库操作测试
  - CRUD操作
  - 原子更新
  - 唯一约束
  - 查询功能

## 运行测试

### 运行所有测试
```bash
mvn test
```

### 运行特定测试类
```bash
mvn test -Dtest=SequenceGeneratorServiceTest
```

### 运行特定测试方法
```bash
mvn test -Dtest=SequenceGeneratorServiceTest#shouldGenerateSequenceSuccessfully
```

### 运行集成测试
```bash
mvn test -Dtest=*IntegrationTest
```

### 生成测试报告
```bash
mvn surefire-report:report
```

## 测试配置

### 测试环境配置
- `application-test.yml`: 基础测试配置
- `application-integration.yml`: 集成测试配置

### 测试数据库
- 使用H2内存数据库
- 每个测试类独立的数据库实例
- 自动创建和清理表结构

### Mock配置
- 使用Mockito进行单元测试Mock
- 使用@MockBean进行Spring Boot集成测试Mock

## 测试覆盖率

### 目标覆盖率
- 行覆盖率: >90%
- 分支覆盖率: >85%
- 方法覆盖率: >95%

### 生成覆盖率报告
```bash
mvn jacoco:report
```

报告位置: `target/site/jacoco/index.html`

## 测试最佳实践

### 1. 测试命名
- 使用描述性的测试方法名
- 使用@DisplayName注解提供清晰的测试描述
- 遵循`should[ExpectedBehavior]When[StateUnderTest]`模式

### 2. 测试结构
- 使用Given-When-Then结构
- 每个测试方法只测试一个功能点
- 测试数据独立，避免测试间依赖

### 3. 断言
- 使用具体的断言方法
- 提供清晰的错误消息
- 验证所有重要的输出

### 4. Mock使用
- 只Mock外部依赖
- 验证Mock的交互
- 使用合理的Mock数据

## 性能测试

### 并发测试
- 测试多线程并发访问
- 验证线程安全性
- 测试高并发场景下的性能

### 压力测试
- 大批量序列生成测试
- 缓存性能测试
- 数据库连接池测试

## 故障测试

### 数据库故障
- 主数据库故障切换测试
- 备数据库故障测试
- 数据库连接超时测试

### 网络故障
- 网络中断恢复测试
- 超时处理测试

## 测试数据管理

### 测试数据隔离
- 每个测试使用独立的数据
- 测试后自动清理数据
- 避免测试数据污染

### 测试数据生成
- 使用工厂模式生成测试数据
- 提供多种测试场景的数据
- 支持边界值测试

## 持续集成

### CI/CD集成
- 每次提交自动运行测试
- 测试失败阻止部署
- 生成测试报告和覆盖率报告

### 测试环境
- 开发环境: 快速反馈
- 集成环境: 完整测试
- 预生产环境: 性能测试

## 故障排查

### 常见问题
1. **测试数据库连接失败**
   - 检查H2数据库配置
   - 确认测试配置文件正确

2. **Mock对象行为不符合预期**
   - 检查Mock配置
   - 验证Mock方法调用

3. **并发测试不稳定**
   - 增加适当的等待时间
   - 检查线程同步机制

### 调试技巧
- 使用@Sql注解准备测试数据
- 使用@DirtiesContext重置Spring上下文
- 启用SQL日志查看数据库操作

## 测试维护

### 定期维护
- 定期更新测试数据
- 清理过时的测试用例
- 优化测试性能

### 测试重构
- 提取公共测试工具
- 简化复杂的测试逻辑
- 提高测试可读性