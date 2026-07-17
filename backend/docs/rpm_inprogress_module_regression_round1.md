# 在研模块端到端回归记录（Round 1）

## 回归范围

- 角色：`rpm_specialist` / `rpm_manager` / `rpm_admin`
- 模块：
  - `/rpm/project/milestone`
  - `/rpm/project/budgetExecution`
  - `/rpm/project/achievement`
- 演示数据：`400001/400002/400003`

## 结论总览

- 通过：0
- 失败：1（环境阻塞）
- 待复测：9

## 失败项（最小复现）

1. 后端服务启动失败（阻塞所有登录与接口回归）
   - 账号：全部（`rpm_specialist` / `rpm_manager` / `rpm_admin`）
   - 菜单：全部在研菜单
   - 操作：启动后端服务并访问 `GET /auth/code`
   - 复现步骤：
     1) 执行 `java -jar ruoyi-admin/target/ruoyi-admin.jar --spring.profiles.active=dev --captcha.enable=false`
     2) 访问 `http://localhost:8080/auth/code`
   - 接口返回：连接失败（服务未成功启动）
   - 关键日志：`Unable to connect to Redis server: 172.16.17.102:6379`
   - 影响：无法完成三角色登录与权限行为验证

## 待复测清单（服务恢复后按顺序执行）

1. 专员访问里程碑列表 `/rpm/project/milestone/list`（projectId=在研项目）应通过
2. 专员访问预算执行列表 `/rpm/project/budgetExecution/list`（projectId=在研项目）应通过
3. 专员访问成果列表 `/rpm/project/achievement/list`（projectId=在研项目）应通过
4. 专员尝试审批接口（`workflow:task:approve`）应拒绝
5. 负责人访问审批相关接口应通过
6. 负责人访问监控接口（`workflow:task:monitor`）应拒绝
7. 管理员访问监控接口（`workflow:task:monitor`）应通过
8. 三角色对非在研项目（如 `400001/400002/400003` 当前状态）操作在研模块应被 `ensureInProgress` 拒绝
9. 管理员在预算执行中传入不属于项目的 `budget_item_id` 应被拒绝

## 下一步第一动作

- 先恢复 Redis 连通（`172.16.17.102:6379`）或改为可用本地 Redis 配置；
- 后端正常启动后，按上述 9 条“待复测清单”逐条执行并记录接口返回。
