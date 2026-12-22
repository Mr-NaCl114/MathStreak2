# MathStreak2 分层与值对象规范

## 依赖矩阵

| 来源 | 允许依赖 | 禁止依赖 |
|---|---|---|
| interface | application、interface 自身 DTO、固定框架类型 | 直接业务流程、Mapper、Spring AI 模型 |
| application | domain、core、application Port、其他模块 application/Feign | interface DTO、具体 Mapper、Spring AI/数据库实现 |
| domain | 自身领域、自身 infrastructure 仓库、领域 Port | 本模块 application/interface、其他模块 domain |
| infrastructure | domain、application Port、core SPI、外部 SDK | 反向调用 application 业务方法 |
| core engine/model/context | JDK、core 自身类型、必要的标注库 | Spring AI、JDBC、application、domain、interface |
| core.assembler | core 自身类型、application 类型 | infrastructure、interface |

跨模块调用统一从 application 发起。同进程优先使用对方 application 契约；远程模块优先使用 Feign/API。domain 不直接引用其他模块实现，必要时通过本模块定义的能力接口由 infrastructure 适配。

## 值对象位置

- `interfaces.model.<capability>`：HTTP/SSE/内部 API 请求、响应、View、Input 和传输 DTO。
- `application.model.<capability>`：application 的 Command、Query、Result 以及 Port 使用的值对象。
- `domain.model.<capability>`：领域实体、聚合、领域命令/查询/结果以及仅供领域层或单一能力使用的枚举。
- `infrastructure.model.<capability>`：数据库 PO/Row/Record、Criteria、Write/Query 和外部协议模型。
- `core.model.<capability>`：`context`、`engine`、`event`、`model`、`tool` 等核心值对象。

值对象不跨层复用。即使字段相同，也要在接收层拥有自己的类型。只有单个标量、ID 或枚举可以跳过包装。

Service、Repository、Controller、Assembler、Mapper 等行为或适配类不得与值对象混放。新增值对象必须先选择所属层，再按业务能力放入该层的 `model.<capability>` 子包；不能因为类是单次使用而直接放入 Service 或 Repository 包。

跨层共享的封闭枚举保留在模块共享包或共享模型中，不按层复制；例如 Gateway 的 `SubjectType`。其他值对象仍遵守按层、按能力进入 `model.<capability>` 的规则。

单个值对象不得聚合多个不同业务能力的领域实体、聚合根或无关输入。需要跨能力读取时，各能力只返回自己的只读结果；只有接口响应为了维持既有 API 结构时，才由 interface assembler 组合对应能力的展示值对象，且不得把领域实体直接作为响应字段。

## MapStruct 约定

```java
@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ExampleAssembler {
    ExampleResult toResult(ExampleDomain source);
}
```

同名字段、嵌套对象、集合和相同枚举由 MapStruct 自动生成。字段改名、忽略敏感/系统字段、固定协议值或真实格式差异才使用 `@Mapping`。默认值、状态推进、权限判断和密钥处理必须在业务方法中完成。

core 中引用 application 的 assembler 使用 default component model；application 通过基础设施配置注册或获取生成的 mapper，不把 Spring 注解带入 core 的其他包。

## 框架边界

Controller 的多注解 HTTP 参数、GlobalFilter 的 `filter(ServerWebExchange, GatewayFilterChain)`、SSE 回调和异常处理方法可以保留框架签名。适配方法内部应先创建本层 `...Input`，再通过 assembler 转成 application 值对象。

MyBatis Mapper 是持久化框架入口，保留框架要求的参数签名；业务仓储边界仍使用 infrastructure 值对象。数据库表名、SQL 语义和 Flyway 历史不能因分层重构而改变。

## 自动化边界

每个有实际业务代码的模块应使用 ArchUnit 检查：

- 层级依赖方向；
- domain 不含 MyBatis 注解；
- Mapper 只在 `infrastructure.repo.mapper`；
- 公开业务方法在非单标量输入时使用本层值对象；
- application 不依赖 interface 或具体 infrastructure；
- core 除 `core.assembler` 外不依赖外层或 Spring AI。

固定框架回调、MyBatis Mapper 和 MapStruct assembler 的例外集中在架构测试中登记，不在实现中隐式绕过。
