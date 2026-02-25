# Java 编程学习路线

## Java 基础入门
### 核心目标
1.  掌握计算机基础核心概念，建立编程思维
2.  熟练使用 Java 基本语法，能够编写简单的控制台程序
3.  理解 Java 面向对象的核心思想，具备面向对象编程能力

### 学习内容
1.  计算机基础铺垫
    -  操作系统基础：进程/线程、内存分区、文件系统、常用命令（Windows cmd/Linux shell）
    -  网络基础：TCP/IP 协议簇、HTTP/HTTPS 协议、IP/端口、域名解析基础
    -  数据存储基础：数据库基本概念、关系型数据库核心原理
    -  编程基础：变量、常量、数据类型、运算符、流程控制、注释的基本概念

2.  Java 环境搭建
    -  JDK 安装与配置（推荐 JDK 8 或 JDK 17，LTS 长期支持版）
    -  开发工具选型与使用：IntelliJ IDEA 安装、配置、常用快捷键、项目创建与管理
    -  构建工具入门：Maven 基础（仓库配置、pom.xml 编写、依赖管理、常用命令）

3.  Java 核心语法
    -  基本数据类型（八大基本类型 + 引用数据类型）、类型转换、常量与变量
    -  运算符：算术运算符、关系运算符、逻辑运算符、三元运算符、位运算符
    -  流程控制：顺序结构、选择结构（if-else、switch）、循环结构（for、while、do-while、增强 for）
    -  数组：一维数组、二维数组的声明、初始化、遍历与常见操作（排序、查找）
    -  字符串：String、StringBuffer、StringBuilder 的使用与区别、常用字符串方法
    -  异常处理：异常体系（Error + Exception）、编译时异常与运行时异常、try-catch-finally、throw/throws、自定义异常

4.  Java 面向对象（OOP）核心
    -  面向对象三大特性：封装、继承、多态（重写与重载的区别）
    -  关键字详解：this、super、static、final、abstract、interface、implements
    -  类与对象：类的定义、对象的创建与销毁、构造方法、成员变量与局部变量
    -  接口与抽象类：区别与使用场景、默认方法、静态方法
    -  内部类：成员内部类、局部内部类、匿名内部类、静态内部类
    -  常用 API：集合框架入门（ArrayList、HashMap）、日期时间 API（Date、SimpleDateFormat、Java 8 LocalDateTime）、包装类（Integer、Boolean 等）

### 实践任务
1.  编写计算器程序（支持加减乘除、异常处理（除零错误等））
2.  编写学生信息管理系统（控制台版，支持增删改查、数据存储在数组/集合中）
3.  实现字符串工具类（包含字符串反转、去重、统计字符出现次数等方法）
4.  整理 Maven 常用依赖、命令笔记，搭建个人 Maven 本地仓库


## Java 进阶与中间件
### 核心目标
1.  掌握 Java 高级特性，提升代码质量与效率
2.  熟练使用主流中间件，解决企业级项目中的常见问题
3.  理解数据持久化原理，能够操作关系型数据库进行开发

### 学习内容
1.  Java 高级特性
    -  集合框架深入：Collection、Map 体系详解、常用实现类（ArrayList、LinkedList、HashMap、ConcurrentHashMap）、源码分析入门、集合线程安全问题
    -  泛型：泛型类、泛型方法、泛型通配符、泛型擦除
    -  反射：Class 类、反射获取类信息、创建对象、调用方法/属性、注解与反射的结合
    -  注解：自定义注解、元注解（@Target、@Retention 等）、注解的解析与使用场景
    -  多线程编程：Thread 类、Runnable 接口、线程状态、线程同步（synchronized、Lock）、线程池（Executors、ThreadPoolExecutor）、并发工具类（CountDownLatch、CyclicBarrier 等）
    -  IO/NIO：字节流/字符流、文件操作、缓冲流、NIO 核心（Channel、Buffer、Selector）、Java 8 NIO 2 入门
    -  Java 8+ 新特性：Lambda 表达式、Stream 流、Optional 类、方法引用、默认方法、日期时间 API 增强

