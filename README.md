# 职小哆 ERP 服务端

提供企业与账号权限、工厂与渠道、人员、垫付资金、账单、薪资、Excel 异步导入导出、文件上传和 OCR 等能力。源码结构与模块入口见 [content.md](agent_memory/content.md)。本文以当前 POM、配置和源码为准。

## 环境与依赖

- JDK 21、Maven 3.6.3 及以上。
- Spring Boot 3.5.16、MyBatis-Plus 3.5.9、MySQL、HikariCP。
- Redis：Jedis 7.2.1 用于缓存和会话，Redisson 3.38.1 用于分布式锁。
- EasyExcel 3.1.0；火山引擎 TOS、火山引擎身份证 OCR、华为云银行卡 OCR。

运行前需准备与实体、Mapper 匹配的数据库结构及基础数据。当前仓库没有完整初始化 SQL，原文所列 `src/main/resources/sql`、`docs/sql` 路径均不存在；请从项目维护者取得匹配版本脚本。空数据库不能直接使用，本文不提供未经核验的默认账号。

## 配置

基础配置见 [application.yml](src/main/resources/application.yml)，开发日志配置见 [application-dev.yml](src/main/resources/application-dev.yml)。开发配置需显式设置 `SPRING_PROFILES_ACTIVE=dev` 激活。

| 配置项或环境变量 | 说明 |
| --- | --- |
| `SERVER_PORT` | 默认端口 8011，上下文路径 `/service` |
| `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` | MySQL 连接 |
| `spring.redis.cluster.*` | host、port、password、database 等自定义配置；当前实际使用单节点连接 |
| `JWT_SECRET` | 至少 32 位随机签名密钥 |
| `JWT_ACCESS_EXPIRE_SECONDS`、`JWT_REFRESH_EXPIRE_SECONDS` | 默认分别为 86400、604800 秒 |
| `FILE_UPLOAD_BASE_PATH` | 默认工作目录下 uploads |
| `TOS_ENABLED` | 当前 YAML 默认 true |
| `TOS_ENDPOINT`、`TOS_REGION`、`TOS_BUCKET` | TOS 连接信息 |
| `TOS_ACCESS_KEY`、`TOS_SECRET_KEY`、`TOS_PUBLIC_BASE_URL` | TOS 凭据和访问域名 |
| `TOS_STAGING_PATH` | TOS 暂存目录 |
| `HUAWEI_OCR_ENABLED`、`HUAWEI_OCR_AK`、`HUAWEI_OCR_SK`、`HUAWEI_OCR_REGION` | 华为 OCR，开关默认 true |
| `VOLCENGINE_OCR_ENABLED`、`VOLCENGINE_OCR_AK`、`VOLCENGINE_OCR_SK` | 火山引擎 OCR，开关默认 true |
| `FACTORY_BILL_UPLOAD_ROOT` | 厂家账单目录，默认 ./uploads |

连接信息和密钥通过环境变量或外部配置覆盖，不在文档复制配置中的实际凭据。Redis 地址的环境变量为 `SPRING_REDIS_CLUSTER_HOST`，其他 Redis 项采用同样命名方式。线程池和恢复参数见 YAML 的 `import.task`、`export.task`、`file.upload.tos.task`。

## 构建与启动

在项目根目录使用 PowerShell，先替换示例中的占位值，并准备数据库：

```powershell
java -version
mvn -version
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/zhixiaoduo?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai'
$env:SPRING_DATASOURCE_USERNAME = '<数据库用户名>'
$env:SPRING_DATASOURCE_PASSWORD = '<数据库密码>'
$env:SPRING_REDIS_CLUSTER_HOST = '127.0.0.1'
$env:SPRING_REDIS_CLUSTER_PORT = '6379'
$env:SPRING_REDIS_CLUSTER_PASSWORD = '<Redis密码；无密码时设为空字符串>'
$env:SPRING_REDIS_CLUSTER_DATABASE = '0'
$env:JWT_SECRET = '<替换为至少32位随机密钥>'
# 仅使用本地文件且不调用 OCR 时关闭外部服务。
$env:TOS_ENABLED = 'false'
$env:HUAWEI_OCR_ENABLED = 'false'
$env:VOLCENGINE_OCR_ENABLED = 'false'
mvn clean package
java -jar target/zhixiaoduo.jar
```

POM 将主程序打为 `target/zhixiaoduo.jar`，运行时依赖复制到 `target/lib/`。部署必须同时保留 JAR 与同级 `lib/`。打包默认跳过测试。关闭 TOS 后本地上传可用，依赖 TOS 的导出功能仍需单独配置并验证。

```powershell
Invoke-RestMethod -Uri 'http://localhost:8011/service/api/system/ping' -TimeoutSec 10
```

ping 仅验证 HTTP 响应，不代表数据库、Redis 或业务链路已通过检查。

## 认证与文件任务

登录使用 `GET /service/login/captcha`、`POST /service/login`；刷新使用 `POST /service/login/refresh`，切换企业使用 `POST /service/login/switch-enterprise`。受保护接口携带 `Authorization: Bearer <accessToken>`。后端同时核验 JWT、Redis 会话、账号状态和密码版本；当前企业来自会话，切换后需使用新令牌。

控制器主要采用 `Result<T>` 返回 `code`、`msg`、`data`，调用方需检查业务返回码。请求字段和具体方法以控制器及 BO/VO 为准。

- `POST /service/files/upload` 接收 multipart 的 `file` 和可选 `storageMode`，默认 `LOCAL`，当前大小限制 20MB。
- `LOCAL` 保存后返回；`TOS` 返回任务 ID 和预生成地址，完成前不保证地址可访问；`LOCAL_AND_TOS` 先返回本地地址，后台上传 TOS。
- `GET /service/files/upload-tasks/{taskId}` 查询上传结果。
- `/service/import-records`、`/service/export-records` 用于统一任务提交和查询，提交成功不等于处理成功。
- 导出在本地 `export-temp` 生成临时文件，上传 TOS 后保存完整 URL 并清理临时文件。多实例部署时上传及 TOS 暂存目录须使用共享存储。

## 验证与排查

```powershell
mvn compile
# 显式覆盖 POM 中的 maven.test.skip=true。
mvn '-Dmaven.test.skip=false' test
```

必须检查实际执行的测试数量和跳过情况，普通 `mvn test` 成功退出不代表执行了测试。构建和测试建议各限时 5 分钟，超时停止该步骤并报告原因。

启动失败先核对 JDK、数据库结构、Redis 和外部服务配置；缺类错误核对 `lib/`；认证失败核对令牌、会话和账号状态；异步失败查询任务记录和日志。编译检查不能替代实际业务联调。
