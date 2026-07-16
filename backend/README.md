<img src="https://foruda.gitee.com/images/1679673773341074847/178e8451_1766278.png" width="50%" height="50%">
<div style="height: 10px; clear: both;"></div>

- - -
## 平台简介

[![码云Gitee](https://gitee.com/dromara/RuoYi-Vue-Plus/badge/star.svg?theme=blue)](https://gitee.com/dromara/RuoYi-Vue-Plus)
[![GitHub](https://img.shields.io/github/stars/dromara/RuoYi-Vue-Plus.svg?style=social&label=Stars)](https://github.com/dromara/RuoYi-Vue-Plus)
[![Star](https://gitcode.com/dromara/RuoYi-Vue-Plus/star/badge.svg)](https://gitcode.com/dromara/RuoYi-Vue-Plus)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://gitee.com/dromara/RuoYi-Vue-Plus/blob/5.X/LICENSE)
[![使用IntelliJ IDEA开发维护](https://img.shields.io/badge/IntelliJ%20IDEA-提供支持-blue.svg)](https://www.jetbrains.com/?from=RuoYi-Vue-Plus)
<br>
[![RuoYi-Vue-Plus](https://img.shields.io/badge/RuoYi_Vue_Plus-5.5.2-success.svg)](https://gitee.com/dromara/RuoYi-Vue-Plus)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-blue.svg)]()
[![JDK-17](https://img.shields.io/badge/JDK-17-green.svg)]()
[![JDK-21](https://img.shields.io/badge/JDK-21-green.svg)]()

> Dromara RuoYi-Vue-Plus 是重写 RuoYi-Vue 针对 `分布式集群与多租户` 场景全方位升级(不兼容原框架)

> 项目代码、文档 均开源免费可商用 遵循开源协议在项目中保留开源协议文件即可<br>
活到老写到老 为兴趣而开源 为学习而开源 为让大家真正可以学到技术而开源

> 系统演示: [传送门](https://plus-doc.dromara.org/#/common/demo_system)

> 官方前端项目地址: [gitee](https://gitee.com/JavaLionLi/plus-ui) - [github](https://github.com/JavaLionLi/plus-ui) - [gitcode](https://gitcode.com/dromara/plus-ui)<br>
> 成员前端项目地址: 基于vben5 [ruoyi-plus-vben5](https://gitee.com/dapppp/ruoyi-plus-vben5)<br>
> 成员前端项目地址: 基于soybean [ruoyi-plus-soybean](https://gitee.com/xlsea/ruoyi-plus-soybean)<br>
> 成员项目地址: 删除多租户与工作流 [RuoYi-Vue-Plus-Single](https://gitee.com/ColorDreams/RuoYi-Vue-Plus-Single)<br>

> 文档地址: [plus-doc](https://plus-doc.dromara.org) 国内加速: [plus-doc.top](https://plus-doc.top)

## 赞助商

MaxKey 业界领先单点登录产品 - https://gitee.com/dromara/MaxKey <br>
CCFlow 驰聘低代码-流程-表单 - https://gitee.com/opencc/RuoYi-JFlow <br>
数舵科技 软件定制开发APP小程序等 - http://www.shuduokeji.com/ <br>
引迈信息 软件开发平台 - https://www.jnpfsoft.com/index.html?from=plus-doc <br>
<font color="red">**启山商城系统 多租户商城源码可免费商用可二次开发 - https://www.73app.cn/** </font><br>
Mall4J 高质量Java商城系统 - https://www.mall4j.com/cn/?statId=11 <br>
aizuda flowlong 工作流 - https://gitee.com/aizuda/flowlong <br>
Ruoyi-Plus-Uniapp - https://ruoyi.plus <br>
Topiam IAM/IDaaS身份管理平台 - https://www.topiam.cn/ <br>

[如何成为赞助商 加群联系作者详谈 每日PV2500-3000 IP1700-2500](https://plus-doc.dromara.org/#/common/add_group)

# 本框架与RuoYi的功能差异

| 功能          | 本框架                                                                                                               | RuoYi                                                                              |
|-------------|-------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------|
| 前端项目        | 采用 Vue3 + TS + ElementPlus 重写                                                                                     | 基于Vue2/Vue3 + JS                                                                   | 
| 后端项目结构      | 采用插件化 + 扩展包形式 结构解耦 易于扩展                                                                                           | 模块相互注入耦合严重难以扩展                                                                     | 
| 后端代码风格      | 严格遵守Alibaba规范与项目统一配置的代码格式化                                                                                        | 代码书写与常规结构不同阅读障碍大                                                                   |
| Web容器       | 采用 Undertow 基于 XNIO 的高性能容器                                                                                        | 采用 Tomcat                                                                          |
| 权限认证        | 采用 Sa-Token、Jwt 静态使用功能齐全 低耦合 高扩展                                                                                  | Spring Security 配置繁琐扩展性极差                                                          |
| 权限注解        | 采用 Sa-Token 支持注解 登录校验、角色校验、权限校验、二级认证校验、HttpBasic校验、忽略校验<br/>角色与权限校验支持多种条件 如 `AND` `OR` 或 `权限 OR 角色` 等复杂表达式        | 只支持是否存在匹配                                                                          |
| 三方鉴权        | 采用 JustAuth 第三方登录组件 支持微信、钉钉等数十种三方认证                                                                               | 无                                                                                  |
| 关系数据库支持     | 原生支持 MySQL、Oracle、PostgreSQL、SQLServer<br/>可同时使用异构切换(支持其他 mybatis-plus 支持的所有数据库 只需要增加jdbc依赖即可使用 达梦金仓等均有成功案例)      | 支持 Mysql、Oracle 不支持同时使用、不支持异构切换                                                    |
| 缓存数据库       | 支持 Redis 5-7 支持大部分新功能特性 如 分布式限流、分布式队列                                                                             | Redis 简单 get set 支持                                                                |
| Redis客户端    | 采用 Redisson Redis官方推荐 基于Netty的客户端工具<br/>支持Redis 90%以上的命令 底层优化规避很多不正确的用法 例如: keys被转换为scan<br/>支持单机、哨兵、单主集群、多主集群等模式 | Lettuce + RedisTemplate 支持模式少 工具使用繁琐<br/>连接池采用 common-pool Bug多经常性出问题              |
| 缓存注解        | 采用 Spring-Cache 注解 对其扩展了实现支持了更多功能<br/>例如 过期时间 最大空闲时间 组最大长度等 只需一个注解即可完成数据自动缓存                                      | 需手动编写Redis代码逻辑                                                                     |
| ORM框架       | 采用 Mybatis-Plus 基于对象几乎不用写SQL全java操作 功能强大插件众多<br/>例如多租户插件 分页插件 乐观锁插件等等                                             | 采用 Mybatis 基于XML需要手写SQL                                                            |
| SQL监控       | 采用 p6spy 可输出完整SQL与执行时间监控                                                                                          | log输出 需手动拼接sql与参数无法快速查看调试问题                                                        |
| 数据分页        | 采用 Mybatis-Plus 分页插件<br/>框架对其进行了扩展 对象化分页对象 支持多种方式传参 支持前端多排序 复杂排序                                                  | 采用 PageHelper 仅支持单查询分页 参数只能从param传 只能单排序 功能扩展性差 体验不好                               |
| 数据权限        | 采用 Mybatis-Plus 插件 自行分析拼接SQL 无感式过滤<br/>只需为Mapper设置好注解条件 支持多种自定义 不限于部门角色                                           | 采用 注解+aop 实现 基于部门角色 生成的sql兼容性差 不支持其他业务扩展<br/>生成sql后需手动拼接到具体业务sql上 对于多个Mapper查询不起作用 |
| 数据脱敏        | 采用 注解 + jackson 序列化期间脱敏 支持不同模块不同的脱敏条件<br/>支持多种策略 如身份证、手机号、地址、邮箱、银行卡等 可自行扩展                                        | 无                                                                                  |
| 数据加解密       | 采用 注解 + mybatis 拦截器 对存取数据期间自动加解密<br/>支持多种策略 如BASE64、AES、RSA、SM2、SM4等                                              | 无                                                                                  |
| 接口传输加密      | 采用 动态 AES + RSA 加密请求 body 每一次请求秘钥都不同大幅度降低可破解性                                                                     | 无                                                                                  |
| 数据翻译        | 采用 注解 + jackson 序列化期间动态修改数据 数据进行翻译<br/>支持多种模式: `映射翻译` `直接翻译` `其他扩展条件翻译` 接口化两步即可完成自定义扩展 内置多种翻译实现                   | 无                                                                                  |
| 多数据源框架      | 采用 dynamic-datasource 支持市面大部分数据库<br/>通过yml配置即可动态管理异构不同种类的数据库 也可通过前端页面添加数据源<br/>支持spel表达式从请求头参数等条件切换数据源            | 基于 druid 手动编写代码配置数据源 配置繁琐 支持性差                                                     |
| 多数据源事务      | 采用 dynamic-datasource 支持多数据源不同种类的数据库事务回滚                                                                          | 不支持                                                                                |
| 数据库连接池      | 采用 HikariCP Spring官方内置连接池 配置简单 以性能与稳定性闻名天下                                                                        | 采用 druid bug众多 社区维护差 活跃度低 配置众多繁琐性能一般                                               |
| 数据库主键       | 采用 雪花ID 基于时间戳的 有序增长 唯一ID 再也不用为分库分表 数据合并主键冲突重复而发愁                                                                  | 采用 数据库自增ID 支持数据量有限 不支持多数据源主键唯一                                                     |
| WebSocket协议 | 基于 Spring 封装的 WebSocket 协议 扩展了Token鉴权与分布式会话同步 不再只是基于单机的废物                                                         | 无                                                                                  |
| SSE推送       | 采用 Spring SSE 实现 扩展了Token鉴权与分布式会话同步                                                                               | 无                                                                                  |
| 序列化         | 采用 Jackson Spring官方内置序列化 靠谱!!!                                                                                    | 采用 fastjson bugjson 远近闻名                                                           | 
| 分布式幂等       | 参考美团GTIS防重系统简化实现(细节可看文档)                                                                                          | 手动编写注解基于aop实现                                                                      |
| 分布式锁        | 采用 Lock4j 底层基于 Redisson                                                                                           | 无                                                                                  |
| 分布式任务调度     | 采用 SnailJob 天生支持分布式 统一的管理中心 支持多种数据库 支持分片重试DAG任务流等                                                                 | 采用 Quartz 基于数据库锁性能差 集群需要做很多配置与改造                                                   | 
| 文件存储        | 采用 Minio 分布式文件存储 天生支持多机、多硬盘、多分片、多副本存储<br/>支持权限管理 安全可靠 文件可加密存储                                                     | 采用 本机文件存储 文件裸漏 易丢失泄漏 不支持集群有单点效应                                                    |
| 云存储         | 采用 AWS S3 协议客户端 支持 七牛、阿里、腾讯 等一切支持S3协议的厂家                                                                          | 不支持                                                                                |
| 短信          | 采用 sms4j 短信融合包 支持数十种短信厂家 只需在yml配置好厂家密钥即可使用 可多厂家共用                                                                 | 不支持                                                                                |
| 邮件          | 采用 mail-api 通用协议支持大部分邮件厂商                                                                                         | 不支持                                                                                |
| 接口文档        | 采用 SpringDoc、javadoc 无注解零入侵基于java注释<br/>只需把注释写好 无需再写一大堆的文档注解了                                                     | 采用 Springfox 已停止维护 需要编写大量的注解来支持文档生成                                                | 
| 校验框架        | 采用 Validation 支持注解与工具类校验 注解支持国际化                                                                                  | 仅支持注解 且注解不支持国际化                                                                    |
| Excel框架     | 采用 FastExcel(原Alibaba EasyExcel) 基于插件化<br/>框架对其增加了很多功能 例如 自动合并相同内容 自动排列布局 字典翻译等                                   | 基于 POI 手写实现 功能有限 复杂 扩展性差                                                           |
| 工作流支持       | 支持各种复杂审批 转办 委派 加减签 会签 或签 票签 等功能                                                                                   | 无                                                                                  |
| 工具类框架       | 采用 Hutool、Lombok 上百种工具覆盖90%的使用需求 基于注解自动生成 get set 等简化框架大量代码                                                       | 手写工具稳定性差易出问题 工具数量有限 代码臃肿需自己手写 get set 等                                            | 
| 监控框架        | 采用 SpringBoot-Admin 基于SpringBoot官方 actuator 探针机制<br/>实时监控服务状态 框架还为其扩展了在线日志查看监控                                    | 无                                                                                  | 
| 链路追踪        | 采用 Apache SkyWalking 还在为请求不知道去哪了 到哪出了问题而烦恼吗<br/>用了它即可实时查看请求经过的每一处每一个节点                                            | 无                                                                                  |
| 代码生成器       | 只需设计好表结构 一键生成所有crud代码与页面<br/>降低80%的开发量 把精力都投入到业务设计上<br/>框架为其适配MP、SpringDoc规范化代码 同时支持动态多数据源代码生成                    | 代码生成原生结构 只支持单数据源生成                                                                 |
| 部署方式        | 支持 Docker 编排 一键搭建所有环境 让开发人员从此不再为搭建环境而烦恼                                                                           | 原生jar部署 其他环境需手动下载安装 自行搭建                                                           | 
| 项目路径修改      | 提供详细的修改方案文档 并为其做了一些改动 非常简单即可修改成自己想要的                                                                              | 需要做很多改造 文档说明有限                                                                     |
| 国际化         | 基于请求头动态返回不同语种的文本内容 开发难度低 有对应的工具类 支持大部分注解内容国际化                                                                     | 只提供基础功能 其他需自行编写扩展                                                                  |
| 代码单例测试      | 提供单例测试 使用方式编写方法与maven多环境单测插件                                                                                      | 只提供基础功能 其他需自行编写扩展                                                                  |
| Demo案例      | 提供框架功能的实际使用案例 单独一个模块提供了很多很全                                                                                       | 无                                                                                  |


## 本框架与RuoYi的业务差异

| 业务     | 功能说明                                                                 | 本框架 | RuoYi            |
|--------|----------------------------------------------------------------------|-----|------------------|
| 租户管理   | 系统内租户的管理 如:租户套餐、过期时间、用户数量、企业信息等                                      | 支持  | 无                |
| 租户套餐管理 | 系统内租户所能使用的套餐管理 如:套餐内所包含的菜单等                                          | 支持  | 无                |
| 客户端管理  | 系统内对接的所有客户端管理 如: pc端、小程序端等<br>支持动态授权登录方式 如: 短信登录、密码登录等 支持动态控制token时效 | 支持  | 无                |
| 用户管理   | 用户的管理配置 如:新增用户、分配用户所属部门、角色、岗位等                                       | 支持  | 支持               |
| 部门管理   | 配置系统组织机构（公司、部门、小组） 树结构展现支持数据权限                                       | 支持  | 支持               |
| 岗位管理   | 配置系统用户所属担任职务                                                         | 支持  | 支持               |
| 菜单管理   | 配置系统菜单、操作权限、按钮权限标识等                                                  | 支持  | 支持               |
| 角色管理   | 角色菜单权限分配、设置角色按机构进行数据范围权限划分                                           | 支持  | 支持               |
| 字典管理   | 对系统中经常使用的一些较为固定的数据进行维护                                               | 支持  | 支持               |
| 参数管理   | 对系统动态配置常用参数                                                          | 支持  | 支持               |
| 通知公告   | 系统通知公告信息发布维护                                                         | 支持  | 支持               |
| 操作日志   | 系统正常操作日志记录和查询 系统异常信息日志记录和查询                                          | 支持  | 支持               |
| 登录日志   | 系统登录日志记录查询包含登录异常                                                     | 支持  | 支持               |
| 文件管理   | 系统文件展示、上传、下载、删除等管理                                                   | 支持  | 无                |
| 文件配置管理 | 系统文件上传、下载所需要的配置信息动态添加、修改、删除等管理                                       | 支持  | 无                |
| 在线用户管理 | 已登录系统的在线用户信息监控与强制踢出操作                                                | 支持  | 支持               |
| 定时任务   | 运行报表、任务管理(添加、修改、删除)、日志管理、执行器管理等                                      | 支持  | 仅支持任务与日志管理       |
| 代码生成   | 多数据源前后端代码的生成（java、html、xml、sql）支持CRUD下载                              | 支持  | 仅支持单数据源          |
| 系统接口   | 根据业务代码自动生成相关的api接口文档                                                 | 支持  | 支持               |
| 服务监控   | 监视集群系统CPU、内存、磁盘、堆栈、在线日志、Spring相关配置等                                  | 支持  | 仅支持单机CPU、内存、磁盘监控 |
| 缓存监控   | 对系统的缓存信息查询，命令统计等。                                                    | 支持  | 支持               |
| 使用案例   | 系统的一些功能案例                                                            | 支持  | 不支持              |

## 参考文档

使用框架前请仔细阅读文档重点注意事项
<br>
>[初始化项目 必看](https://plus-doc.dromara.org/#/ruoyi-vue-plus/quickstart/init)
>>[https://plus-doc.dromara.org/#/ruoyi-vue-plus/quickstart/init](https://plus-doc.dromara.org/#/ruoyi-vue-plus/quickstart/init)
>
>[专栏与视频 入门必看](https://plus-doc.dromara.org/#/common/column)
>>[https://plus-doc.dromara.org/#/common/column](https://plus-doc.dromara.org/#/common/column)
>
>[部署项目 必看](https://plus-doc.dromara.org/#/ruoyi-vue-plus/quickstart/deploy)
>>[https://plus-doc.dromara.org/#/ruoyi-vue-plus/quickstart/deploy](https://plus-doc.dromara.org/#/ruoyi-vue-plus/quickstart/deploy)
>
>[如何加群](https://plus-doc.dromara.org/#/common/add_group)
>>[https://plus-doc.dromara.org/#/common/add_group](https://plus-doc.dromara.org/#/common/add_group)
>
>[参考文档 Wiki](https://plus-doc.dromara.org)
>>[https://plus-doc.dromara.org](https://plus-doc.dromara.org)

## 软件架构图

![Plus部署架构图](https://foruda.gitee.com/images/1678981882624240692/ae2a3f3e_1766278.png "Plus部署架构图.png")

## 如何参与贡献

[参与贡献的方式 https://plus-doc.dromara.org/#/common/contribution](https://plus-doc.dromara.org/#/common/contribution)

## 捐献作者
作者为兼职做开源,平时还需要工作,如果帮到了您可以请作者吃个盒饭  
<img src="https://foruda.gitee.com/images/1678975784848381069/d8661ed9_1766278.png" width="300px" height="450px" />
<img src="https://foruda.gitee.com/images/1678975801230205215/6f96229d_1766278.png" width="300px" height="450px" />

## 演示图例

|                                                                                            |                                                                                            |
|--------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------|
| ![输入图片说明](https://foruda.gitee.com/images/1680077524361362822/270bb429_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680077619939771291/989bf9b6_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680077681751513929/1c27c5bd_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680077721559267315/74d63e23_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680077765638904515/1b75d4a6_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078026375951297/eded7a4b_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078237104531207/0eb1b6a7_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078254306078709/5931e22f_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078287971528493/0b9af60a_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078308138770249/8d3b6696_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078352553634393/db5ef880_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078378238393374/601e4357_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078414983206024/2aae27c1_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078446738419874/ecce7d59_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078475971341775/149e8634_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078491666717143/3fadece7_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078558863188826/fb8ced2a_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078574561685461/ae68a0b2_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078594932772013/9d8bfec6_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078626493093532/fcfe4ff6_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078643608812515/0295bd4f_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078685196286463/d7612c81_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078703877318597/56fce0bc_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078716586545643/b6dbd68f_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078734103217688/eb1e6aa6_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078759131415480/73c525d8_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078779416197879/75e3ed02_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078802329118061/77e10915_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078893627848351/34a1c342_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078928175016986/f126ec4a_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680078941718318363/b68a0f72_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680078963175518631/3bb769a1_1766278.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1735829153637063344/3c21fd4c_1419627.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1735829181303499815/4522cefa_1419627.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1735829377205259767/76a705d7_1419627.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1722959592856812900/e2d0d342_1419627.png "屏幕截图") |
| ![输入图片说明](https://foruda.gitee.com/images/1680079274333484664/4dfdc7c0_1766278.png "屏幕截图") | ![输入图片说明](https://foruda.gitee.com/images/1680079290467458224/d6715fcf_1766278.png "屏幕截图") |
## 本仓库扩展：科研模块（rpm）与本机分库

- **登录与接口加密（dev）**：`application-dev.yml` 中可将 **`api-decrypt.enabled`** 设为 `false` 便于脚本明文登录；前端仍可能发送加密 body，后端 `AuthController` 已对 `/auth/login` 做明文/密文兼容。详见 `docs/rpm_session_handoff.md`「运维速查」与「登录接口兼容 dev」小节。
- **科研业务库**：在 `application-dev.yml` / `application-prod.yml` 中已配置动态数据源名称 **`slave`**，指向库 **`rpm_research_project`**（可按环境修改主机、账号密码）。`org.dromara.rpm.mapper` 下 Mapper 已标注 **`@DS("slave")`**，系统表仍在主库 **`master`**。
- **申报计划 / 申报规则**：后端接口前缀分别为 `/rpm/apply/plan`、`/rpm/apply/rule`；前端页面为 `plus-ui-ts/src/views/rpm/apply/plan/index.vue` 与 `rpm/apply/rule/index.vue`。执行 `script/sql/rpm_plan_rule_menu_dict.sql` 写入菜单与字典后，在「角色管理」中为相应角色分配菜单权限即可使用。
- **在研里程碑管理**：后端接口前缀为 `/rpm/project/milestone`，已统一接入“仅在研项目可维护”校验。执行 `script/sql/rpm_milestone_menu_patch.sql` 可一次性补齐字典、菜单与按钮权限（`rpm:milestone:*`）。
- **在研预算执行管理**：后端接口前缀为 `/rpm/project/budgetExecution`，同样接入“仅在研项目可维护”校验。执行 `script/sql/rpm_budget_execution_menu_patch.sql` 可补齐预算执行菜单与按钮权限（`rpm:budgetExec:*`）。
- **在研成果登记**：后端接口前缀为 `/rpm/project/achievement`，同样接入“仅在研项目可维护”校验。执行 `script/sql/rpm_achievement_menu_patch.sql` 可补齐成果类型字典、菜单与按钮权限（`rpm:achievement:*`）。
- **角色权限上线顺序**：先跑 workflow 权限补丁，再跑 `rpm_role_permission_bind_patch.sql`（勿只跑 bind 导致待办按钮缺失）；核对清单见 `docs/rpm_role_permission_matrix.md`「上线前核对」。

## 本仓库 AI 协作补充（Cursor Subagent + Rules 兜底）

### Skills 部署（主路径）

- 已新增项目级技能：`.cursor/skills/rpm-support-handoff-agent/SKILL.md`
- 配套文件：
  - `reference.md`（模板与参考）
  - `examples.md`（场景化示例）
- 适用场景：非核心业务逻辑编写工作（会话交接摘要更新、主 agent 分工拆解、跨会话上下文续接）
- 建议用法：当需要“整理进度、生成交接、拆分子任务”时优先触发该技能；核心业务代码实现仍由主 agent 承担

### Rules 兜底（备用路径，100% 可靠）

- 已新增项目级规则：`.cursor/rules/rpm-support-handoff.mdc`
- 作用：在 skills 未被 Cursor 识别时的强制兜底，保证同样的触发与输出格式
- 触发词：续接会话 / 交接总结 / 会话摘要 / 拆任务 / 分配工作 / 主 agent 协助
- 使用方式：以上述中文口令输入到 Cursor 聊天框，将按固定模板输出结构化结果

## 本仓库 RPM（科研项目管理）扩展说明

- **项目组主要成员**：随项目申报表单保存至表 `rpm_project_member`，`member_role = DECL` 表示《科研项目申报表》中的手工填写行；`GET /rpm/project/{id}` 与新增/修改项目请求体中的 `memberList` 字段与之一致。
- **数据库**：全新初始化执行 `script/sql/rpm_research_project.sql` 即可；若库中已是旧版 `rpm_project_member`（仅 `user_id`+角色），请再执行 `script/sql/rpm_project_member_decl_fields_patch.sql`。
- **详细交接**：见 `docs/rpm_session_handoff.md`。

### RPM 联调顺序（环境基线 + 门禁）

1. 主库（如 `ry_vue_5.x`）按需执行：`script/sql/rpm_workflow_task_permission_patch.sql` → `rpm_role_permission_bind_patch.sql` → `rpm_permission_consistency_check.sql`（只读核验）。
2. **P0 门禁**（密码用环境变量，勿写入仓库）：

```powershell
cd RuoYi-Vue-Plus-5.X
$env:RPM_MYSQL_PWD = '<主库密码>'
.\script\shell\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project'
```

后端未启动时仅验证数据库可加上 `-SkipHttp`。可选 `-Phase1RoleGate`（须先灌种子用户，见 `docs/rpm_lifecycle_acceptance.md` §2.3）。

运行打包后的 `ruoyi-admin.jar` 时须使用 **JDK 21+**（与 Maven 编译一致）。若系统默认 Java 较旧，请显式指定，例如：`D:\Jdk\graalvm-jdk-21.0.10+8.1\bin\java.exe -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev`。

3. **阶段二 HTTP 脚本**（须 dev 明文登录、流程已发布）：`rpm_phase2_e2e_submit_http.ps1`、`rpm_phase2_e2e_workflow_http.ps1`、`rpm_phase2_e2e_change_workflow_http.ps1`，说明见 `docs/rpm_lifecycle_acceptance.md` §7.4～§7.5.1。

### RPM 发版检查清单（发布就绪）

发版前按顺序执行（详细命令与故障速查见 [`docs/rpm_p0_runbook.md`](docs/rpm_p0_runbook.md)）：

1. [`docs/rpm_lifecycle_acceptance.md`](docs/rpm_lifecycle_acceptance.md) §2.4 复制检查表
2. `rpm_p0_guard.ps1` 全量 **exit 0**
3. `rpm_api_serial_acceptance.ps1` 全量（非 QuickMode）**exit 0**
4. 阶段二 E2E 三脚本 **exit 0**
5. `rpm_inprogress_module_smoke.ps1 -IncludeBudgetItemCrud` **exit 0**
6. `rpm_lifecycle_readonly_smoke.ps1`（步骤 9 只读链路）
7. `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false`
8. 超管手工验收 §3 步骤 1～9（§4 登记表）
9. CI：`.github/workflows/rpm-p0-guard.yml`（PR DryRun + 单测）

可选：`script/shell/rpm_route_menu_audit.ps1` 核对 `router.push` 与 `sys_menu` 路径。

### RPM 单测（注意根工程默认跳过测试）

根 `pom.xml` 中 `skipTests` 默认为 `true`。跑 `ruoyi-rpm` 单测时请显式关闭跳过，并带上反应堆依赖，避免本地仓库中旧的 `ruoyi-workflow` 与源码不一致导致编译失败：

```powershell
cd RuoYi-Vue-Plus-5.X
mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false "-Dtest=你的测试类名" "-Dsurefire.failIfNoSpecifiedTests=false"
```

### RPM 演示账号（与库一致方可登录）

以 `docs/rpm_role_permission_matrix.md`「本地演示 / 验收账号」为准。本机主库核验结果：

| 账号 | 密码 |
|------|------|
| `admin` | `123456`（非 `admin123`） |
| `rpm_specialist` / `rpm_manager` / `rpm_admin` | `123456` |

冒烟专用账号已清理；HTTP 冒烟前需重跑 `script/sql/rpm_phase1_smoke_test_users_seed.sql`。若文档与库口令不一致，请在用户管理中统一后再做联调。

## RPM 科研项目管理定制模块（RuoYi-Vue-Plus 外扩）
本框架基础上扩展的**全生命周期科研项目管理系统（RPM）**，已完成核心申报-审批-在研执行-结题归档 + 5 个外扩 Epic + MinIO 附件 + DOCX 智能解析 MVP。

### 核心能力（2026-06-30 状态）
- 申报计划/规则/草稿/预/正式/审批（Warm-Flow 集成，统一办理页）
- 在研：预算执行、里程碑、成果、材料、过程填报、状态/变更申请、流程时间线聚合
- 权限矩阵（专员/负责人/管理员 + workflow 二次鉴权）
- 附件全场景 MinIO（预签名 URL、头像/申报/计划/材料）
- DOCX 申报表自动识别填充（封面+8段正文+成员职称/职务分列，草稿免校验）
- **PDF 文本层 + 扫描 OCR MVP**：文本层 PDF 与 DOCX parity；扫描件 Tesseract OCR 自动填封面/正文/预算；成员表 OCR 仍建议 docx 优先 + 预览勾选（OCR 时成员默认不勾选）
- **申报表异步解析（A 方案 + D 兜底，2026-06-30）**：扫描 PDF OCR 由同步 7-10min 改为「提交任务+前端轮询+进度可见」，详见下节「申报表异步解析」

### 申报表异步解析（OCR 异步化 Epic / P1#4）
> 关联：`docs/rpm_ocr_async_plan.md`；TD-005 修复。方案 A（异步任务表+轮询）+ D（Semaphore 兜底）+ 结果缓存。

- **OCR 多引擎（2026-07）**：`rpm.apply-form.ocr-engine` = `tesseract` | `unlimited` | `composite`；Unlimited-OCR 通过 HTTP 侧车（vLLM/SGLang）接入，详见 [`docs/rpm_unlimited_ocr_deploy.md`](docs/rpm_unlimited_ocr_deploy.md)。**GPU 快速启用**：`docker compose -f docker/unlimited-ocr/docker-compose.gpu.yml up -d` + `--spring.profiles.active=dev,gpu`（见 `application-gpu.yml` 与 `script/shell/rpm_unlimited_ocr_sidecar.ps1`）。默认 Tesseract；`member-region-fallback-only: true` 减少双 OCR。
- **后端**：任务表 `rpm_apply_form_parse_task`（从库 `@DS("slave")`，建表 SQL `script/sql/rpm_apply_form_parse_task.sql`，需手动执行——`script/` 在 `.gitignore` 中与既有 `rpm_*.sql` 一致不入库）；异步执行器 `@Async("ocrAsyncPool")` core2/max4/queue10；`TenantHelper.dynamic` 恢复租户上下文；回调检查 CANCELED 在下个阶段退出。
- **API**（前缀 `/rpm/project/applyForm`）：
  - `POST /parseTask?projectId=&ossId=` 提交（幂等：同 project+oss 有 PENDING/RUNNING 返回 409）
  - `GET /parseTask/{taskId}` 查询状态（前端 2s 轮询）
  - `DELETE /parseTask/{taskId}` 取消
  - `GET /parseTask/active?projectId=&ossId=` 活跃任务（页面重入恢复）
- **灰度开关**：`rpm.apply-form.async-enabled`。**dev 默认 `true`（2026-07-14）**，与前端 `APPLY_FORM_ASYNC_ENABLED` 同步；prod 仍建议显式配置。`false`=走同步 `parseFromOss`（受 `Semaphore(2)` 限流，30s 获取超时抛「OCR 繁忙」）；`true`=前端走 `/parseTask`。
- **结果缓存**：键 `ocr:parse:result:{ossId}:{fileMd5}:{engine}:{engineVersion}`，Redis TTL 7d。升级 tessdata 或 Unlimited 模型后递增 `rpm.apply-form.ocr-cache.engine-version`（默认 `v1`）。同步与异步入口均读写缓存（`ocr-cache.enabled=true`）。
- **线程池配置**：`rpm.apply-form.ocr-async.pool.{core,max,queue}`（默认 2/4/10），拒绝策略 `AbortPolicy`（队列满标 FAILED「OCR 解析队列已满」）。
- **回滚**：保留同步 `parseFromOss` 作 fallback；任务表独立，异常时 `DROP TABLE rpm_apply_form_parse_task` + 删除新文件即可；`async-enabled=false` 即回退同步。
- **验证**：单测 `RpmApplyFormParseTaskServiceImplTest`（8/8 状态机/幂等/取消）+ `RpmApplyFormOcrResultCacheTest`（4/4 缓存键/灰度 gate）+ 成员提取/学历别名。真实 OCR 端到端仍建议在 MinIO 样表上浏览器抽查。
- **后续待办**：① Nginx 同步 fallback 仍建议 `proxy_read_timeout` ≥600s；② tessdata 版本管理见 `docs/rpm_ocr_async_plan.md` §11；③ `historicalArchive` 已接入异步流；④ OCR 按页进度已实现（`OcrExtractOptions.reportFullPageProgress`：30 + pageIdx/pageCount×50）；⑤ 下一步工作清单：[`docs/rpm_next_work_checklist.md`](docs/rpm_next_work_checklist.md)。
- **附件预览（2026-07-14）**：优先 kkFileView；未启用/失败时 docx/doc/xls/xlsx 回退 `content-html`（`RpmOssContentPreviewProvider#tryFillOfficeHtmlPreview`）；材料列表页已接 `openFilePreview`。
### 文档与路线图
- 全生命周期验收：`docs/rpm_lifecycle_acceptance.md`
- P0 发版 Runbook：`docs/rpm_p0_runbook.md`
- 会话交接（持续更新，仅文末追加）：`docs/rpm_session_handoff.md`
- **2026 Q2-Q3 完整开发路线与实施方案**（必读）：`docs/RPM-ROADMAP-2026Q2Q3.md`
- Epic 索引与设计：`docs/epics/README.md`（TIME/MSG/BUDVER/MTWF/TRACE-UI + 新 PDF 解析 Epic planned）
- 申报表解析对齐指南：`docs/rpm_applyform_parse_guide.md`

### 自动化门禁与脚本
- `script/shell/rpm_p0_guard.ps1`（全量发版前）
- `script/shell/rpm_integration_acceptance.ps1 -IncludeMinio`（13/13 pass）
- `script/shell/rpm_applyform_parse_smoke.ps1`（DOCX/PDF 解析 + UI 回归步骤）
- `script/shell/rpm_applyform_scan_ocr_smoke.ps1`（扫描 PDF OCR Strict 冒烟，需 tessdata + 后端 :8080）
- 单测：`mvn -pl ruoyi-modules/ruoyi-rpm -am test`（当前 130+/130+）

### 规划与演进
- 短期（5.26-6.10）：DOCX 4 遗留项 100% 收尾、MinIO 生产加固、P0 稳定。
- **PDF 扫描 OCR MVP（2026-06-23）**：Tesseract 全链路 + 前端 OCR 安全 merge + prod 配置模板；成员 8 人仍为 stretch goal。
- 中期（6-7 月）：OCR 实样调参、Strategy 架构重构、多格式覆盖提升。
- 长期：AI 辅助解析、多格式 95% 覆盖、全模块 E2E + 性能基线。
- 所有变更遵循「简单可控、文档先行、SOLID、自动化验证、增量交接」原则。

**贡献**：新 Epic 必须先写 design.md → 评审 → plan.md → 实现 → 冒烟 → 更新 handoff + roadmap。详情见 roadmap §规划原则与工作流。

*本节由 AI 编码助手按用户规则（完成任务后反思更新 README）于 2026-05-26 添加，链接完整规划文档。*

### 已知技术债（待用户确认后处理）

> 以下条目由 2026-06-30 后端代码只读自查登记。**TD-001~005 已于当日修复**（commit 见下），**TD-006 已于 2026-06-30 优化**（scopeIds 分批 200/批）。多实例部署或新一轮重构前需逐项确认。

| 编号 | 文件/范围 | 问题 | 当前状态 | 修复 commit / 升级建议 |
|------|-----------|------|----------|----------|
| TD-001 | `RpmProjectServiceImpl#submitFormalApply` / `startProjectApprovalFlow` | 流程发起失败仅 `log.warn`，事务不回滚，项目卡在 `APPROVING` 但无 `flowInstanceId` | ✅ 已修复 | `750f139` 抛 `ServiceException` 触发回滚，项目回 `APPLY_PRE`，用户可重试 |
| TD-002 | `RpmApplyFormTesseractOcrTextExtractor` | `ITesseract` 单实例字段被多 HTTP 线程共享，Tess4j 非线程安全 | ✅ 已修复 | `58ee75d` 改 `ThreadLocal<ITesseract>` + `finally { remove(); }` 避免 native 句柄泄漏 |
| TD-003 | `OssPreviewTokenService#consumeToken` | 注释承诺「一次性令牌」，实现仅校验不删除，TTL 内可重复用 | ✅ 已修复 | `098061d` 校验后 `RedisUtils.deleteObject(key)` 即焚 |
| TD-004 | `SysOssServiceImpl#downloadOssBytes` / `parseFromOss` | 全量读入 `ByteArrayOutputStream`，无文件大小上限 | ✅ 已修复 | `165f9b8` 入口校验 `ext1.fileSize ≤ 50MB`，超出抛 `ServiceException` |
| TD-005 | `RpmApplyFormPdfBoxParser#buildVo` | 同一 PDF 被 OCR 两次，单文件 7-10min 阻塞 HTTP 线程 | ✅ 已实现 | 异步化 Epic 落地；**dev 灰度 `async-enabled=true`（2026-07-14）**；prod 仍建议显式开启 |
| TD-006 | `RpmProjectServiceImpl#listProcessTrace` | 聚合视图 11+ 次 `IN(scopeIds)` 查询，`scopeIds` 可达数百 | ✅ 已优化 | `TRACE_SCOPE_IDS_BATCH_SIZE=200` 分批查询 + `selectByProjectScope` 辅助方法；导出仍 `EXPORT_PROCESS_TRACE_MAX_ROWS=2000` 封顶 |
| TD-007 | `RpmProjectNoLocks`（已提取公共锁） | 单机 `synchronized` 锁跨 JVM 实例互不可见 | ✅ 已修复（P3#4） | `a5b04a5` 提取公共常量类；多实例部署需替换为 Redisson 分布式锁或 DB 序列表 + 唯一约束 |
| TD-008 | `SysOssServiceImpl` 三处 `catch (Exception ignored)` | OSS 异常静默返回原始 vo，无日志 | ✅ 已修复 | `165f9b8` 改 `log.warn` 记录 ossId+异常消息，保留降级返回逻辑 |

### 多租户（管理租户定制）

- **当前管理租户（`tenant_id=000000`）企业名称**：`华北地质勘查局五一七大队`（SQL：`docs/superpowers/sql/update_sys_tenant_company_name_517.sql`）。
- **权限**：租户管理接口仍要求 `superadmin` 角色；超级管理员可**编辑**管理租户企业信息，但**不可停用/删除**管理租户。
- **前端**：租户页同步字典/参数改为按 `superadmin` 角色判断；顶栏动态切租户后可「清除动态租户」。
- 改名后若仍显示旧名，清理 Redis `*sys_tenant*` 缓存或重启 `ruoyi-admin`。

### UI 小修（2026-07-14）

- 里程碑演示数据：`RP2026DEM003` 三条 `MinIO附件冒烟-*` 已改为「阶段节点-材料准备/中期检查/阶段验收」（SQL：`docs/superpowers/sql/fix_rpm_milestone_smoke_names.sql`）。
- 个人中心「所属部门」仅显示部门名，不再拼接岗位（如「/ 主任」）。
- 侧栏「部门管理」更名为「组织管理」（`sys_menu.menu_id=103`；SQL：`docs/superpowers/sql/rename_sys_menu_dept_to_org.sql`）。













