# NeoPay 设计文档 Java Spring Boot 更新日志
日期: 2026-05-06
改动内容: 将设计文档全部更新为 Java Spring Boot 版本

## 更新内容
1. **技术栈**：Python FastAPI → Java Spring Boot
2. **项目目录结构**：从 Python 文件结构改为 Java Maven 项目结构
3. **分层结构**：SQLAlchemy → Spring Data JPA
4. **定时任务**：APScheduler → Spring @Scheduled
5. **依赖清单**：Python 依赖 → Maven pom.xml 依赖
6. **启动命令**：uvicorn → mvn spring-boot:run / java -jar
7. **部署规范**：新增环境变量配置说明
8. **多语言接入示例**：Java 移至首位并完成完整示例代码
9. 修复了原文档中 PHP 示例不完整的问题