2.  数据库与持久化技术
    -  MySQL 数据库：SQL 语句（DQL、DML、DDL、DCL）、索引、事务（ACID）、隔离级别、存储过程与函数、视图、分库分表入门
    -  JDBC：JDBC 核心流程、PreparedStatement、连接池（Druid、HikariCP）、JDBC 工具类封装
    -  持久层框架：MyBatis 入门与进阶（核心配置、Mapper 映射、动态 SQL、分页、插件）、MyBatis-Plus 快速开发
    -  ORM 框架：Hibernate 入门（可选，了解 ORM 核心思想）

3.  主流中间件
    -  Tomcat 服务器：Tomcat 安装与配置、项目部署、端口配置、虚拟主机、Servlet 容器原理
    -  Servlet & JSP：Servlet 生命周期、ServletConfig、ServletContext、Request/Response、JSP 语法、EL 表达式、JSTL 标签库
    -  Redis：Redis 数据类型（String、List、Hash、Set、ZSet）、常用命令、持久化（RDB、AOF）、Java 操作 Redis（Jedis、Redisson）、Redis 缓存使用场景与注意事项

### 实践任务
1.  基于 MyBatis 实现学生信息管理系统（数据库版，支持分页、条件查询）
2.  编写多线程程序，实现线程池处理批量任务（如批量导入数据）
3.  基于 Redis 实现缓存功能（如缓存用户信息、防止缓存穿透/击穿/雪崩）
4.  搭建 Tomcat 服务器，部署自己的 Web 项目，实现简单的用户登录注册功能


## Java 框架整合与项目实战
### 核心目标
1.  熟练掌握 Spring 生态核心框架，能够进行框架整合开发
2.  具备企业级 Web 项目开发能力，理解分层架构思想
3.  能够独立完成中小型 Java Web 项目的需求分析、设计与开发

### 学习内容
1.  Spring 生态核心框架
    -  Spring Core：IOC 容器、DI 依赖注入、Bean 定义与生命周期、Bean 作用域、注解开发（@Component、@Autowired 等）
    -  Spring MVC：MVC 设计模式、DispatcherServlet 核心流程、请求映射、参数绑定、拦截器、文件上传与下载、异常统一处理
    -  Spring Boot：自动配置原理、起步依赖、配置文件（application.yml/properties）、Spring Boot Starter、项目快速搭建、整合 MyBatis/Redis/Tomcat、打包与部署
    -  Spring Cloud 入门（可选，视目标而定）：微服务概念、Eureka/Nacos 注册中心、OpenFeign 服务调用、Gateway 网关

2.  项目开发相关技术
    -  前端基础：HTML5、CSS3、JavaScript 入门、jQuery、Bootstrap（能够编写简单的页面与后端进行交互）
    -  接口开发：RESTful API 设计规范、接口文档生成（Swagger/Knife4j）
    -  项目分层架构：Controller、Service、Dao、Model 分层、业务逻辑封装、分层解耦思想
    -  常用工具类：日志框架（SLF4J + Logback）、数据校验（Hibernate Validator）、JSON 解析（Fastjson、Jackson）
    -  项目部署：Docker 入门、项目打包为 Docker 镜像、简单容器部署

3.  项目实战核心流程
    -  需求分析：梳理核心业务需求、明确功能模块
    -  数据库设计：ER 图绘制、表结构设计、字段类型与约束、索引设计
    -  项目搭建：基于 Spring Boot 搭建项目、配置依赖、整合相关框架
    -  功能开发：按模块分步骤开发、编写单元测试、调试接口
    -  项目测试：接口测试（Postman）、功能测试、排查 Bug
    -  项目打包与部署：打包为 Jar 包/Docker 镜像、部署到服务器


## 总结
1.  Java 学习是一个循序渐进、长期积累的过程，切勿急于求成，注重基础夯实与实践落地。
2.  项目实战是提升技术能力的关键，多动手、多调试、多总结，才能将理论知识转化为实际开发能力。
3.  保持学习热情，关注技术前沿，不断完善自己的技术体系，才能在Java开发领域走得更远。
4.  建议每天保持固定的学习时间，做好学习笔记，定期复盘总结，形成自己的学习方法与知识框架。