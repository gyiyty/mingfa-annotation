# 明法智标：法律条文标注系统

队名：明法智标队

口号：逐条明法意，协作铸可信

组长：杨鹏程

组员：陶盛

本项目实现课程选题中的“法律条文标注系统”。MongoDB 是唯一事实来源，Elasticsearch 提供 SmartCN 中文全文检索；系统覆盖法律与条文、动态字段模板、任务分配、文档级/条文级标注、自动保存、审核退回、导出、统计和审计的完整闭环。

## 技术栈

- 后端：Java 21、Spring Boot 3.5.16、Spring Security、Spring Data MongoDB/Elasticsearch、OpenAPI、JaCoCo
- 前端：Vue 3、TypeScript、Vite、Pinia、Vue Router、Element Plus、ECharts
- 数据：MongoDB 8.0.28、Elasticsearch 8.18.1、analysis-smartcn
- 测试：JUnit 5、Mockito、Vitest、Playwright、API smoke、Node 性能基准
- 部署：Ubuntu 24.04 WSL2、Docker 29.6.2、Compose 5.3.1、Nginx

## 一键启动

在 Ubuntu 24.04 WSL2 中执行：

```bash
cd /mnt/c/Users/86134/Documents/软件设计实践
cp .env.example .env
docker compose up --build -d
docker compose ps
```

访问地址：<http://127.0.0.1:8088>

开发演示账号：

| 角色 | 用户名 | 初始密码 | 说明 |
|---|---|---|---|
| 管理员 | `admin` | `Admin@12345` | 首次登录强制改密 |
| 标注员 | `annotator` | `Annotator@123` | 已准备示例任务 |

默认密码只用于本机演示。部署到其他环境前必须更换 `.env` 中的密钥和全部初始密码。

## 核心功能

- 管理员：标注员管理、密码重置、法律/条文 CRUD、TXT/JSON 导入预览、全文检索、模板版本、任务分配、审核退回、JSON/CSV 导出、统计、审计日志。
- 标注员：本人任务、法律全文检索、文档级和逐条标注、七类动态字段、自动保存、版本冲突提示、提交、查看审核意见和退回修订。
- 安全：服务端会话、CSRF、最小权限 RBAC、任务归属校验、BCrypt 12、5 次失败锁定 15 分钟、登录/导出限流、输入白名单、导入限制、日志脱敏和完整审计。
- 可靠性：MongoDB 为事实源；索引失败写入持久化 `SearchSyncJob` 并定时重试；`version` 乐观锁防止自动保存覆盖。

## 仓库结构

```text
backend/     Spring Boot 服务、Maven Wrapper、JUnit 测试
frontend/    Vue 应用、Vitest、Playwright、Nginx 配置
infra/       Mongo 初始化、SmartCN Elasticsearch 镜像、Docker 代理示例
docs/        综合 DOCX、截图、设计图、性能原始结果和渲染 QA
scripts/     API 冒烟、演示数据、性能、截图、图表和文档生成脚本
compose.yaml 四服务编排和健康检查
```

## 测试与验证

后端：

```bash
cd backend
./mvnw verify
```

前端：

```bash
cd frontend
npm ci
npm run test
npm run build
npm run test:e2e
```

真实环境 API 冒烟：

```bash
cd /mnt/c/Users/86134/Documents/软件设计实践
bash scripts/api-smoke.sh
```

本次最终结果：后端 19/19、前端 5/5、Playwright 4/4、API 冒烟 9/9。关键认证、安全过滤、限流和状态策略代码行覆盖率为 98.8%。性能原始结果位于 `docs/test-results/performance.json`：10,000 条条文、20 并发下，全文检索 P95 117.15 ms，普通 API P95 86.73 ms，错误数为 0。

## 文档

- 综合文档：`docs/法律条文标注系统设计与实现.docx`
- 模板蒸馏：`docs/template/artifact.md`
- 文档 QA：`docs/qa/final-verified/verification.json`
- 设计图：`docs/assets/diagrams/`
- 界面截图：`docs/assets/screenshots/`

综合文档基于原始 `软件设计文档格式模板.docx` 的副本生成，原始 PDF/DOCX/XLSX 参考文件未修改。封面中的学号、专业班级和指导教师保留三个明确占位符，提交前填写。

## 生产部署检查

- 替换 MongoDB、应用账号和初始用户密码，不提交真实 `.env`。
- 启用 HTTPS、`Secure` Cookie、可信代理和严格 CORS 白名单。
- 不直接暴露 MongoDB、Elasticsearch 和后端端口。
- 配置持久卷备份、日志留存、时间同步、资源限额和告警。
- 对恢复流程、索引重建、权限矩阵和安全测试执行发布前回归。
