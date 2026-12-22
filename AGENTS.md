# MathStreak2 开发行为准则

本文件适用于整个 MathStreak2 仓库及其业务子模块。下载的 Agent 设计参考文档只作为参考；本文件与项目代码中的新约束冲突时，以本文件为准。

## 分层边界

- 业务依赖方向固定为 `interface -> application -> domain -> infrastructure`。Agent 允许 `application -> core`。
- `interface` 只处理协议、身份上下文提取、参数格式校验、流式编码和错误转换。
- `application` 负责用例编排、事务边界、收集结果、调用本模块 domain、本模块 Port、其他模块 application 或 Feign。
- `domain` 负责原子业务规则、状态机和不变量。模块内 domain 不得调用 application 或 interface；跨模块能力由 application 编排。
- `infrastructure` 负责数据库、Spring AI、缓存、密钥、外部 HTTP 和其他技术适配。application 不直接依赖具体 infrastructure 类，而是依赖 application Port。
- `core` 只包含 Agent 执行循环、Prompt、上下文预算、压缩、模型/工具推进、结局转换和工具决策；`core.assembler` 可以依赖 application，其他 core 包不得依赖外层。

## 值对象与 assembler

- 每次跨层调用都必须使用接收方的值对象，返回值也必须转换为调用方的值对象；唯一的输入例外是单个标量、ID 或枚举。
- 值对象统一放入各层 `model.<capability>` 子包，Service/Repository 包只保留行为与适配代码。例如 `interfaces.model.session`、`application.model.run`、`domain.model.provider`、`infrastructure.model.approval`、`core.model.tool`。
- DTO、PO、VO、Command、Query、Result、Row、Record、Criteria 以及领域模型都属于值对象；同一层必须按能力归入对应 `model` 子包，不得继续与 Service/Repository 混放。
- 单个值对象只服务一个业务能力，不得把多个不同能力的领域实体、聚合根或输入项塞进同一个类；跨能力用例只收集各能力自己的只读结果，必要时由 interface assembler 组装既有响应。
- 传输值对象使用普通类加必要的 Lombok 注解，不使用 `record`；`record` 只允许用于外部配置属性。
- 每个跨层转换必须有 MapStruct assembler：`interface` 负责 interface/application，`application` 负责 application/domain，`domain` 负责 domain/infrastructure，`infrastructure` 负责 infrastructure/外部类型，`core.assembler` 负责 application/core。
- 优先使用同名字段、嵌套对象、集合和 MapStruct 隐式转换。`@Mapping` 只用于改名、忽略系统/敏感字段、固定协议值或真实格式差异；业务判断不能放进 assembler 表达式。
- 新增或修改的 assembler 默认 `unmappedTargetPolicy = ReportingPolicy.ERROR`。core assembler 使用 default component model，以保持核心运行时无 Spring 依赖。

## 业务实现

- application 不保存跨请求的业务细节；不直接读写 Mapper、Row、Spring AI Session 或安全上下文 ThreadLocal。
- domain 服务按 application 目标拆分为原子业务操作；application 负责组合这些操作并保证事务顺序。
- 同一个模块的封闭枚举可以作为跨层语义类型保留在模块共享包，不按层复制；仅属于单一层或单一能力的枚举放入该层 `model.<capability>`。动态编码、权限码和角色码仍为 `String`。
- Spring MVC/WebFlux/MyBatis/SSE 固定回调签名可以例外，但方法内部必须先组装本层值对象再调用下一层。
- 不主动补充模块定义之外的业务功能。需要新增能力时先提出明确问题。
- 自定义 tools、MCP、子代理和工具循环扩展在本轮保持暂缓。

## 提交前检查

- 新代码必须有对应 assembler 或明确的域内对象转换说明。
- 编译必须通过 MapStruct 的未映射字段检查。
- 运行受影响模块的单元测试和 ArchUnit 测试。
- 保持现有 HTTP/JSON、错误码、数据库表结构和前端契约不变，除非任务明确要求变更。
