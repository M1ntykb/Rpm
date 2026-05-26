-- MySQL dump 10.13  Distrib 8.0.35, for Win64 (x86_64)
--
-- Host: 172.16.17.102    Database: base_hk_project_v2
-- ------------------------------------------------------
-- Server version	5.7.44

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `base_hk_project_v2`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `base_hk_project_v2` /*!40100 DEFAULT CHARACTER SET utf8mb4 */;

USE `base_hk_project_v2`;

--
-- Table structure for table `flow_category`
--

DROP TABLE IF EXISTS `flow_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_category` (
  `category_id` bigint(20) NOT NULL COMMENT '流程分类ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `parent_id` bigint(20) DEFAULT '0' COMMENT '父流程分类id',
  `ancestors` varchar(500) DEFAULT '' COMMENT '祖级列表',
  `category_name` varchar(30) NOT NULL COMMENT '流程分类名称',
  `order_num` int(4) DEFAULT '0' COMMENT '显示顺序',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程分类';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_category`
--

LOCK TABLES `flow_category` WRITE;
/*!40000 ALTER TABLE `flow_category` DISABLE KEYS */;
INSERT INTO `flow_category` VALUES (100,'000000',0,'0','OA审批',0,'0',103,1,'2026-01-23 15:41:24',NULL,NULL),(101,'000000',100,'0,100','假勤管理',0,'0',103,1,'2026-01-23 15:41:24',NULL,NULL),(102,'000000',100,'0,100','人事管理',1,'0',103,1,'2026-01-23 15:41:24',NULL,NULL),(103,'000000',101,'0,100,101','请假',0,'0',103,1,'2026-01-23 15:41:25',NULL,NULL),(104,'000000',101,'0,100,101','出差',1,'0',103,1,'2026-01-23 15:41:25',NULL,NULL),(105,'000000',101,'0,100,101','加班',2,'0',103,1,'2026-01-23 15:41:25',NULL,NULL),(106,'000000',101,'0,100,101','换班',3,'0',103,1,'2026-01-23 15:41:26',NULL,NULL),(107,'000000',101,'0,100,101','外出',4,'0',103,1,'2026-01-23 15:41:26',NULL,NULL),(108,'000000',102,'0,100,102','转正',1,'0',103,1,'2026-01-23 15:41:26',NULL,NULL),(109,'000000',102,'0,100,102','离职',2,'0',103,1,'2026-01-23 15:41:27',NULL,NULL);
/*!40000 ALTER TABLE `flow_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_definition`
--

DROP TABLE IF EXISTS `flow_definition`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_definition` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `flow_code` varchar(40) NOT NULL COMMENT '流程编码',
  `flow_name` varchar(100) NOT NULL COMMENT '流程名称',
  `model_value` varchar(40) NOT NULL DEFAULT 'CLASSICS' COMMENT '设计器模型（CLASSICS经典模型 MIMIC仿钉钉模型）',
  `category` varchar(100) DEFAULT NULL COMMENT '流程类别',
  `version` varchar(20) NOT NULL COMMENT '流程版本',
  `is_publish` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否发布（0未发布 1已发布 9失效）',
  `form_custom` char(1) DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
  `form_path` varchar(100) DEFAULT NULL COMMENT '审批表单路径',
  `activity_status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '流程激活状态（0挂起 1激活）',
  `listener_type` varchar(100) DEFAULT NULL COMMENT '监听器类型',
  `listener_path` varchar(400) DEFAULT NULL COMMENT '监听器路径',
  `ext` varchar(500) DEFAULT NULL COMMENT '业务详情 存业务表对象json字符串',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新人',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程定义表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_definition`
--

LOCK TABLES `flow_definition` WRITE;
/*!40000 ALTER TABLE `flow_definition` DISABLE KEYS */;
INSERT INTO `flow_definition` VALUES (2014623270609764354,'1','事假','CLASSICS','103','1',0,'N','',1,NULL,NULL,'{\"autoPass\":false}','2026-01-23 16:56:32','1','2026-01-23 17:07:23','1','1','000000'),(2014625872709828609,'1','事假','CLASSICS','103','2',0,'N','',1,NULL,NULL,'{\"autoPass\":false}','2026-01-23 17:06:53','1','2026-01-23 17:07:50','1','1','000000'),(2014626187924357121,'1','事假','CLASSICS','103','1',1,'N','',1,NULL,NULL,'{\"autoPass\":false}','2026-01-23 17:08:08','1','2026-03-16 16:41:33','1','0','000000'),(2015705700192182274,'1','出差','CLASSICS','104','2',0,'N','',1,NULL,NULL,'{\"autoPass\":false}','2026-01-26 16:37:44','1','2026-03-16 17:03:08','1','1','000000'),(2015711023510544386,'2','加班','CLASSICS','105','1',0,'N','',1,NULL,NULL,'{\"autoPass\":false}','2026-01-26 16:58:53','1','2026-01-26 16:58:53','1','0','000000'),(2033715508539228161,'leave1','年休假','CLASSICS','101','1',0,'N','',1,NULL,NULL,'{\"autoPass\":true}','2026-03-17 09:22:17','1','2026-03-17 09:22:17','1','0','000000');
/*!40000 ALTER TABLE `flow_definition` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_his_task`
--

DROP TABLE IF EXISTS `flow_his_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_his_task` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `definition_id` bigint(20) NOT NULL COMMENT '对应flow_definition表的id',
  `instance_id` bigint(20) NOT NULL COMMENT '对应flow_instance表的id',
  `task_id` bigint(20) NOT NULL COMMENT '对应flow_task表的id',
  `node_code` varchar(100) DEFAULT NULL COMMENT '开始节点编码',
  `node_name` varchar(100) DEFAULT NULL COMMENT '开始节点名称',
  `node_type` tinyint(1) DEFAULT NULL COMMENT '开始节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
  `target_node_code` varchar(200) DEFAULT NULL COMMENT '目标节点编码',
  `target_node_name` varchar(200) DEFAULT NULL COMMENT '结束节点名称',
  `approver` varchar(40) DEFAULT NULL COMMENT '审批人',
  `cooperate_type` tinyint(1) NOT NULL DEFAULT '0' COMMENT '协作方式(1审批 2转办 3委派 4会签 5票签 6加签 7减签)',
  `collaborator` varchar(500) DEFAULT NULL COMMENT '协作人',
  `skip_type` varchar(10) NOT NULL COMMENT '流转类型（PASS通过 REJECT退回 NONE无动作）',
  `flow_status` varchar(20) NOT NULL COMMENT '流程状态（0待提交 1审批中 2审批通过 4终止 5作废 6撤销 8已完成 9已退回 10失效 11拿回）',
  `form_custom` char(1) DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
  `form_path` varchar(100) DEFAULT NULL COMMENT '审批表单路径',
  `message` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `variable` text COMMENT '任务变量',
  `ext` text COMMENT '业务详情 存业务表对象json字符串',
  `create_time` datetime DEFAULT NULL COMMENT '任务开始时间',
  `update_time` datetime DEFAULT NULL COMMENT '审批完成时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史任务记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_his_task`
--

LOCK TABLES `flow_his_task` WRITE;
/*!40000 ALTER TABLE `flow_his_task` DISABLE KEYS */;
/*!40000 ALTER TABLE `flow_his_task` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_instance`
--

DROP TABLE IF EXISTS `flow_instance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_instance` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `definition_id` bigint(20) NOT NULL COMMENT '对应flow_definition表的id',
  `business_id` varchar(40) NOT NULL COMMENT '业务id',
  `node_type` tinyint(1) NOT NULL COMMENT '节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
  `node_code` varchar(40) NOT NULL COMMENT '流程节点编码',
  `node_name` varchar(100) DEFAULT NULL COMMENT '流程节点名称',
  `variable` text COMMENT '任务变量',
  `flow_status` varchar(20) NOT NULL COMMENT '流程状态（0待提交 1审批中 2审批通过 4终止 5作废 6撤销 8已完成 9已退回 10失效 11拿回）',
  `activity_status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '流程激活状态（0挂起 1激活）',
  `def_json` text COMMENT '流程定义json',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新人',
  `ext` varchar(500) DEFAULT NULL COMMENT '扩展字段，预留给业务系统使用',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程实例表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_instance`
--

LOCK TABLES `flow_instance` WRITE;
/*!40000 ALTER TABLE `flow_instance` DISABLE KEYS */;
/*!40000 ALTER TABLE `flow_instance` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_instance_biz_ext`
--

DROP TABLE IF EXISTS `flow_instance_biz_ext`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_instance_biz_ext` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `business_code` varchar(255) DEFAULT NULL COMMENT '业务编码',
  `business_title` varchar(1000) DEFAULT NULL COMMENT '业务标题',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `instance_id` bigint(20) DEFAULT NULL COMMENT '流程实例Id',
  `business_id` varchar(255) DEFAULT NULL COMMENT '业务Id',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程实例业务扩展表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_instance_biz_ext`
--

LOCK TABLES `flow_instance_biz_ext` WRITE;
/*!40000 ALTER TABLE `flow_instance_biz_ext` DISABLE KEYS */;
/*!40000 ALTER TABLE `flow_instance_biz_ext` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_node`
--

DROP TABLE IF EXISTS `flow_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_node` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `node_type` tinyint(1) NOT NULL COMMENT '节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
  `definition_id` bigint(20) NOT NULL COMMENT '流程定义id',
  `node_code` varchar(100) NOT NULL COMMENT '流程节点编码',
  `node_name` varchar(100) DEFAULT NULL COMMENT '流程节点名称',
  `permission_flag` varchar(200) DEFAULT NULL COMMENT '权限标识（权限类型:权限标识，可以多个，用@@隔开)',
  `node_ratio` varchar(200) DEFAULT NULL COMMENT '流程签署比例值',
  `coordinate` varchar(100) DEFAULT NULL COMMENT '坐标',
  `any_node_skip` varchar(100) DEFAULT NULL COMMENT '任意结点跳转',
  `listener_type` varchar(100) DEFAULT NULL COMMENT '监听器类型',
  `listener_path` varchar(400) DEFAULT NULL COMMENT '监听器路径',
  `form_custom` char(1) DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
  `form_path` varchar(100) DEFAULT NULL COMMENT '审批表单路径',
  `version` varchar(20) NOT NULL COMMENT '版本',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新人',
  `ext` text COMMENT '节点扩展属性',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程节点表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_node`
--

LOCK TABLES `flow_node` WRITE;
/*!40000 ALTER TABLE `flow_node` DISABLE KEYS */;
INSERT INTO `flow_node` VALUES (2014623989052096514,0,2014623270609764354,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','[]','1','000000'),(2014623989052096515,1,2014623270609764354,'submit','申报事假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014623989052096516,2,2014623270609764354,'end','结束',NULL,'0','763,200|763,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','[]','1','000000'),(2014623989052096517,1,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523','部门审批','','0','610.3499622344971,198.20000076293945|610.3499622344971,198.20000076293945',NULL,'','','N',NULL,'1','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014625777390075906,0,2014623270609764354,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','[]','1','000000'),(2014625777390075907,1,2014623270609764354,'submit','申报事假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014625777390075908,2,2014623270609764354,'end','结束',NULL,'0','763,200|763,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','[]','1','000000'),(2014625777390075909,1,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523','部门审批','1','0','610,198|610,198','submit','','','N',NULL,'1','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014625872709828610,0,2014625872709828609,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'2','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','[]','1','000000'),(2014625872709828611,1,2014625872709828609,'submit','申报事假','','0','420,200|420,200',NULL,'','','N',NULL,'2','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014625872709828612,2,2014625872709828609,'end','结束',NULL,'0','763,200|763,200',NULL,NULL,NULL,'N',NULL,'2','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','[]','1','000000'),(2014625872709828613,1,2014625872709828609,'b797bfb5-3db0-4b92-924e-e9077f5a7523','部门审批','1','0','610,198|610,198','submit','','','N',NULL,'2','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014625945007046658,0,2014623270609764354,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','[]','1','000000'),(2014625945007046659,1,2014623270609764354,'submit','申报事假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014625945007046660,2,2014623270609764354,'end','结束',NULL,'0','763,200|763,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','[]','1','000000'),(2014625945007046661,1,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523','部门审批','1','0','610,198|610,198','submit','','','N',NULL,'1','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014626389997535234,0,2014626187924357121,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','[]','1','000000'),(2014626389997535235,1,2014626187924357121,'submit','申报请假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2014626389997535236,2,2014626187924357121,'end','结束',NULL,'0','842,199|842,199',NULL,NULL,NULL,'N',NULL,'1','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','[]','1','000000'),(2014626389997535237,1,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221','部门审批','','0','653.3499622344971,199.20000076293945|653.3499622344971,199.20000076293945',NULL,'','','N',NULL,'1','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015705584739770369,0,2014626187924357121,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','[]','1','000000'),(2015705584739770370,1,2014626187924357121,'submit','申报请假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015705584739770371,2,2014626187924357121,'end','结束',NULL,'0','1051,202|1051,202',NULL,NULL,NULL,'N',NULL,'1','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','[]','1','000000'),(2015705584739770372,1,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221','员工对应部门审批','','0','665,199|665,199',NULL,'','','N',NULL,'1','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015705584739770373,1,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202','人力部门审批','','0','873.8499622344971,202.70000076293945|873.8499622344971,202.70000076293945',NULL,'','','N',NULL,'1','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033410,0,2015705700192182274,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[]','1','000000'),(2015710442310033411,1,2015705700192182274,'submit','出差申报','','0','430,200|430,200',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033412,2,2015705700192182274,'end','结束',NULL,'0','1683,200|1683,200',NULL,NULL,NULL,'N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[]','1','000000'),(2015710442310033413,1,2015705700192182274,'a3a62597-df03-4980-92cb-b34855a28447','部门审批','','0','609.3499622344971,199.20000076293945|609.3499622344971,199.20000076293945',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033414,1,2015705700192182274,'86830fe4-410f-4d9d-a023-8136734c915e','人力部门审批','','0','780.3499622344971,199.20000076293945|780.3499622344971,199.20000076293945',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033415,1,2015705700192182274,'6cf6b743-347d-4ed1-9cf7-e24e07eeebd1','财务报销','','0','1318.349962234497,200.20000076293945|1318.349962234497,200.20000076293945',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033416,1,2015705700192182274,'71c191c3-1bd4-4f78-8533-f87bd3307166','出差','','0','965.3499622344971,200.20000076293945|965.3499622344971,200.20000076293945',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033417,1,2015705700192182274,'fb0b2fec-17cb-45bb-923d-5875c5ef0830','返工登记','','0','1135.349962234497,200.20000076293945|1135.349962234497,200.20000076293945',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2015710442310033418,1,2015705700192182274,'9f3ac017-cc42-4c40-926f-2df3ce33e4fa','办理归档手续','','0','1533.849962234497,199.20000076293945|1533.849962234497,199.20000076293945',NULL,'','','N',NULL,'2','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2033463324614549505,0,2014626187924357121,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','[]','1','000000'),(2033463324614549506,1,2014626187924357121,'submit','申报请假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2033463324614549507,2,2014626187924357121,'end','结束',NULL,'0','1051,202|1051,202',NULL,NULL,NULL,'N',NULL,'1','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','[]','1','000000'),(2033463324614549508,1,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221','员工对应部门审批','','0','665,199|665,199',NULL,'','','N',NULL,'1','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','1','000000'),(2033463324614549509,1,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202','人力部门审批','','0','873,202|873,202',NULL,'','','N',NULL,'1','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"},{\"code\":\"CopySettingEnum\",\"value\":\"1,3\"}]','1','000000'),(2033463654265872385,0,2014626187924357121,'start','开始',NULL,'0','260,200|260,200',NULL,NULL,NULL,'N',NULL,'1','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','[]','0','000000'),(2033463654265872386,1,2014626187924357121,'submit','申报请假','','0','420,200|420,200',NULL,'','','N',NULL,'1','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"}]','0','000000'),(2033463654265872387,2,2014626187924357121,'end','结束',NULL,'0','1051,202|1051,202',NULL,NULL,NULL,'N',NULL,'1','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','[]','0','000000'),(2033463654265872388,1,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221','员工对应部门审批','1@@3','0','665,199|665,199',NULL,'','','N',NULL,'1','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"},{\"code\":\"CopySettingEnum\",\"value\":\"1,3\"}]','0','000000'),(2033463654265872389,1,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202','人力部门审批','1@@3','0','873,202|873,202',NULL,'','','N',NULL,'1','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','[{\"code\":\"ButtonPermissionEnum\",\"value\":\"copy,back,termination,file\"},{\"code\":\"CopySettingEnum\",\"value\":\"1,3\"}]','0','000000');
/*!40000 ALTER TABLE `flow_node` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_skip`
--

DROP TABLE IF EXISTS `flow_skip`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_skip` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `definition_id` bigint(20) NOT NULL COMMENT '流程定义id',
  `now_node_code` varchar(100) NOT NULL COMMENT '当前流程节点的编码',
  `now_node_type` tinyint(1) DEFAULT NULL COMMENT '当前节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
  `next_node_code` varchar(100) NOT NULL COMMENT '下一个流程节点的编码',
  `next_node_type` tinyint(1) DEFAULT NULL COMMENT '下一个节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
  `skip_name` varchar(100) DEFAULT NULL COMMENT '跳转名称',
  `skip_type` varchar(40) DEFAULT NULL COMMENT '跳转类型（PASS审批通过 REJECT退回）',
  `skip_condition` varchar(200) DEFAULT NULL COMMENT '跳转条件',
  `coordinate` varchar(100) DEFAULT NULL COMMENT '坐标',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新人',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='节点跳转关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_skip`
--

LOCK TABLES `flow_skip` WRITE;
/*!40000 ALTER TABLE `flow_skip` DISABLE KEYS */;
INSERT INTO `flow_skip` VALUES (2014623989249228802,2014623270609764354,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','1','000000'),(2014623989249228803,2014623270609764354,'submit',1,'b797bfb5-3db0-4b92-924e-e9077f5a7523',NULL,NULL,'PASS',NULL,'470,200;560,200','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','1','000000'),(2014623989249228804,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'end',NULL,NULL,'PASS',NULL,'660,201;738,201','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','1','000000'),(2014623989249228805,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'submit',NULL,NULL,'REJECT',NULL,'610,158;610,128;420,128;420,160','2026-01-23 16:59:24','1','2026-01-23 16:59:24','1','1','000000'),(2014625777578819585,2014623270609764354,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','1','000000'),(2014625777578819586,2014623270609764354,'submit',1,'b797bfb5-3db0-4b92-924e-e9077f5a7523',NULL,NULL,'PASS',NULL,'470,200;560,200','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','1','000000'),(2014625777578819587,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'end',NULL,NULL,'PASS',NULL,'660,201;738,201','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','1','000000'),(2014625777578819588,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'submit',NULL,NULL,'REJECT',NULL,'610,158;610,128;420,128;420,160','2026-01-23 17:06:30','1','2026-01-23 17:06:30','1','1','000000'),(2014625872894377985,2014625872709828609,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','1','000000'),(2014625872894377986,2014625872709828609,'submit',1,'b797bfb5-3db0-4b92-924e-e9077f5a7523',NULL,NULL,'PASS',NULL,'470,200;560,200','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','1','000000'),(2014625872894377987,2014625872709828609,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'end',NULL,NULL,'PASS',NULL,'660,201;738,201','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','1','000000'),(2014625872894377988,2014625872709828609,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'submit',NULL,NULL,'REJECT',NULL,'610,158;610,128;420,128;420,160','2026-01-23 17:06:53','1','2026-01-23 17:06:53','1','1','000000'),(2014625945199984641,2014623270609764354,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','1','000000'),(2014625945199984642,2014623270609764354,'submit',1,'b797bfb5-3db0-4b92-924e-e9077f5a7523',NULL,NULL,'PASS',NULL,'470,200;560,200','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','1','000000'),(2014625945199984643,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'end',NULL,NULL,'PASS',NULL,'660,201;738,201','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','1','000000'),(2014625945199984644,2014623270609764354,'b797bfb5-3db0-4b92-924e-e9077f5a7523',1,'submit',NULL,NULL,'REJECT',NULL,'610,158;610,128;420,128;420,160','2026-01-23 17:07:10','1','2026-01-23 17:07:10','1','1','000000'),(2014626390182084610,2014626187924357121,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','1','000000'),(2014626390182084611,2014626187924357121,'submit',1,'end',NULL,NULL,'PASS',NULL,'470,200;646,200;646,199;822,199','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','1','000000'),(2014626390182084612,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221',1,'submit',NULL,NULL,'PASS',NULL,'653,159;653,139;420,139;420,160','2026-01-23 17:08:56','1','2026-01-23 17:08:56','1','1','000000'),(2015705584999817217,2014626187924357121,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','1','000000'),(2015705584999817218,2014626187924357121,'submit',1,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',NULL,NULL,'PASS',NULL,'470,200;823,200','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','1','000000'),(2015705584999817219,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221',1,'submit',NULL,NULL,'PASS',NULL,'665,159;665,139;420,139;420,160','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','1','000000'),(2015705584999817220,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',1,'end',NULL,NULL,'PASS',NULL,'923,202;1026,202','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','1','000000'),(2015705584999817221,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',1,'db6c583e-e279-409e-806d-86974ff96221',NULL,NULL,'REJECT',NULL,'873,162;873,139;665,139;665,159','2026-01-26 16:37:16','1','2026-01-26 16:37:16','1','1','000000'),(2015710442758823937,2015705700192182274,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;380,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823938,2015705700192182274,'submit',1,'a3a62597-df03-4980-92cb-b34855a28447',NULL,NULL,'PASS',NULL,'480,200;559,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823939,2015705700192182274,'a3a62597-df03-4980-92cb-b34855a28447',1,'86830fe4-410f-4d9d-a023-8136734c915e',NULL,NULL,'PASS',NULL,'659,200;730,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823940,2015705700192182274,'a3a62597-df03-4980-92cb-b34855a28447',1,'submit',NULL,NULL,'REJECT',NULL,'609,159;609,139;430,139;430,160','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823941,2015705700192182274,'86830fe4-410f-4d9d-a023-8136734c915e',1,'a3a62597-df03-4980-92cb-b34855a28447',NULL,NULL,'REJECT',NULL,'780,159;780,139;609,139;609,159','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823942,2015705700192182274,'86830fe4-410f-4d9d-a023-8136734c915e',1,'71c191c3-1bd4-4f78-8533-f87bd3307166',NULL,NULL,'PASS',NULL,'830,200;915,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823943,2015705700192182274,'6cf6b743-347d-4ed1-9cf7-e24e07eeebd1',1,'9f3ac017-cc42-4c40-926f-2df3ce33e4fa',NULL,NULL,'PASS',NULL,'1368,200;1483,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823944,2015705700192182274,'71c191c3-1bd4-4f78-8533-f87bd3307166',1,'fb0b2fec-17cb-45bb-923d-5875c5ef0830',NULL,NULL,'PASS',NULL,'1015,200;1085,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823945,2015705700192182274,'fb0b2fec-17cb-45bb-923d-5875c5ef0830',1,'6cf6b743-347d-4ed1-9cf7-e24e07eeebd1',NULL,NULL,'PASS',NULL,'1185,200;1268,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2015710442758823946,2015705700192182274,'9f3ac017-cc42-4c40-926f-2df3ce33e4fa',1,'end',NULL,NULL,'PASS',NULL,'1583,200;1663,200','2026-01-26 16:56:34','1','2026-01-26 16:56:34','1','1','000000'),(2033463324874596354,2014626187924357121,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','1','000000'),(2033463324874596355,2014626187924357121,'submit',1,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',NULL,NULL,'PASS',NULL,'470,200;823,200','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','1','000000'),(2033463324874596356,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221',1,'submit',NULL,NULL,'PASS',NULL,'665,159;665,139;420,139;420,160','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','1','000000'),(2033463324874596357,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',1,'end',NULL,NULL,'PASS',NULL,'923,202;1026,202','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','1','000000'),(2033463324874596358,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',1,'db6c583e-e279-409e-806d-86974ff96221',NULL,NULL,'REJECT',NULL,'873,162;873,139;665,139;665,159','2026-03-16 16:40:11','1','2026-03-16 16:40:11','1','1','000000'),(2033463654911795201,2014626187924357121,'start',0,'submit',NULL,NULL,'PASS',NULL,'280,200;370,200','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','0','000000'),(2033463654911795202,2014626187924357121,'submit',1,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',NULL,NULL,'PASS',NULL,'470,200;823,200','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','0','000000'),(2033463654911795203,2014626187924357121,'db6c583e-e279-409e-806d-86974ff96221',1,'submit',NULL,NULL,'PASS',NULL,'665,159;665,139;420,139;420,160','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','0','000000'),(2033463654911795204,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',1,'end',NULL,NULL,'PASS',NULL,'923,202;1026,202','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','0','000000'),(2033463654911795205,2014626187924357121,'bd44c849-61b7-4abc-8eb8-1e3f5664c202',1,'db6c583e-e279-409e-806d-86974ff96221',NULL,NULL,'REJECT',NULL,'873,162;873,139;665,139;665,159','2026-03-16 16:41:30','1','2026-03-16 16:41:30','1','0','000000');
/*!40000 ALTER TABLE `flow_skip` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_spel`
--

DROP TABLE IF EXISTS `flow_spel`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_spel` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `component_name` varchar(255) DEFAULT NULL COMMENT '组件名称',
  `method_name` varchar(255) DEFAULT NULL COMMENT '方法名',
  `method_params` varchar(255) DEFAULT NULL COMMENT '参数',
  `view_spel` varchar(255) DEFAULT NULL COMMENT '预览spel表达式',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程spel表达式定义表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_spel`
--

LOCK TABLES `flow_spel` WRITE;
/*!40000 ALTER TABLE `flow_spel` DISABLE KEYS */;
INSERT INTO `flow_spel` VALUES (1,'spelRuleComponent','selectDeptLeaderById','initiatorDeptId','#{@spelRuleComponent.selectDeptLeaderById(#initiatorDeptId)}','根据部门id获取部门负责人','0','0',103,1,'2026-01-23 15:41:28',1,'2026-01-23 15:41:28'),(2,NULL,NULL,'initiator','${initiator}','流程发起人','0','0',103,1,'2026-01-23 15:41:28',1,'2026-01-23 15:41:28');
/*!40000 ALTER TABLE `flow_spel` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_task`
--

DROP TABLE IF EXISTS `flow_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_task` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `definition_id` bigint(20) NOT NULL COMMENT '对应flow_definition表的id',
  `instance_id` bigint(20) NOT NULL COMMENT '对应flow_instance表的id',
  `node_code` varchar(100) NOT NULL COMMENT '节点编码',
  `node_name` varchar(100) DEFAULT NULL COMMENT '节点名称',
  `node_type` tinyint(1) NOT NULL COMMENT '节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
  `flow_status` varchar(20) NOT NULL COMMENT '流程状态（0待提交 1审批中 2审批通过 4终止 5作废 6撤销 8已完成 9已退回 10失效 11拿回）',
  `form_custom` char(1) DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
  `form_path` varchar(100) DEFAULT NULL COMMENT '审批表单路径',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新人',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='待办任务表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_task`
--

LOCK TABLES `flow_task` WRITE;
/*!40000 ALTER TABLE `flow_task` DISABLE KEYS */;
/*!40000 ALTER TABLE `flow_task` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flow_user`
--

DROP TABLE IF EXISTS `flow_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flow_user` (
  `id` bigint(20) NOT NULL COMMENT '主键id',
  `type` char(1) NOT NULL COMMENT '人员类型（1待办任务的审批人权限 2待办任务的转办人权限 3待办任务的委托人权限）',
  `processed_by` varchar(80) DEFAULT NULL COMMENT '权限人',
  `associated` bigint(20) NOT NULL COMMENT '任务表id',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` varchar(80) DEFAULT NULL COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '创建人',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  `tenant_id` varchar(40) DEFAULT NULL COMMENT '租户id',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `user_processed_type` (`processed_by`,`type`),
  KEY `user_associated` (`associated`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flow_user`
--

LOCK TABLES `flow_user` WRITE;
/*!40000 ALTER TABLE `flow_user` DISABLE KEYS */;
/*!40000 ALTER TABLE `flow_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `gen_table`
--

DROP TABLE IF EXISTS `gen_table`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `gen_table` (
  `table_id` bigint(20) NOT NULL COMMENT '编号',
  `data_name` varchar(200) DEFAULT '' COMMENT '数据源名称',
  `table_name` varchar(200) DEFAULT '' COMMENT '表名称',
  `table_comment` varchar(500) DEFAULT '' COMMENT '表描述',
  `sub_table_name` varchar(64) DEFAULT NULL COMMENT '关联子表的表名',
  `sub_table_fk_name` varchar(64) DEFAULT NULL COMMENT '子表关联的外键名',
  `class_name` varchar(100) DEFAULT '' COMMENT '实体类名称',
  `tpl_category` varchar(200) DEFAULT 'crud' COMMENT '使用的模板（crud单表操作 tree树表操作）',
  `package_name` varchar(100) DEFAULT NULL COMMENT '生成包路径',
  `module_name` varchar(30) DEFAULT NULL COMMENT '生成模块名',
  `business_name` varchar(30) DEFAULT NULL COMMENT '生成业务名',
  `function_name` varchar(50) DEFAULT NULL COMMENT '生成功能名',
  `function_author` varchar(50) DEFAULT NULL COMMENT '生成功能作者',
  `gen_type` char(1) DEFAULT '0' COMMENT '生成代码方式（0zip压缩包 1自定义路径）',
  `gen_path` varchar(200) DEFAULT '/' COMMENT '生成路径（不填默认项目路径）',
  `options` varchar(1000) DEFAULT NULL COMMENT '其它生成选项',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`table_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代码生成业务表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `gen_table`
--

LOCK TABLES `gen_table` WRITE;
/*!40000 ALTER TABLE `gen_table` DISABLE KEYS */;
INSERT INTO `gen_table` VALUES (2014615185606459394,'master','sys_client','系统授权表',NULL,NULL,'SysClient','crud','org.dromara.system','system','client','系统授权','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25',NULL),(2014615186864750593,'master','sys_config','参数配置表',NULL,NULL,'SysConfig','crud','org.dromara.system','system','config','参数配置','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25',NULL),(2014615187728777218,'master','sys_dict_data','字典数据表',NULL,NULL,'SysDictData','crud','org.dromara.system','system','dictData','字典数据','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25',NULL),(2014615188576026626,'master','sys_logininfor','系统访问记录',NULL,NULL,'SysLogininfor','crud','org.dromara.system','system','logininfor','系统访问记录','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25',NULL),(2014615189289058306,'master','sys_notice','通知公告表',NULL,NULL,'SysNotice','crud','org.dromara.system','system','notice','通知公告','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26',NULL),(2014615190073393153,'master','sys_oss','OSS对象存储表',NULL,NULL,'SysOss','crud','org.dromara.system','system','oss','OSS对象存储','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26',NULL),(2014615190786424834,'master','sys_oss_config','对象存储配置表',NULL,NULL,'SysOssConfig','crud','org.dromara.system','system','ossConfig','对象存储配置','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26',NULL),(2014615192095047682,'master','test_demo','测试单表',NULL,NULL,'TestDemo','crud','org.dromara.system','system','demo','测试单','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26',NULL),(2014615192887771137,'master','test_leave','请假申请表',NULL,NULL,'TestLeave','crud','org.dromara.system','system','leave','请假申请','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26',NULL),(2014615194133479426,'master','test_tree','测试树表',NULL,NULL,'TestTree','crud','org.dromara.system','system','tree','测试树','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27',NULL),(2014615312974888962,'master','sys_dept','部门表',NULL,NULL,'SysDept','crud','org.dromara.system','system','dept','部门','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55',NULL),(2014615313826332673,'master','sys_social','社会化关系表',NULL,NULL,'SysSocial','crud','org.dromara.system','system','social','社会化关系','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55',NULL),(2014615314942017538,'master','sys_tenant','租户表',NULL,NULL,'SysTenant','crud','org.dromara.system','system','tenant','租户','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55',NULL),(2014615315864764418,'master','sys_tenant_package','租户套餐表',NULL,NULL,'SysTenantPackage','crud','org.dromara.system','system','tenantPackage','租户套餐','Lion Li','0','/',NULL,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56',NULL);
/*!40000 ALTER TABLE `gen_table` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `gen_table_column`
--

DROP TABLE IF EXISTS `gen_table_column`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `gen_table_column` (
  `column_id` bigint(20) NOT NULL COMMENT '编号',
  `table_id` bigint(20) DEFAULT NULL COMMENT '归属表编号',
  `column_name` varchar(200) DEFAULT NULL COMMENT '列名称',
  `column_comment` varchar(500) DEFAULT NULL COMMENT '列描述',
  `column_type` varchar(100) DEFAULT NULL COMMENT '列类型',
  `java_type` varchar(500) DEFAULT NULL COMMENT 'JAVA类型',
  `java_field` varchar(200) DEFAULT NULL COMMENT 'JAVA字段名',
  `is_pk` char(1) DEFAULT NULL COMMENT '是否主键（1是）',
  `is_increment` char(1) DEFAULT NULL COMMENT '是否自增（1是）',
  `is_required` char(1) DEFAULT NULL COMMENT '是否必填（1是）',
  `is_insert` char(1) DEFAULT NULL COMMENT '是否为插入字段（1是）',
  `is_edit` char(1) DEFAULT NULL COMMENT '是否编辑字段（1是）',
  `is_list` char(1) DEFAULT NULL COMMENT '是否列表字段（1是）',
  `is_query` char(1) DEFAULT NULL COMMENT '是否查询字段（1是）',
  `query_type` varchar(200) DEFAULT 'EQ' COMMENT '查询方式（等于、不等于、大于、小于、范围）',
  `html_type` varchar(200) DEFAULT NULL COMMENT '显示类型（文本框、文本域、下拉框、复选框、单选框、日期控件）',
  `dict_type` varchar(200) DEFAULT '' COMMENT '字典类型',
  `sort` int(11) DEFAULT NULL COMMENT '排序',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`column_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代码生成业务表字段';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `gen_table_column`
--

LOCK TABLES `gen_table_column` WRITE;
/*!40000 ALTER TABLE `gen_table_column` DISABLE KEYS */;
INSERT INTO `gen_table_column` VALUES (2014615186399182850,2014615185606459394,'id','id','bigint(20)','Long','id','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182851,2014615185606459394,'client_id','客户端id','varchar(64)','String','clientId','0','0','0','1','1','1','1','EQ','input','',2,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182852,2014615185606459394,'client_key','客户端key','varchar(32)','String','clientKey','0','0','0','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182853,2014615185606459394,'client_secret','客户端秘钥','varchar(255)','String','clientSecret','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182854,2014615185606459394,'grant_type','授权类型','varchar(255)','String','grantType','0','0','0','1','1','1','1','EQ','select','',5,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182855,2014615185606459394,'device_type','设备类型','varchar(32)','String','deviceType','0','0','0','1','1','1','1','EQ','select','',6,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182856,2014615185606459394,'active_timeout','token活跃超时时间','int(11)','Long','activeTimeout','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182857,2014615185606459394,'timeout','token固定超时','int(11)','Long','timeout','0','0','0','1','1','1','1','EQ','input','',8,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182858,2014615185606459394,'status','状态（0正常 1停用）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',9,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182859,2014615185606459394,'del_flag','删除标志（0代表存在 1代表删除）','char(1)','String','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186399182860,2014615185606459394,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',11,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186466291713,2014615185606459394,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',12,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186466291714,2014615185606459394,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',13,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186466291715,2014615185606459394,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',14,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615186466291716,2014615185606459394,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',15,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427202,2014615186864750593,'config_id','参数主键','bigint(20)','Long','configId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427203,2014615186864750593,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427204,2014615186864750593,'config_name','参数名称','varchar(100)','String','configName','0','0','0','1','1','1','1','LIKE','input','',3,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427205,2014615186864750593,'config_key','参数键名','varchar(100)','String','configKey','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427206,2014615186864750593,'config_value','参数键值','varchar(500)','String','configValue','0','0','0','1','1','1','1','EQ','textarea','',5,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427207,2014615186864750593,'config_type','系统内置（Y是 N否）','char(1)','String','configType','0','0','0','1','1','1','1','EQ','select','',6,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427208,2014615186864750593,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',7,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427209,2014615186864750593,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187397427210,2014615186864750593,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',9,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187464536066,2014615186864750593,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187464536067,2014615186864750593,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',11,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615187464536068,2014615186864750593,'remark','备注','varchar(500)','String','remark','0','0','0','1','1','1',NULL,'EQ','textarea','',12,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738626,2014615187728777218,'dict_code','字典编码','bigint(20)','Long','dictCode','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738627,2014615187728777218,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738628,2014615187728777218,'dict_sort','字典排序','int(4)','Long','dictSort','0','0','0','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738629,2014615187728777218,'dict_label','字典标签','varchar(100)','String','dictLabel','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738630,2014615187728777218,'dict_value','字典键值','varchar(100)','String','dictValue','0','0','0','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738631,2014615187728777218,'dict_type','字典类型','varchar(100)','String','dictType','0','0','0','1','1','1','1','EQ','select','',6,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738632,2014615187728777218,'css_class','样式属性（其他样式扩展）','varchar(100)','String','cssClass','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738633,2014615187728777218,'list_class','表格回显样式','varchar(100)','String','listClass','0','0','0','1','1','1','1','EQ','input','',8,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738634,2014615187728777218,'is_default','是否默认（Y是 N否）','char(1)','String','isDefault','0','0','0','1','1','1','1','EQ','input','',9,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188051738635,2014615187728777218,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188114653185,2014615187728777218,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',11,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188114653186,2014615187728777218,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',12,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188114653187,2014615187728777218,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',13,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188114653188,2014615187728777218,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',14,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188114653189,2014615187728777218,'remark','备注','varchar(500)','String','remark','0','0','0','1','1','1',NULL,'EQ','textarea','',15,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188898988033,2014615188576026626,'info_id','访问ID','bigint(20)','Long','infoId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188898988034,2014615188576026626,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188898988035,2014615188576026626,'user_name','用户账号','varchar(50)','String','userName','0','0','0','1','1','1','1','LIKE','input','',3,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188898988036,2014615188576026626,'client_key','客户端','varchar(32)','String','clientKey','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188898988037,2014615188576026626,'device_type','设备类型','varchar(32)','String','deviceType','0','0','0','1','1','1','1','EQ','select','',5,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188898988038,2014615188576026626,'ipaddr','登录IP地址','varchar(128)','String','ipaddr','0','0','0','1','1','1','1','EQ','input','',6,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188961902594,2014615188576026626,'login_location','登录地点','varchar(255)','String','loginLocation','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188961902595,2014615188576026626,'browser','浏览器类型','varchar(50)','String','browser','0','0','0','1','1','1','1','EQ','input','',8,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188961902596,2014615188576026626,'os','操作系统','varchar(50)','String','os','0','0','0','1','1','1','1','EQ','input','',9,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188961902597,2014615188576026626,'status','登录状态（0成功 1失败）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',10,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188961902598,2014615188576026626,'msg','提示消息','varchar(255)','String','msg','0','0','0','1','1','1','1','EQ','input','',11,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615188961902599,2014615188576026626,'login_time','访问时间','datetime','Date','loginTime','0','0','0','1','1','1','1','EQ','datetime','',12,103,1,'2026-01-23 16:24:25',1,'2026-01-23 16:24:25'),(2014615189674934273,2014615189289058306,'notice_id','公告ID','bigint(20)','Long','noticeId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934274,2014615189289058306,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934275,2014615189289058306,'notice_title','公告标题','varchar(50)','String','noticeTitle','0','0','1','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934276,2014615189289058306,'notice_type','公告类型（1通知 2公告）','char(1)','String','noticeType','0','0','1','1','1','1','1','EQ','select','',4,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934277,2014615189289058306,'notice_content','公告内容','longblob','String','noticeContent','0','0','0','1','1','1','1','EQ','editor','',5,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934278,2014615189289058306,'status','公告状态（0正常 1关闭）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',6,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934279,2014615189289058306,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',7,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934280,2014615189289058306,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934281,2014615189289058306,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',9,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934282,2014615189289058306,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934283,2014615189289058306,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',11,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615189674934284,2014615189289058306,'remark','备注','varchar(255)','String','remark','0','0','0','1','1','1',NULL,'EQ','input','',12,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548865,2014615190073393153,'oss_id','对象存储主键','bigint(20)','Long','ossId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548866,2014615190073393153,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548867,2014615190073393153,'file_name','文件名','varchar(255)','String','fileName','0','0','1','1','1','1','1','LIKE','input','',3,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548868,2014615190073393153,'original_name','原名','varchar(255)','String','originalName','0','0','1','1','1','1','1','LIKE','input','',4,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548869,2014615190073393153,'file_suffix','文件后缀名','varchar(10)','String','fileSuffix','0','0','1','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548870,2014615190073393153,'url','URL地址','varchar(500)','String','url','0','0','1','1','1','1','1','EQ','textarea','',6,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548871,2014615190073393153,'ext1','扩展字段','text','String','ext1','0','0','0','1','1','1','1','EQ','textarea','',7,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548872,2014615190073393153,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548873,2014615190073393153,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',9,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548874,2014615190073393153,'create_by','上传人','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548875,2014615190073393153,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',11,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548876,2014615190073393153,'update_by','更新人','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',12,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615190400548877,2014615190073393153,'service','服务商','varchar(20)','String','service','0','0','1','1','1','1','1','EQ','input','',13,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712833,2014615190786424834,'oss_config_id','主键','bigint(20)','Long','ossConfigId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712834,2014615190786424834,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712835,2014615190786424834,'config_key','配置key','varchar(20)','String','configKey','0','0','1','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712836,2014615190786424834,'access_key','accessKey','varchar(255)','String','accessKey','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712837,2014615190786424834,'secret_key','秘钥','varchar(255)','String','secretKey','0','0','0','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712838,2014615190786424834,'bucket_name','桶名称','varchar(255)','String','bucketName','0','0','0','1','1','1','1','LIKE','input','',6,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712839,2014615190786424834,'prefix','前缀','varchar(255)','String','prefix','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712840,2014615190786424834,'endpoint','访问站点','varchar(255)','String','endpoint','0','0','0','1','1','1','1','EQ','input','',8,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712841,2014615190786424834,'domain','自定义域名','varchar(255)','String','domain','0','0','0','1','1','1','1','EQ','input','',9,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712842,2014615190786424834,'is_https','是否https（Y=是,N=否）','char(1)','String','isHttps','0','0','0','1','1','1','1','EQ','input','',10,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712843,2014615190786424834,'region','域','varchar(255)','String','region','0','0','0','1','1','1','1','EQ','input','',11,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712844,2014615190786424834,'access_policy','桶权限类型(0=private 1=public 2=custom)','char(1)','String','accessPolicy','0','0','1','1','1','1','1','EQ','input','',12,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712845,2014615190786424834,'status','是否默认（0=是,1=否）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',13,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712846,2014615190786424834,'ext1','扩展字段','varchar(255)','String','ext1','0','0','0','1','1','1','1','EQ','input','',14,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712847,2014615190786424834,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',15,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712848,2014615190786424834,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',16,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712849,2014615190786424834,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',17,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712850,2014615190786424834,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',18,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712851,2014615190786424834,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',19,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615191310712852,2014615190786424834,'remark','备注','varchar(500)','String','remark','0','0','0','1','1','1',NULL,'EQ','textarea','',20,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192489312258,2014615192095047682,'id','主键','bigint(20)','Long','id','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421121,2014615192095047682,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421122,2014615192095047682,'dept_id','部门id','bigint(20)','Long','deptId','0','0','0','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421123,2014615192095047682,'user_id','用户id','bigint(20)','Long','userId','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421124,2014615192095047682,'order_num','排序号','int(11)','Long','orderNum','0','0','0','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421125,2014615192095047682,'test_key','key键','varchar(255)','String','testKey','0','0','0','1','1','1','1','EQ','input','',6,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421126,2014615192095047682,'value','值','varchar(255)','String','value','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421127,2014615192095047682,'version','版本','int(11)','Long','version','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421128,2014615192095047682,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',9,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421129,2014615192095047682,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',10,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421130,2014615192095047682,'create_by','创建人','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',11,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421131,2014615192095047682,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',12,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421132,2014615192095047682,'update_by','更新人','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',13,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615192556421133,2014615192095047682,'del_flag','删除标志','int(11)','Long','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',14,103,1,'2026-01-23 16:24:26',1,'2026-01-23 16:24:26'),(2014615193542082562,2014615192887771137,'id','id','bigint(20)','Long','id','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082563,2014615192887771137,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082564,2014615192887771137,'apply_code','申请编号','varchar(50)','String','applyCode','0','0','1','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082565,2014615192887771137,'leave_type','请假类型','varchar(255)','String','leaveType','0','0','1','1','1','1','1','EQ','select','',4,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082566,2014615192887771137,'start_date','开始时间','datetime','Date','startDate','0','0','1','1','1','1','1','EQ','datetime','',5,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082567,2014615192887771137,'end_date','结束时间','datetime','Date','endDate','0','0','1','1','1','1','1','EQ','datetime','',6,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082568,2014615192887771137,'leave_days','请假天数','int(10)','Long','leaveDays','0','0','1','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082569,2014615192887771137,'remark','请假原因','varchar(255)','String','remark','0','0','0','1','1','1',NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082570,2014615192887771137,'status','状态','varchar(255)','String','status','0','0','0','1','1','1','1','EQ','radio','',9,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082571,2014615192887771137,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082572,2014615192887771137,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',11,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082573,2014615192887771137,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',12,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082574,2014615192887771137,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',13,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615193542082575,2014615192887771137,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',14,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790850,2014615194133479426,'id','主键','bigint(20)','Long','id','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790851,2014615194133479426,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790852,2014615194133479426,'parent_id','父id','bigint(20)','Long','parentId','0','0','0','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790853,2014615194133479426,'dept_id','部门id','bigint(20)','Long','deptId','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790854,2014615194133479426,'user_id','用户id','bigint(20)','Long','userId','0','0','0','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790855,2014615194133479426,'tree_name','值','varchar(255)','String','treeName','0','0','0','1','1','1','1','LIKE','input','',6,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790856,2014615194133479426,'version','版本','int(11)','Long','version','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',7,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790857,2014615194133479426,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194787790858,2014615194133479426,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',9,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194854899714,2014615194133479426,'create_by','创建人','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194854899715,2014615194133479426,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',11,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194854899716,2014615194133479426,'update_by','更新人','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',12,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615194854899717,2014615194133479426,'del_flag','删除标志','int(11)','Long','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',13,103,1,'2026-01-23 16:24:27',1,'2026-01-23 16:24:27'),(2014615313369153538,2014615312974888962,'dept_id','部门id','bigint(20)','Long','deptId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153539,2014615312974888962,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153540,2014615312974888962,'parent_id','父部门id','bigint(20)','Long','parentId','0','0','0','1','1','1','1','EQ','input','',3,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153541,2014615312974888962,'ancestors','祖级列表','varchar(500)','String','ancestors','0','0','0','1','1','1','1','EQ','textarea','',4,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153542,2014615312974888962,'dept_name','部门名称','varchar(30)','String','deptName','0','0','0','1','1','1','1','LIKE','input','',5,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153543,2014615312974888962,'dept_category','部门类别编码','varchar(100)','String','deptCategory','0','0','0','1','1','1','1','EQ','input','',6,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153544,2014615312974888962,'order_num','显示顺序','int(4)','Long','orderNum','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153545,2014615312974888962,'leader','负责人','bigint(20)','Long','leader','0','0','0','1','1','1','1','EQ','input','',8,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153546,2014615312974888962,'phone','联系电话','varchar(11)','String','phone','0','0','0','1','1','1','1','EQ','input','',9,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153547,2014615312974888962,'email','邮箱','varchar(50)','String','email','0','0','0','1','1','1','1','EQ','input','',10,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153548,2014615312974888962,'status','部门状态（0正常 1停用）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',11,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153549,2014615312974888962,'del_flag','删除标志（0代表存在 1代表删除）','char(1)','String','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',12,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153550,2014615312974888962,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',13,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153551,2014615312974888962,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',14,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153552,2014615312974888962,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',15,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153553,2014615312974888962,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',16,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615313369153554,2014615312974888962,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',17,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488386,2014615313826332673,'id','主键','bigint(20)','Long','id','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488387,2014615313826332673,'user_id','用户ID','bigint(20)','Long','userId','0','0','1','1','1','1','1','EQ','input','',2,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488388,2014615313826332673,'tenant_id','租户id','varchar(20)','String','tenantId','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',3,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488389,2014615313826332673,'auth_id','平台+平台唯一id','varchar(255)','String','authId','0','0','1','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488390,2014615313826332673,'source','用户来源','varchar(255)','String','source','0','0','1','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488391,2014615313826332673,'open_id','平台编号唯一id','varchar(255)','String','openId','0','0','0','1','1','1','1','EQ','input','',6,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314153488392,2014615313826332673,'user_name','登录账号','varchar(30)','String','userName','0','0','1','1','1','1','1','LIKE','input','',7,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597250,2014615313826332673,'nick_name','用户昵称','varchar(30)','String','nickName','0','0','0','1','1','1','1','LIKE','input','',8,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597251,2014615313826332673,'email','用户邮箱','varchar(255)','String','email','0','0','0','1','1','1','1','EQ','input','',9,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597252,2014615313826332673,'avatar','头像地址','varchar(500)','String','avatar','0','0','0','1','1','1','1','EQ','textarea','',10,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597253,2014615313826332673,'access_token','用户的授权令牌','varchar(2000)','String','accessToken','0','0','1','1','1','1','1','EQ','textarea','',11,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597254,2014615313826332673,'expire_in','用户的授权令牌的有效期，部分平台可能没有','int(11)','Long','expireIn','0','0','0','1','1','1','1','EQ','input','',12,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597255,2014615313826332673,'refresh_token','刷新令牌，部分平台可能没有','varchar(255)','String','refreshToken','0','0','0','1','1','1','1','EQ','input','',13,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597256,2014615313826332673,'access_code','平台的授权信息，部分平台可能没有','varchar(2000)','String','accessCode','0','0','0','1','1','1','1','EQ','textarea','',14,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597257,2014615313826332673,'union_id','用户的 unionid','varchar(255)','String','unionId','0','0','0','1','1','1','1','EQ','input','',15,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597258,2014615313826332673,'scope','授予的权限，部分平台可能没有','varchar(255)','String','scope','0','0','0','1','1','1','1','EQ','input','',16,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597259,2014615313826332673,'token_type','个别平台的授权信息，部分平台可能没有','varchar(255)','String','tokenType','0','0','0','1','1','1','1','EQ','select','',17,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597260,2014615313826332673,'id_token','id token，部分平台可能没有','varchar(2000)','String','idToken','0','0','0','1','1','1','1','EQ','textarea','',18,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597261,2014615313826332673,'mac_algorithm','小米平台用户的附带属性，部分平台可能没有','varchar(255)','String','macAlgorithm','0','0','0','1','1','1','1','EQ','input','',19,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597262,2014615313826332673,'mac_key','小米平台用户的附带属性，部分平台可能没有','varchar(255)','String','macKey','0','0','0','1','1','1','1','EQ','input','',20,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597263,2014615313826332673,'code','用户的授权code，部分平台可能没有','varchar(255)','String','code','0','0','0','1','1','1','1','EQ','input','',21,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597264,2014615313826332673,'oauth_token','Twitter平台用户的附带属性，部分平台可能没有','varchar(255)','String','oauthToken','0','0','0','1','1','1','1','EQ','input','',22,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597265,2014615313826332673,'oauth_token_secret','Twitter平台用户的附带属性，部分平台可能没有','varchar(255)','String','oauthTokenSecret','0','0','0','1','1','1','1','EQ','input','',23,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597266,2014615313826332673,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',24,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597267,2014615313826332673,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',25,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597268,2014615313826332673,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',26,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597269,2014615313826332673,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',27,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597270,2014615313826332673,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',28,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615314220597271,2014615313826332673,'del_flag','删除标志（0代表存在 1代表删除）','char(1)','String','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',29,103,1,'2026-01-23 16:24:55',1,'2026-01-23 16:24:55'),(2014615315340476418,2014615314942017538,'id','id','bigint(20)','Long','id','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476419,2014615314942017538,'tenant_id','租户编号','varchar(20)','String','tenantId','0','0','1',NULL,NULL,NULL,NULL,'EQ','input','',2,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476420,2014615314942017538,'contact_user_name','联系人','varchar(20)','String','contactUserName','0','0','0','1','1','1','1','LIKE','input','',3,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476421,2014615314942017538,'contact_phone','联系电话','varchar(20)','String','contactPhone','0','0','0','1','1','1','1','EQ','input','',4,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476422,2014615314942017538,'company_name','企业名称','varchar(30)','String','companyName','0','0','0','1','1','1','1','LIKE','input','',5,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476423,2014615314942017538,'license_number','统一社会信用代码','varchar(30)','String','licenseNumber','0','0','0','1','1','1','1','EQ','input','',6,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476424,2014615314942017538,'address','地址','varchar(200)','String','address','0','0','0','1','1','1','1','EQ','input','',7,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476425,2014615314942017538,'intro','企业简介','varchar(200)','String','intro','0','0','0','1','1','1','1','EQ','input','',8,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476426,2014615314942017538,'domain','域名','varchar(200)','String','domain','0','0','0','1','1','1','1','EQ','input','',9,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476427,2014615314942017538,'remark','备注','varchar(200)','String','remark','0','0','0','1','1','1',NULL,'EQ','input','',10,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476428,2014615314942017538,'package_id','租户套餐编号','bigint(20)','Long','packageId','0','0','0','1','1','1','1','EQ','input','',11,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476429,2014615314942017538,'expire_time','过期时间','datetime','Date','expireTime','0','0','0','1','1','1','1','EQ','datetime','',12,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476430,2014615314942017538,'account_count','用户数量（-1不限制）','int(11)','Long','accountCount','0','0','0','1','1','1','1','EQ','input','',13,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476431,2014615314942017538,'status','租户状态（0正常 1停用）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',14,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476432,2014615314942017538,'del_flag','删除标志（0代表存在 1代表删除）','char(1)','String','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',15,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476433,2014615314942017538,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',16,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476434,2014615314942017538,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',17,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476435,2014615314942017538,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',18,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476436,2014615314942017538,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',19,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615315340476437,2014615314942017538,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',20,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316187725826,2014615315864764418,'package_id','租户套餐id','bigint(20)','Long','packageId','1','0','1',NULL,'1','1',NULL,'EQ','input','',1,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834689,2014615315864764418,'package_name','套餐名称','varchar(20)','String','packageName','0','0','0','1','1','1','1','LIKE','input','',2,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834690,2014615315864764418,'menu_ids','关联菜单id','varchar(3000)','String','menuIds','0','0','0','1','1','1','1','EQ','textarea','',3,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834691,2014615315864764418,'remark','备注','varchar(200)','String','remark','0','0','0','1','1','1',NULL,'EQ','input','',4,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834692,2014615315864764418,'menu_check_strictly','菜单树选择项是否关联显示','tinyint(1)','Long','menuCheckStrictly','0','0','0','1','1','1','1','EQ','input','',5,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834693,2014615315864764418,'status','状态（0正常 1停用）','char(1)','String','status','0','0','0','1','1','1','1','EQ','radio','',6,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834694,2014615315864764418,'del_flag','删除标志（0代表存在 1代表删除）','char(1)','String','delFlag','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',7,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834695,2014615315864764418,'create_dept','创建部门','bigint(20)','Long','createDept','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',8,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834696,2014615315864764418,'create_by','创建者','bigint(20)','Long','createBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',9,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834697,2014615315864764418,'create_time','创建时间','datetime','Date','createTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',10,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834698,2014615315864764418,'update_by','更新者','bigint(20)','Long','updateBy','0','0','0',NULL,NULL,NULL,NULL,'EQ','input','',11,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56'),(2014615316254834699,2014615315864764418,'update_time','更新时间','datetime','Date','updateTime','0','0','0',NULL,NULL,NULL,NULL,'EQ','datetime','',12,103,1,'2026-01-23 16:24:56',1,'2026-01-23 16:24:56');
/*!40000 ALTER TABLE `gen_table_column` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_distributed_lock`
--

DROP TABLE IF EXISTS `sj_distributed_lock`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_distributed_lock` (
  `name` varchar(64) NOT NULL COMMENT '锁名称',
  `lock_until` timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '锁定时长',
  `locked_at` timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '锁定时间',
  `locked_by` varchar(255) NOT NULL COMMENT '锁定者',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='锁定表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_distributed_lock`
--

LOCK TABLES `sj_distributed_lock` WRITE;
/*!40000 ALTER TABLE `sj_distributed_lock` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_distributed_lock` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_group_config`
--

DROP TABLE IF EXISTS `sj_group_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_group_config` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL DEFAULT '' COMMENT '组名称',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '组描述',
  `token` varchar(64) NOT NULL DEFAULT 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT' COMMENT 'token',
  `group_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '组状态 0、未启用 1、启用',
  `version` int(11) NOT NULL COMMENT '版本号',
  `group_partition` int(11) NOT NULL COMMENT '分区',
  `id_generator_mode` tinyint(4) NOT NULL DEFAULT '1' COMMENT '唯一id生成模式 默认号段模式',
  `init_scene` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否初始化场景 0:否 1:是',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_namespace_id_group_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COMMENT='组配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_group_config`
--

LOCK TABLES `sj_group_config` WRITE;
/*!40000 ALTER TABLE `sj_group_config` DISABLE KEYS */;
INSERT INTO `sj_group_config` VALUES (1,'dev','ruoyi_group','','SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT',1,1,0,1,1,'2026-01-23 15:29:37','2026-01-23 15:29:37'),(2,'prod','ruoyi_group','','SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT',1,1,0,1,1,'2026-01-23 15:29:38','2026-01-23 15:29:38');
/*!40000 ALTER TABLE `sj_group_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_job`
--

DROP TABLE IF EXISTS `sj_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_job` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `job_name` varchar(64) NOT NULL COMMENT '名称',
  `args_str` text COMMENT '执行方法参数',
  `args_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '参数类型 ',
  `next_trigger_at` bigint(13) NOT NULL COMMENT '下次触发时间',
  `job_status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '任务状态 0、关闭、1、开启',
  `task_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '任务类型 1、集群 2、广播 3、切片',
  `route_key` tinyint(4) NOT NULL DEFAULT '4' COMMENT '路由策略',
  `executor_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '执行器类型',
  `executor_info` varchar(255) DEFAULT NULL COMMENT '执行器名称',
  `trigger_type` tinyint(4) NOT NULL COMMENT '触发类型 1.CRON 表达式 2. 固定时间',
  `trigger_interval` varchar(255) NOT NULL COMMENT '间隔时长',
  `block_strategy` tinyint(4) NOT NULL DEFAULT '1' COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行 4、恢复',
  `executor_timeout` int(11) NOT NULL DEFAULT '0' COMMENT '任务执行超时时间，单位秒',
  `max_retry_times` int(11) NOT NULL DEFAULT '0' COMMENT '最大重试次数',
  `parallel_num` int(11) NOT NULL DEFAULT '1' COMMENT '并行数',
  `retry_interval` int(11) NOT NULL DEFAULT '0' COMMENT '重试间隔(s)',
  `bucket_index` int(11) NOT NULL DEFAULT '0' COMMENT 'bucket',
  `resident` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否是常驻任务',
  `notify_ids` varchar(128) NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
  `owner_id` bigint(20) DEFAULT NULL COMMENT '负责人id',
  `labels` varchar(512) DEFAULT '' COMMENT '标签',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '描述',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 1、删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`),
  KEY `idx_job_status_bucket_index` (`job_status`,`bucket_index`),
  KEY `idx_create_dt` (`create_dt`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COMMENT='任务信息';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_job`
--

LOCK TABLES `sj_job` WRITE;
/*!40000 ALTER TABLE `sj_job` DISABLE KEYS */;
INSERT INTO `sj_job` VALUES (1,'dev','ruoyi_group','demo-job',NULL,1,1774319706100,1,1,4,1,'testJobExecutor',2,'60',1,60,3,1,1,116,0,'',1,'','','',0,'2026-01-23 15:29:43','2026-03-24 10:34:04');
/*!40000 ALTER TABLE `sj_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_job_executor`
--

DROP TABLE IF EXISTS `sj_job_executor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_job_executor` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `executor_info` varchar(256) NOT NULL COMMENT '任务执行器名称',
  `executor_type` varchar(3) NOT NULL COMMENT '1:java 2:python 3:go',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`),
  KEY `idx_create_dt` (`create_dt`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COMMENT='任务执行器信息';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_job_executor`
--

LOCK TABLES `sj_job_executor` WRITE;
/*!40000 ALTER TABLE `sj_job_executor` DISABLE KEYS */;
INSERT INTO `sj_job_executor` VALUES (1,'dev','ruoyi_group','alipayBillTask','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(2,'dev','ruoyi_group','summaryBillTask','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(3,'dev','ruoyi_group','testJobExecutor','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(4,'dev','ruoyi_group','testBroadcastJob','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(5,'dev','ruoyi_group','org.dromara.job.snailjob.TestClassJobExecutor','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(6,'dev','ruoyi_group','testMapJobAnnotation','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(7,'dev','ruoyi_group','testMapReduceAnnotation1','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(8,'dev','ruoyi_group','testStaticShardingJob','1','2026-01-23 16:23:22','2026-01-23 16:23:22'),(9,'dev','ruoyi_group','wechatBillTask','1','2026-01-23 16:23:22','2026-01-23 16:23:22');
/*!40000 ALTER TABLE `sj_job_executor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_job_log_message`
--

DROP TABLE IF EXISTS `sj_job_log_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_job_log_message` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `job_id` bigint(20) NOT NULL COMMENT '任务信息id',
  `task_batch_id` bigint(20) NOT NULL COMMENT '任务批次id',
  `task_id` bigint(20) NOT NULL COMMENT '调度任务id',
  `message` longtext NOT NULL COMMENT '调度信息',
  `log_num` int(11) NOT NULL DEFAULT '1' COMMENT '日志数量',
  `real_time` bigint(13) NOT NULL DEFAULT '0' COMMENT '上报时间',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_task_batch_id_task_id` (`task_batch_id`,`task_id`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB AUTO_INCREMENT=711 DEFAULT CHARSET=utf8mb4 COMMENT='调度日志';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_job_log_message`
--

LOCK TABLES `sj_job_log_message` WRITE;
/*!40000 ALTER TABLE `sj_job_log_message` DISABLE KEYS */;
INSERT INTO `sj_job_log_message` VALUES (600,'dev','ruoyi_group',1,604,600,'[{\"time_stamp\":\"1773714463213\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[604] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714463214\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-604-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":604,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714463214\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-604-1\",\"message\":\"Task executed successfully taskBatchId:[604] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714463213,'','2026-03-17 10:27:48'),(601,'dev','ruoyi_group',1,605,601,'[{\"time_stamp\":\"1773714523190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[605] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714523191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-605-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":605,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714523192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-605-1\",\"message\":\"Task executed successfully taskBatchId:[605] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714523190,'','2026-03-17 10:28:48'),(602,'dev','ruoyi_group',1,606,602,'[{\"time_stamp\":\"1773714583202\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[606] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714583203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-606-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":606,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714583203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-606-1\",\"message\":\"Task executed successfully taskBatchId:[606] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714583202,'','2026-03-17 10:29:48'),(603,'dev','ruoyi_group',1,607,603,'[{\"time_stamp\":\"1773714643197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[607] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714643200\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-607-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":607,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714643200\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-607-1\",\"message\":\"Task executed successfully taskBatchId:[607] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714643197,'','2026-03-17 10:30:48'),(604,'dev','ruoyi_group',1,608,604,'[{\"time_stamp\":\"1773714703437\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[608] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714703438\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-608-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":608,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714703438\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-608-1\",\"message\":\"Task executed successfully taskBatchId:[608] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714703437,'','2026-03-17 10:31:48'),(605,'dev','ruoyi_group',1,609,605,'[{\"time_stamp\":\"1773714763196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-13\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[609] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714763197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-609-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":609,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714763197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-609-1\",\"message\":\"Task executed successfully taskBatchId:[609] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714763196,'','2026-03-17 10:32:48'),(606,'dev','ruoyi_group',1,610,606,'[{\"time_stamp\":\"1773714823204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-14\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[610] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714823204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-610-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":610,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714823205\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-610-1\",\"message\":\"Task executed successfully taskBatchId:[610] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714823204,'','2026-03-17 10:33:48'),(607,'dev','ruoyi_group',1,611,607,'[{\"time_stamp\":\"1773714883241\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-15\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[611] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714883242\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-611-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":611,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714883242\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-611-1\",\"message\":\"Task executed successfully taskBatchId:[611] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714883241,'','2026-03-17 10:34:48'),(608,'dev','ruoyi_group',1,612,608,'[{\"time_stamp\":\"1773714943203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-16\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[612] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773714943203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-612-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":612,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773714943203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-612-1\",\"message\":\"Task executed successfully taskBatchId:[612] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773714943203,'','2026-03-17 10:35:48'),(609,'dev','ruoyi_group',1,613,609,'[{\"time_stamp\":\"1773715003196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[613] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715003197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-613-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":613,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715003197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-613-1\",\"message\":\"Task executed successfully taskBatchId:[613] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715003196,'','2026-03-17 10:36:48'),(610,'dev','ruoyi_group',1,614,610,'[{\"time_stamp\":\"1773715063188\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[614] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715063189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-614-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":614,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715063189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-614-1\",\"message\":\"Task executed successfully taskBatchId:[614] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715063188,'','2026-03-17 10:37:48'),(611,'dev','ruoyi_group',1,615,611,'[{\"time_stamp\":\"1773715123195\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[615] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715123196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-615-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":615,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715123196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-615-1\",\"message\":\"Task executed successfully taskBatchId:[615] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715123195,'','2026-03-17 10:38:48'),(612,'dev','ruoyi_group',1,616,612,'[{\"time_stamp\":\"1773715183200\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[616] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715183200\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-616-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":616,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715183201\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-616-1\",\"message\":\"Task executed successfully taskBatchId:[616] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715183200,'','2026-03-17 10:39:48'),(613,'dev','ruoyi_group',1,617,613,'[{\"time_stamp\":\"1773715243188\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[617] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715243189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-617-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":617,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715243189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-617-1\",\"message\":\"Task executed successfully taskBatchId:[617] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715243188,'','2026-03-17 10:40:48'),(614,'dev','ruoyi_group',1,618,614,'[{\"time_stamp\":\"1773715303189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[618] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715303190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-618-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":618,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715303190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-618-1\",\"message\":\"Task executed successfully taskBatchId:[618] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715303189,'','2026-03-17 10:41:48'),(615,'dev','ruoyi_group',1,619,615,'[{\"time_stamp\":\"1773715363085\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[619] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715363086\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-619-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":619,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715363086\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-619-1\",\"message\":\"Task executed successfully taskBatchId:[619] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715363085,'','2026-03-17 10:42:48'),(616,'dev','ruoyi_group',1,620,616,'[{\"time_stamp\":\"1773715423192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[620] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715423193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-620-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":620,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715423193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-620-1\",\"message\":\"Task executed successfully taskBatchId:[620] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715423192,'','2026-03-17 10:43:48'),(617,'dev','ruoyi_group',1,621,617,'[{\"time_stamp\":\"1773715483087\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[621] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715483088\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-621-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":621,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715483088\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-621-1\",\"message\":\"Task executed successfully taskBatchId:[621] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715483087,'','2026-03-17 10:44:48'),(618,'dev','ruoyi_group',1,622,618,'[{\"time_stamp\":\"1773715543191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[622] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715543192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-622-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":622,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715543192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-622-1\",\"message\":\"Task executed successfully taskBatchId:[622] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715543191,'','2026-03-17 10:45:48'),(619,'dev','ruoyi_group',1,623,619,'[{\"time_stamp\":\"1773715603190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[623] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715603192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-623-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":623,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715603192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-623-1\",\"message\":\"Task executed successfully taskBatchId:[623] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715603190,'','2026-03-17 10:46:48'),(620,'dev','ruoyi_group',1,624,620,'[{\"time_stamp\":\"1773715663198\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[624] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715663199\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-624-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":624,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715663199\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-624-1\",\"message\":\"Task executed successfully taskBatchId:[624] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715663198,'','2026-03-17 10:47:48'),(621,'dev','ruoyi_group',1,625,621,'[{\"time_stamp\":\"1773715723196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-13\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[625] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715723197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-625-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":625,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715723198\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-625-1\",\"message\":\"Task executed successfully taskBatchId:[625] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715723196,'','2026-03-17 10:48:48'),(622,'dev','ruoyi_group',1,626,622,'[{\"time_stamp\":\"1773715783192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-14\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[626] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715783193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-626-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":626,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715783193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-626-1\",\"message\":\"Task executed successfully taskBatchId:[626] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715783192,'','2026-03-17 10:49:48'),(623,'dev','ruoyi_group',1,627,623,'[{\"time_stamp\":\"1773715843187\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-15\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[627] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715843189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-627-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":627,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715843189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-627-1\",\"message\":\"Task executed successfully taskBatchId:[627] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715843187,'','2026-03-17 10:50:48'),(624,'dev','ruoyi_group',1,628,624,'[{\"time_stamp\":\"1773715903204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-16\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[628] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715903205\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-628-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":628,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715903205\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-628-1\",\"message\":\"Task executed successfully taskBatchId:[628] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715903204,'','2026-03-17 10:51:48'),(625,'dev','ruoyi_group',1,629,625,'[{\"time_stamp\":\"1773715963377\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[629] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773715963378\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-629-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":629,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773715963379\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-629-1\",\"message\":\"Task executed successfully taskBatchId:[629] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773715963377,'','2026-03-17 10:52:48'),(626,'dev','ruoyi_group',1,630,626,'[{\"time_stamp\":\"1773716023196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[630] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716023197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-630-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":630,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716023197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-630-1\",\"message\":\"Task executed successfully taskBatchId:[630] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716023196,'','2026-03-17 10:53:48'),(627,'dev','ruoyi_group',1,631,627,'[{\"time_stamp\":\"1773716083225\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[631] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716083226\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-631-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":631,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716083226\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-631-1\",\"message\":\"Task executed successfully taskBatchId:[631] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716083225,'','2026-03-17 10:54:48'),(628,'dev','ruoyi_group',1,632,628,'[{\"time_stamp\":\"1773716143892\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[632] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716143893\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-632-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":632,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716143893\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-632-1\",\"message\":\"Task executed successfully taskBatchId:[632] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716143892,'','2026-03-17 10:55:49'),(629,'dev','ruoyi_group',1,633,629,'[{\"time_stamp\":\"1773716203408\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[633] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716203409\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-633-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":633,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716203409\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-633-1\",\"message\":\"Task executed successfully taskBatchId:[633] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716203408,'','2026-03-17 10:56:48'),(630,'dev','ruoyi_group',1,634,630,'[{\"time_stamp\":\"1773716263233\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[634] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716263234\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-634-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":634,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716263234\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-634-1\",\"message\":\"Task executed successfully taskBatchId:[634] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716263233,'','2026-03-17 10:57:48'),(631,'dev','ruoyi_group',1,635,631,'[{\"time_stamp\":\"1773716323283\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[635] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716323284\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-635-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":635,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716323284\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-635-1\",\"message\":\"Task executed successfully taskBatchId:[635] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716323283,'','2026-03-17 10:58:48'),(632,'dev','ruoyi_group',1,636,632,'[{\"time_stamp\":\"1773716383302\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[636] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716383303\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-636-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":636,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716383303\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-636-1\",\"message\":\"Task executed successfully taskBatchId:[636] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716383302,'','2026-03-17 10:59:48'),(633,'dev','ruoyi_group',1,637,633,'[{\"time_stamp\":\"1773716443805\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[637] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716443806\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-637-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":637,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716443806\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-637-1\",\"message\":\"Task executed successfully taskBatchId:[637] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716443805,'','2026-03-17 11:00:49'),(634,'dev','ruoyi_group',1,638,634,'[{\"time_stamp\":\"1773716503509\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[638] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716503509\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-638-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":638,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716503509\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-638-1\",\"message\":\"Task executed successfully taskBatchId:[638] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716503509,'','2026-03-17 11:01:49'),(635,'dev','ruoyi_group',1,639,635,'[{\"time_stamp\":\"1773716563431\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[639] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716563431\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-639-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":639,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716563432\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-639-1\",\"message\":\"Task executed successfully taskBatchId:[639] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716563431,'','2026-03-17 11:02:48'),(636,'dev','ruoyi_group',1,640,636,'[{\"time_stamp\":\"1773716623323\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[640] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716623324\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-640-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":640,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716623324\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-640-1\",\"message\":\"Task executed successfully taskBatchId:[640] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716623323,'','2026-03-17 11:03:48'),(637,'dev','ruoyi_group',1,641,637,'[{\"time_stamp\":\"1773716683519\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-13\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[641] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716683520\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-641-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":641,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716683520\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-641-1\",\"message\":\"Task executed successfully taskBatchId:[641] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716683519,'','2026-03-17 11:04:49'),(638,'dev','ruoyi_group',1,642,638,'[{\"time_stamp\":\"1773716744299\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-14\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[642] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716744299\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-642-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":642,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716744300\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-642-1\",\"message\":\"Task executed successfully taskBatchId:[642] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716744299,'','2026-03-17 11:05:49'),(639,'dev','ruoyi_group',1,643,639,'[{\"time_stamp\":\"1773716804444\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-15\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[643] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716804444\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-643-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":643,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716804444\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-643-1\",\"message\":\"Task executed successfully taskBatchId:[643] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716804444,'','2026-03-17 11:06:49'),(640,'dev','ruoyi_group',1,644,640,'[{\"time_stamp\":\"1773716864487\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-16\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[644] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716864489\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-644-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":644,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716864490\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-644-1\",\"message\":\"Task executed successfully taskBatchId:[644] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716864487,'','2026-03-17 11:07:50'),(641,'dev','ruoyi_group',1,645,641,'[{\"time_stamp\":\"1773716924285\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[645] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716924286\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-645-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":645,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716924286\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-645-1\",\"message\":\"Task executed successfully taskBatchId:[645] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716924285,'','2026-03-17 11:08:49'),(642,'dev','ruoyi_group',1,646,642,'[{\"time_stamp\":\"1773716984280\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[646] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773716984281\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-646-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":646,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773716984281\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-646-1\",\"message\":\"Task executed successfully taskBatchId:[646] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773716984280,'','2026-03-17 11:09:49'),(643,'dev','ruoyi_group',1,647,643,'[{\"time_stamp\":\"1773717043203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[647] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717043204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-647-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":647,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717043204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-647-1\",\"message\":\"Task executed successfully taskBatchId:[647] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717043203,'','2026-03-17 11:10:48'),(644,'dev','ruoyi_group',1,648,644,'[{\"time_stamp\":\"1773717103877\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[648] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717103877\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-648-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":648,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717103878\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-648-1\",\"message\":\"Task executed successfully taskBatchId:[648] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717103877,'','2026-03-17 11:11:49'),(645,'dev','ruoyi_group',1,649,645,'[{\"time_stamp\":\"1773717163192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[649] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717163193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-649-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":649,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717163193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-649-1\",\"message\":\"Task executed successfully taskBatchId:[649] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717163192,'','2026-03-17 11:12:48'),(646,'dev','ruoyi_group',1,650,646,'[{\"time_stamp\":\"1773717223192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[650] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717223192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-650-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":650,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717223193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-650-1\",\"message\":\"Task executed successfully taskBatchId:[650] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717223192,'','2026-03-17 11:13:48'),(647,'dev','ruoyi_group',1,651,647,'[{\"time_stamp\":\"1773717283228\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[651] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717283228\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-651-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":651,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717283229\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-651-1\",\"message\":\"Task executed successfully taskBatchId:[651] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717283228,'','2026-03-17 11:14:48'),(648,'dev','ruoyi_group',1,652,648,'[{\"time_stamp\":\"1773717343188\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[652] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717343189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-652-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":652,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717343189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-652-1\",\"message\":\"Task executed successfully taskBatchId:[652] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717343188,'','2026-03-17 11:15:48'),(649,'dev','ruoyi_group',1,653,649,'[{\"time_stamp\":\"1773717403186\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[653] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717403186\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-653-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":653,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717403187\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-653-1\",\"message\":\"Task executed successfully taskBatchId:[653] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717403186,'','2026-03-17 11:16:48'),(650,'dev','ruoyi_group',1,654,650,'[{\"time_stamp\":\"1773717463191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[654] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717463192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-654-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":654,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717463192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-654-1\",\"message\":\"Task executed successfully taskBatchId:[654] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717463191,'','2026-03-17 11:17:48'),(651,'dev','ruoyi_group',1,655,651,'[{\"time_stamp\":\"1773717523203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[655] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717523204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-655-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":655,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717523205\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-655-1\",\"message\":\"Task executed successfully taskBatchId:[655] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717523203,'','2026-03-17 11:18:48'),(652,'dev','ruoyi_group',1,656,652,'[{\"time_stamp\":\"1773717583190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[656] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717583191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-656-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":656,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717583191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-656-1\",\"message\":\"Task executed successfully taskBatchId:[656] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717583190,'','2026-03-17 11:19:48'),(653,'dev','ruoyi_group',1,657,653,'[{\"time_stamp\":\"1773717643192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-13\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[657] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717643193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-657-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":657,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717643194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-657-1\",\"message\":\"Task executed successfully taskBatchId:[657] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717643192,'','2026-03-17 11:20:48'),(654,'dev','ruoyi_group',1,658,654,'[{\"time_stamp\":\"1773717703189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-14\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[658] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717703190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-658-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":658,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717703191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-658-1\",\"message\":\"Task executed successfully taskBatchId:[658] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717703189,'','2026-03-17 11:21:48'),(655,'dev','ruoyi_group',1,659,655,'[{\"time_stamp\":\"1773717763191\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-15\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[659] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717763192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-659-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":659,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717763192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-659-1\",\"message\":\"Task executed successfully taskBatchId:[659] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717763191,'','2026-03-17 11:22:48'),(656,'dev','ruoyi_group',1,660,656,'[{\"time_stamp\":\"1773717823185\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-16\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[660] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717823186\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-660-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":660,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717823186\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-660-1\",\"message\":\"Task executed successfully taskBatchId:[660] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717823185,'','2026-03-17 11:23:48'),(657,'dev','ruoyi_group',1,661,657,'[{\"time_stamp\":\"1773717883192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[661] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717883193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-661-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":661,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717883194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-661-1\",\"message\":\"Task executed successfully taskBatchId:[661] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717883192,'','2026-03-17 11:24:48'),(658,'dev','ruoyi_group',1,662,658,'[{\"time_stamp\":\"1773717943192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[662] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773717943192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-662-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":662,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773717943192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-662-1\",\"message\":\"Task executed successfully taskBatchId:[662] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773717943192,'','2026-03-17 11:25:48'),(659,'dev','ruoyi_group',1,663,659,'[{\"time_stamp\":\"1773718003200\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[663] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718003201\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-663-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":663,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718003201\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-663-1\",\"message\":\"Task executed successfully taskBatchId:[663] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718003200,'','2026-03-17 11:26:48'),(660,'dev','ruoyi_group',1,664,660,'[{\"time_stamp\":\"1773718063203\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[664] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718063204\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-664-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":664,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718063205\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-664-1\",\"message\":\"Task executed successfully taskBatchId:[664] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718063203,'','2026-03-17 11:27:48'),(661,'dev','ruoyi_group',1,665,661,'[{\"time_stamp\":\"1773718123195\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[665] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718123196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-665-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":665,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718123196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-665-1\",\"message\":\"Task executed successfully taskBatchId:[665] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718123195,'','2026-03-17 11:28:48'),(662,'dev','ruoyi_group',1,666,662,'[{\"time_stamp\":\"1773718183198\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[666] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718183199\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-666-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":666,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718183199\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-666-1\",\"message\":\"Task executed successfully taskBatchId:[666] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718183198,'','2026-03-17 11:29:48'),(663,'dev','ruoyi_group',1,667,663,'[{\"time_stamp\":\"1773718243127\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[667] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718243129\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-667-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":667,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718243129\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-667-1\",\"message\":\"Task executed successfully taskBatchId:[667] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718243127,'','2026-03-17 11:30:48'),(664,'dev','ruoyi_group',1,668,664,'[{\"time_stamp\":\"1773718303313\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[668] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718303313\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-668-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":668,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718303315\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-668-1\",\"message\":\"Task executed successfully taskBatchId:[668] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718303313,'','2026-03-17 11:31:48'),(665,'dev','ruoyi_group',1,669,665,'[{\"time_stamp\":\"1773718363257\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[669] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718363266\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-669-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":669,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718363268\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-669-1\",\"message\":\"Task executed successfully taskBatchId:[669] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718363257,'','2026-03-17 11:32:48'),(666,'dev','ruoyi_group',1,670,666,'[{\"time_stamp\":\"1773718423193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[670] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718423194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-670-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":670,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718423194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-670-1\",\"message\":\"Task executed successfully taskBatchId:[670] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718423193,'','2026-03-17 11:33:48'),(667,'dev','ruoyi_group',1,671,667,'[{\"time_stamp\":\"1773718483201\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[671] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718483202\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-671-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":671,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718483202\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-671-1\",\"message\":\"Task executed successfully taskBatchId:[671] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718483201,'','2026-03-17 11:34:48'),(668,'dev','ruoyi_group',1,672,668,'[{\"time_stamp\":\"1773718543195\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[672] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718543196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-672-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":672,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718543196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-672-1\",\"message\":\"Task executed successfully taskBatchId:[672] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718543195,'','2026-03-17 11:35:48'),(669,'dev','ruoyi_group',1,673,669,'[{\"time_stamp\":\"1773718603210\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-13\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[673] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718603211\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-673-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":673,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718603211\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-673-1\",\"message\":\"Task executed successfully taskBatchId:[673] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718603210,'','2026-03-17 11:36:48'),(670,'dev','ruoyi_group',1,674,670,'[{\"time_stamp\":\"1773718663290\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-14\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[674] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718663291\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-674-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":674,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718663291\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-674-1\",\"message\":\"Task executed successfully taskBatchId:[674] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718663290,'','2026-03-17 11:37:48'),(671,'dev','ruoyi_group',1,675,671,'[{\"time_stamp\":\"1773718723193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-15\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[675] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718723194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-675-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":675,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718723194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-675-1\",\"message\":\"Task executed successfully taskBatchId:[675] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718723193,'','2026-03-17 11:38:48'),(672,'dev','ruoyi_group',1,676,672,'[{\"time_stamp\":\"1773718783210\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-16\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[676] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718783211\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-676-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":676,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718783211\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-676-1\",\"message\":\"Task executed successfully taskBatchId:[676] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718783210,'','2026-03-17 11:39:48'),(673,'dev','ruoyi_group',1,677,673,'[{\"time_stamp\":\"1773718843194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[677] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718843195\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-677-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":677,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718843196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-677-1\",\"message\":\"Task executed successfully taskBatchId:[677] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718843194,'','2026-03-17 11:40:48'),(674,'dev','ruoyi_group',1,678,674,'[{\"time_stamp\":\"1773718903226\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[678] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718903226\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-678-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":678,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718903227\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-678-1\",\"message\":\"Task executed successfully taskBatchId:[678] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718903226,'','2026-03-17 11:41:48'),(675,'dev','ruoyi_group',1,679,675,'[{\"time_stamp\":\"1773718963210\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[679] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773718963214\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-679-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":679,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773718963214\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-679-1\",\"message\":\"Task executed successfully taskBatchId:[679] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773718963210,'','2026-03-17 11:42:48'),(676,'dev','ruoyi_group',1,680,676,'[{\"time_stamp\":\"1773719023634\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[680] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719023635\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-680-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":680,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719023636\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-680-1\",\"message\":\"Task executed successfully taskBatchId:[680] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719023634,'','2026-03-17 11:43:49'),(677,'dev','ruoyi_group',1,681,677,'[{\"time_stamp\":\"1773719083193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[681] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719083194\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-681-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":681,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719083195\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-681-1\",\"message\":\"Task executed successfully taskBatchId:[681] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719083193,'','2026-03-17 11:44:48'),(678,'dev','ruoyi_group',1,682,678,'[{\"time_stamp\":\"1773719143205\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[682] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719143206\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-682-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":682,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719143206\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-682-1\",\"message\":\"Task executed successfully taskBatchId:[682] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719143205,'','2026-03-17 11:45:48'),(679,'dev','ruoyi_group',1,683,679,'[{\"time_stamp\":\"1773719203088\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[683] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719203088\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-683-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":683,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719203089\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-683-1\",\"message\":\"Task executed successfully taskBatchId:[683] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719203088,'','2026-03-17 11:46:48'),(680,'dev','ruoyi_group',1,684,680,'[{\"time_stamp\":\"1773719263198\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[684] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719263198\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-684-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":684,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719263199\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-684-1\",\"message\":\"Task executed successfully taskBatchId:[684] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719263198,'','2026-03-17 11:47:48'),(681,'dev','ruoyi_group',1,685,681,'[{\"time_stamp\":\"1773719323192\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[685] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719323193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-685-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":685,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719323193\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-685-1\",\"message\":\"Task executed successfully taskBatchId:[685] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719323192,'','2026-03-17 11:48:48'),(682,'dev','ruoyi_group',1,686,682,'[{\"time_stamp\":\"1773719383186\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[686] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719383187\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-686-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":686,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719383187\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-686-1\",\"message\":\"Task executed successfully taskBatchId:[686] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719383186,'','2026-03-17 11:49:48'),(683,'dev','ruoyi_group',1,687,683,'[{\"time_stamp\":\"1773719443195\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[687] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719443196\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-687-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":687,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719443197\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-687-1\",\"message\":\"Task executed successfully taskBatchId:[687] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719443195,'','2026-03-17 11:50:48'),(684,'dev','ruoyi_group',1,688,684,'[{\"time_stamp\":\"1773719503188\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[688] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773719503189\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-688-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":688,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773719503190\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-688-1\",\"message\":\"Task executed successfully taskBatchId:[688] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773719503188,'','2026-03-17 11:51:48'),(685,'dev','ruoyi_group',1,689,685,'[{\"time_stamp\":\"1773735239527\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[689] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735239540\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-689-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":689,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735239542\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-689-1\",\"message\":\"Task executed successfully taskBatchId:[689] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735239527,'','2026-03-17 16:14:05'),(686,'dev','ruoyi_group',1,691,686,'[{\"time_stamp\":\"1773735416041\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[691] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735416055\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-691-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":691,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735416057\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-691-1\",\"message\":\"Task executed successfully taskBatchId:[691] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735416041,'','2026-03-17 16:17:01'),(687,'dev','ruoyi_group',1,692,687,'[{\"time_stamp\":\"1773735475723\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[692] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735475725\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-692-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":692,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735475725\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-692-1\",\"message\":\"Task executed successfully taskBatchId:[692] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735475723,'','2026-03-17 16:18:01'),(688,'dev','ruoyi_group',1,693,688,'[{\"time_stamp\":\"1773735543019\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[693] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735543021\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-693-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":693,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735543022\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-693-1\",\"message\":\"Task executed successfully taskBatchId:[693] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735543019,'','2026-03-17 16:19:08'),(689,'dev','ruoyi_group',1,694,689,'[{\"time_stamp\":\"1773735595792\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[694] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735595793\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-694-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":694,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735595793\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-694-1\",\"message\":\"Task executed successfully taskBatchId:[694] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735595792,'','2026-03-17 16:20:01'),(690,'dev','ruoyi_group',1,695,690,'[{\"time_stamp\":\"1773735655696\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[695] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735655697\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-695-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":695,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735655697\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-695-1\",\"message\":\"Task executed successfully taskBatchId:[695] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735655696,'','2026-03-17 16:21:01'),(691,'dev','ruoyi_group',1,696,691,'[{\"time_stamp\":\"1773735715703\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[696] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735715703\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-696-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":696,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735715704\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-696-1\",\"message\":\"Task executed successfully taskBatchId:[696] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735715703,'','2026-03-17 16:22:01'),(692,'dev','ruoyi_group',1,697,692,'[{\"time_stamp\":\"1773735775690\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[697] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735775692\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-697-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":697,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735775692\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-697-1\",\"message\":\"Task executed successfully taskBatchId:[697] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735775690,'','2026-03-17 16:23:01'),(693,'dev','ruoyi_group',1,698,693,'[{\"time_stamp\":\"1773735835693\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[698] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735835694\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-698-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":698,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735835695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-698-1\",\"message\":\"Task executed successfully taskBatchId:[698] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735835693,'','2026-03-17 16:24:01'),(694,'dev','ruoyi_group',1,699,694,'[{\"time_stamp\":\"1773735895694\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[699] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735895695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-699-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":699,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735895695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-699-1\",\"message\":\"Task executed successfully taskBatchId:[699] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735895694,'','2026-03-17 16:25:01'),(695,'dev','ruoyi_group',1,700,695,'[{\"time_stamp\":\"1773735955695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-10\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[700] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773735955696\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-700-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":700,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773735955697\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-700-1\",\"message\":\"Task executed successfully taskBatchId:[700] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773735955695,'','2026-03-17 16:26:01'),(696,'dev','ruoyi_group',1,701,696,'[{\"time_stamp\":\"1773736015692\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-11\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[701] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736015693\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-701-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":701,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736015694\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-701-1\",\"message\":\"Task executed successfully taskBatchId:[701] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736015692,'','2026-03-17 16:27:01'),(697,'dev','ruoyi_group',1,702,697,'[{\"time_stamp\":\"1773736075691\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-12\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[702] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736075692\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-702-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":702,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736075693\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-702-1\",\"message\":\"Task executed successfully taskBatchId:[702] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736075691,'','2026-03-17 16:28:01'),(698,'dev','ruoyi_group',1,703,698,'[{\"time_stamp\":\"1773736135693\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-13\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[703] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736135694\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-703-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":703,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736135694\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-703-1\",\"message\":\"Task executed successfully taskBatchId:[703] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736135693,'','2026-03-17 16:29:01'),(699,'dev','ruoyi_group',1,704,699,'[{\"time_stamp\":\"1773736195699\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-14\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[704] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736195700\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-704-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":704,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736195701\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-704-1\",\"message\":\"Task executed successfully taskBatchId:[704] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736195699,'','2026-03-17 16:30:01'),(700,'dev','ruoyi_group',1,705,700,'[{\"time_stamp\":\"1773736255715\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-15\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[705] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736255716\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-705-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":705,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736255716\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-705-1\",\"message\":\"Task executed successfully taskBatchId:[705] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736255715,'','2026-03-17 16:31:01'),(701,'dev','ruoyi_group',1,706,701,'[{\"time_stamp\":\"1773736315695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-16\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[706] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736315695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-706-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":706,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736315696\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-706-1\",\"message\":\"Task executed successfully taskBatchId:[706] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736315695,'','2026-03-17 16:32:01'),(702,'dev','ruoyi_group',1,707,702,'[{\"time_stamp\":\"1773736375695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-1\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[707] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736375696\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-707-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":707,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736375696\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-707-1\",\"message\":\"Task executed successfully taskBatchId:[707] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736375695,'','2026-03-17 16:33:01'),(703,'dev','ruoyi_group',1,708,703,'[{\"time_stamp\":\"1773736435698\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-2\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[708] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736435699\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-708-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":708,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736435699\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-708-1\",\"message\":\"Task executed successfully taskBatchId:[708] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736435698,'','2026-03-17 16:34:01'),(704,'dev','ruoyi_group',1,709,704,'[{\"time_stamp\":\"1773736495701\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-3\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[709] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736495701\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-709-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":709,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736495702\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-709-1\",\"message\":\"Task executed successfully taskBatchId:[709] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736495701,'','2026-03-17 16:35:01'),(705,'dev','ruoyi_group',1,710,705,'[{\"time_stamp\":\"1773736555706\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-4\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[710] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736555707\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-710-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":710,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736555707\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-710-1\",\"message\":\"Task executed successfully taskBatchId:[710] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736555706,'','2026-03-17 16:36:01'),(706,'dev','ruoyi_group',1,711,706,'[{\"time_stamp\":\"1773736615687\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-5\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[711] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736615687\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-711-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":711,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736615688\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-711-1\",\"message\":\"Task executed successfully taskBatchId:[711] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736615687,'','2026-03-17 16:37:01'),(707,'dev','ruoyi_group',1,712,707,'[{\"time_stamp\":\"1773736675713\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-6\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[712] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736675713\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-712-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":712,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736675714\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-712-1\",\"message\":\"Task executed successfully taskBatchId:[712] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736675713,'','2026-03-17 16:38:01'),(708,'dev','ruoyi_group',1,713,708,'[{\"time_stamp\":\"1773736735694\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-7\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[713] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736735695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-713-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":713,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736735695\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-713-1\",\"message\":\"Task executed successfully taskBatchId:[713] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736735694,'','2026-03-17 16:39:01'),(709,'dev','ruoyi_group',1,714,709,'[{\"time_stamp\":\"1773736795706\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-8\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[714] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736795707\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-714-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":714,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736795707\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-714-1\",\"message\":\"Task executed successfully taskBatchId:[714] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736795706,'','2026-03-17 16:40:01'),(710,'dev','ruoyi_group',1,715,710,'[{\"time_stamp\":\"1773736855699\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.client.JobEndPoint.dispatchJob(JobEndPoint.java:89)\",\"thread\":\"snail-grpc-server-9\",\"message\":\" Task scheduler:[job] Task ID:[1] Task batch:[715] Workflow batch:[null] Task scheduled successfully.\"},{\"time_stamp\":\"1773736855700\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"org.dromara.job.snailjob.TestAnnoJobExecutor.jobExecute(TestAnnoJobExecutor.java:22)\",\"thread\":\"snail-job-job-715-1\",\"message\":\"testJobExecutor. jobArgs:{\\\"executorInfo\\\":\\\"testJobExecutor\\\",\\\"taskBatchId\\\":715,\\\"jobId\\\":1,\\\"wfContext\\\":{},\\\"changeWfContext\\\":{}}\"},{\"time_stamp\":\"1773736855700\",\"level\":\"INFO\",\"port\":\"28080\",\"host\":\"192.168.31.87\",\"location\":\"com.aizuda.snailjob.client.job.core.executor.JobExecutorFutureCallback.onSuccess(JobExecutorFutureCallback.java:81)\",\"thread\":\"snail-job-job-715-1\",\"message\":\"Task executed successfully taskBatchId:[715] [{\\\"status\\\":1,\\\"result\\\":\\\"测试成功\\\",\\\"message\\\":\\\"Task executed successfully\\\"}]\"}]',3,1773736855699,'','2026-03-17 16:41:01');
/*!40000 ALTER TABLE `sj_job_log_message` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_job_summary`
--

DROP TABLE IF EXISTS `sj_job_summary`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_job_summary` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL DEFAULT '' COMMENT '组名称',
  `business_id` bigint(20) NOT NULL COMMENT '业务id (job_id或workflow_id)',
  `system_task_type` tinyint(4) NOT NULL DEFAULT '3' COMMENT '任务类型 3、JOB任务 4、WORKFLOW任务',
  `trigger_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '统计时间',
  `success_num` int(11) NOT NULL DEFAULT '0' COMMENT '执行成功-日志数量',
  `fail_num` int(11) NOT NULL DEFAULT '0' COMMENT '执行失败-日志数量',
  `fail_reason` varchar(512) NOT NULL DEFAULT '' COMMENT '失败原因',
  `stop_num` int(11) NOT NULL DEFAULT '0' COMMENT '执行失败-日志数量',
  `stop_reason` varchar(512) NOT NULL DEFAULT '' COMMENT '失败原因',
  `cancel_num` int(11) NOT NULL DEFAULT '0' COMMENT '执行失败-日志数量',
  `cancel_reason` varchar(512) NOT NULL DEFAULT '' COMMENT '失败原因',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trigger_at_system_task_type_business_id` (`trigger_at`,`system_task_type`,`business_id`) USING BTREE,
  KEY `idx_namespace_id_group_name_business_id` (`namespace_id`,`group_name`,`business_id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COMMENT='DashBoard_Job';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_job_summary`
--

LOCK TABLES `sj_job_summary` WRITE;
/*!40000 ALTER TABLE `sj_job_summary` DISABLE KEYS */;
INSERT INTO `sj_job_summary` VALUES (1,'dev','ruoyi_group',1,3,'2026-01-23 00:00:00',66,0,'[]',0,'[]',1,'[{\"reason\":2,\"total\":1}]','2026-01-23 16:22:58','2026-01-26 15:59:33'),(2,'dev','ruoyi_group',1,3,'2026-01-26 00:00:00',87,0,'[]',0,'[]',0,'[]','2026-01-26 16:00:36','2026-01-26 17:26:36'),(3,'dev','ruoyi_group',1,3,'2026-02-02 00:00:00',26,0,'[]',0,'[]',1,'[{\"reason\":2,\"total\":1}]','2026-02-02 16:51:58','2026-02-05 08:41:16'),(4,'dev','ruoyi_group',1,3,'2026-02-05 00:00:00',192,0,'[]',0,'[]',0,'[]','2026-02-05 08:42:15','2026-02-05 11:53:15'),(5,'dev','ruoyi_group',1,3,'2026-03-16 00:00:00',140,0,'[]',0,'[]',1,'[{\"reason\":2,\"total\":1}]','2026-03-16 15:06:26','2026-03-17 08:59:13'),(6,'dev','ruoyi_group',1,3,'2026-03-17 00:00:00',197,0,'[]',0,'[]',2,'[{\"reason\":2,\"total\":2}]','2026-03-17 09:00:12','2026-03-17 16:40:24'),(7,'dev','ruoyi_group',1,3,'2026-03-24 00:00:00',0,0,'[]',0,'[]',7,'[{\"reason\":2,\"total\":7}]','2026-03-24 10:28:34','2026-03-24 10:34:34');
/*!40000 ALTER TABLE `sj_job_summary` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_job_task`
--

DROP TABLE IF EXISTS `sj_job_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_job_task` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `job_id` bigint(20) NOT NULL COMMENT '任务信息id',
  `task_batch_id` bigint(20) NOT NULL COMMENT '调度任务id',
  `parent_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '父执行器id',
  `task_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '执行的状态 0、失败 1、成功',
  `retry_count` int(11) NOT NULL DEFAULT '0' COMMENT '重试次数',
  `mr_stage` tinyint(4) DEFAULT NULL COMMENT '动态分片所处阶段 1:map 2:reduce 3:mergeReduce',
  `leaf` tinyint(4) NOT NULL DEFAULT '1' COMMENT '叶子节点',
  `task_name` varchar(255) NOT NULL DEFAULT '' COMMENT '任务名称',
  `client_info` varchar(128) DEFAULT NULL COMMENT '客户端地址 clientId#ip:port',
  `wf_context` text COMMENT '工作流全局上下文',
  `result_message` text NOT NULL COMMENT '执行结果',
  `args_str` text COMMENT '执行方法参数',
  `args_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '参数类型 ',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_task_batch_id_task_status` (`task_batch_id`,`task_status`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB AUTO_INCREMENT=711 DEFAULT CHARSET=utf8mb4 COMMENT='任务实例';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_job_task`
--

LOCK TABLES `sj_job_task` WRITE;
/*!40000 ALTER TABLE `sj_job_task` DISABLE KEYS */;
INSERT INTO `sj_job_task` VALUES (600,'dev','ruoyi_group',1,604,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:27:43','2026-03-17 10:27:43'),(601,'dev','ruoyi_group',1,605,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:28:43','2026-03-17 10:28:43'),(602,'dev','ruoyi_group',1,606,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:29:43','2026-03-17 10:29:43'),(603,'dev','ruoyi_group',1,607,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:30:43','2026-03-17 10:30:43'),(604,'dev','ruoyi_group',1,608,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:31:43','2026-03-17 10:31:43'),(605,'dev','ruoyi_group',1,609,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:32:43','2026-03-17 10:32:43'),(606,'dev','ruoyi_group',1,610,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:33:43','2026-03-17 10:33:43'),(607,'dev','ruoyi_group',1,611,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:34:43','2026-03-17 10:34:43'),(608,'dev','ruoyi_group',1,612,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:35:43','2026-03-17 10:35:43'),(609,'dev','ruoyi_group',1,613,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:36:43','2026-03-17 10:36:43'),(610,'dev','ruoyi_group',1,614,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:37:43','2026-03-17 10:37:43'),(611,'dev','ruoyi_group',1,615,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:38:43','2026-03-17 10:38:43'),(612,'dev','ruoyi_group',1,616,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:39:43','2026-03-17 10:39:43'),(613,'dev','ruoyi_group',1,617,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:40:43','2026-03-17 10:40:43'),(614,'dev','ruoyi_group',1,618,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:41:43','2026-03-17 10:41:43'),(615,'dev','ruoyi_group',1,619,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:42:43','2026-03-17 10:42:43'),(616,'dev','ruoyi_group',1,620,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:43:43','2026-03-17 10:43:43'),(617,'dev','ruoyi_group',1,621,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:44:43','2026-03-17 10:44:43'),(618,'dev','ruoyi_group',1,622,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:45:43','2026-03-17 10:45:43'),(619,'dev','ruoyi_group',1,623,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:46:43','2026-03-17 10:46:43'),(620,'dev','ruoyi_group',1,624,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:47:43','2026-03-17 10:47:43'),(621,'dev','ruoyi_group',1,625,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:48:43','2026-03-17 10:48:43'),(622,'dev','ruoyi_group',1,626,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:49:43','2026-03-17 10:49:43'),(623,'dev','ruoyi_group',1,627,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:50:43','2026-03-17 10:50:43'),(624,'dev','ruoyi_group',1,628,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:51:43','2026-03-17 10:51:43'),(625,'dev','ruoyi_group',1,629,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:52:43','2026-03-17 10:52:43'),(626,'dev','ruoyi_group',1,630,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:53:43','2026-03-17 10:53:43'),(627,'dev','ruoyi_group',1,631,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:54:43','2026-03-17 10:54:43'),(628,'dev','ruoyi_group',1,632,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:55:44','2026-03-17 10:55:44'),(629,'dev','ruoyi_group',1,633,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:56:43','2026-03-17 10:56:43'),(630,'dev','ruoyi_group',1,634,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:57:43','2026-03-17 10:57:43'),(631,'dev','ruoyi_group',1,635,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:58:43','2026-03-17 10:58:43'),(632,'dev','ruoyi_group',1,636,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 10:59:43','2026-03-17 10:59:43'),(633,'dev','ruoyi_group',1,637,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:00:44','2026-03-17 11:00:44'),(634,'dev','ruoyi_group',1,638,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:01:43','2026-03-17 11:01:44'),(635,'dev','ruoyi_group',1,639,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:02:43','2026-03-17 11:02:43'),(636,'dev','ruoyi_group',1,640,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:03:43','2026-03-17 11:03:43'),(637,'dev','ruoyi_group',1,641,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:04:43','2026-03-17 11:04:44'),(638,'dev','ruoyi_group',1,642,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:05:44','2026-03-17 11:05:44'),(639,'dev','ruoyi_group',1,643,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:06:44','2026-03-17 11:06:45'),(640,'dev','ruoyi_group',1,644,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:07:44','2026-03-17 11:07:45'),(641,'dev','ruoyi_group',1,645,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:08:44','2026-03-17 11:08:44'),(642,'dev','ruoyi_group',1,646,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:09:44','2026-03-17 11:09:44'),(643,'dev','ruoyi_group',1,647,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:10:43','2026-03-17 11:10:43'),(644,'dev','ruoyi_group',1,648,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:11:44','2026-03-17 11:11:44'),(645,'dev','ruoyi_group',1,649,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:12:43','2026-03-17 11:12:43'),(646,'dev','ruoyi_group',1,650,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:13:43','2026-03-17 11:13:43'),(647,'dev','ruoyi_group',1,651,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:14:43','2026-03-17 11:14:43'),(648,'dev','ruoyi_group',1,652,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:15:43','2026-03-17 11:15:43'),(649,'dev','ruoyi_group',1,653,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:16:43','2026-03-17 11:16:43'),(650,'dev','ruoyi_group',1,654,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:17:43','2026-03-17 11:17:43'),(651,'dev','ruoyi_group',1,655,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:18:43','2026-03-17 11:18:43'),(652,'dev','ruoyi_group',1,656,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:19:43','2026-03-17 11:19:43'),(653,'dev','ruoyi_group',1,657,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:20:43','2026-03-17 11:20:43'),(654,'dev','ruoyi_group',1,658,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:21:43','2026-03-17 11:21:43'),(655,'dev','ruoyi_group',1,659,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:22:43','2026-03-17 11:22:43'),(656,'dev','ruoyi_group',1,660,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:23:43','2026-03-17 11:23:43'),(657,'dev','ruoyi_group',1,661,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:24:43','2026-03-17 11:24:43'),(658,'dev','ruoyi_group',1,662,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:25:43','2026-03-17 11:25:43'),(659,'dev','ruoyi_group',1,663,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:26:43','2026-03-17 11:26:43'),(660,'dev','ruoyi_group',1,664,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:27:43','2026-03-17 11:27:43'),(661,'dev','ruoyi_group',1,665,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:28:43','2026-03-17 11:28:43'),(662,'dev','ruoyi_group',1,666,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:29:43','2026-03-17 11:29:43'),(663,'dev','ruoyi_group',1,667,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:30:43','2026-03-17 11:30:43'),(664,'dev','ruoyi_group',1,668,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:31:43','2026-03-17 11:31:43'),(665,'dev','ruoyi_group',1,669,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:32:43','2026-03-17 11:32:43'),(666,'dev','ruoyi_group',1,670,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:33:43','2026-03-17 11:33:43'),(667,'dev','ruoyi_group',1,671,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:34:43','2026-03-17 11:34:43'),(668,'dev','ruoyi_group',1,672,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:35:43','2026-03-17 11:35:43'),(669,'dev','ruoyi_group',1,673,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:36:43','2026-03-17 11:36:43'),(670,'dev','ruoyi_group',1,674,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:37:43','2026-03-17 11:37:43'),(671,'dev','ruoyi_group',1,675,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:38:43','2026-03-17 11:38:43'),(672,'dev','ruoyi_group',1,676,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:39:43','2026-03-17 11:39:43'),(673,'dev','ruoyi_group',1,677,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:40:43','2026-03-17 11:40:43'),(674,'dev','ruoyi_group',1,678,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:41:43','2026-03-17 11:41:43'),(675,'dev','ruoyi_group',1,679,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:42:43','2026-03-17 11:42:43'),(676,'dev','ruoyi_group',1,680,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:43:44','2026-03-17 11:43:44'),(677,'dev','ruoyi_group',1,681,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:44:43','2026-03-17 11:44:43'),(678,'dev','ruoyi_group',1,682,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:45:43','2026-03-17 11:45:43'),(679,'dev','ruoyi_group',1,683,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:46:43','2026-03-17 11:46:43'),(680,'dev','ruoyi_group',1,684,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:47:43','2026-03-17 11:47:43'),(681,'dev','ruoyi_group',1,685,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:48:43','2026-03-17 11:48:43'),(682,'dev','ruoyi_group',1,686,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:49:43','2026-03-17 11:49:43'),(683,'dev','ruoyi_group',1,687,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:50:43','2026-03-17 11:50:43'),(684,'dev','ruoyi_group',1,688,0,3,0,NULL,1,'CLUSTER_TASK','2033709821893476352@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 11:51:43','2026-03-17 11:51:43'),(685,'dev','ruoyi_group',1,689,0,3,0,NULL,1,'CLUSTER_TASK','2033819046284087296@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:13:59','2026-03-17 16:14:00'),(686,'dev','ruoyi_group',1,691,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:16:56','2026-03-17 16:16:56'),(687,'dev','ruoyi_group',1,692,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:17:56','2026-03-17 16:17:56'),(688,'dev','ruoyi_group',1,693,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:19:03','2026-03-17 16:19:03'),(689,'dev','ruoyi_group',1,694,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:19:56','2026-03-17 16:19:56'),(690,'dev','ruoyi_group',1,695,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:20:56','2026-03-17 16:20:56'),(691,'dev','ruoyi_group',1,696,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:21:56','2026-03-17 16:21:56'),(692,'dev','ruoyi_group',1,697,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:22:56','2026-03-17 16:22:56'),(693,'dev','ruoyi_group',1,698,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:23:56','2026-03-17 16:23:56'),(694,'dev','ruoyi_group',1,699,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:24:56','2026-03-17 16:24:56'),(695,'dev','ruoyi_group',1,700,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:25:56','2026-03-17 16:25:56'),(696,'dev','ruoyi_group',1,701,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:26:56','2026-03-17 16:26:56'),(697,'dev','ruoyi_group',1,702,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:27:56','2026-03-17 16:27:56'),(698,'dev','ruoyi_group',1,703,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:28:56','2026-03-17 16:28:56'),(699,'dev','ruoyi_group',1,704,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:29:56','2026-03-17 16:29:56'),(700,'dev','ruoyi_group',1,705,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:30:56','2026-03-17 16:30:56'),(701,'dev','ruoyi_group',1,706,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:31:56','2026-03-17 16:31:56'),(702,'dev','ruoyi_group',1,707,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:32:56','2026-03-17 16:32:56'),(703,'dev','ruoyi_group',1,708,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:33:56','2026-03-17 16:33:56'),(704,'dev','ruoyi_group',1,709,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:34:56','2026-03-17 16:34:56'),(705,'dev','ruoyi_group',1,710,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:35:56','2026-03-17 16:35:56'),(706,'dev','ruoyi_group',1,711,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:36:56','2026-03-17 16:36:56'),(707,'dev','ruoyi_group',1,712,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:37:56','2026-03-17 16:37:56'),(708,'dev','ruoyi_group',1,713,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:38:56','2026-03-17 16:38:56'),(709,'dev','ruoyi_group',1,714,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:39:56','2026-03-17 16:39:56'),(710,'dev','ruoyi_group',1,715,0,3,0,NULL,1,'CLUSTER_TASK','2033819587496050688@192.168.31.87:28080',NULL,'测试成功','{}',2,'','2026-03-17 16:40:56','2026-03-17 16:40:56');
/*!40000 ALTER TABLE `sj_job_task` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_job_task_batch`
--

DROP TABLE IF EXISTS `sj_job_task_batch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_job_task_batch` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `job_id` bigint(20) NOT NULL COMMENT '任务id',
  `workflow_node_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '工作流节点id',
  `parent_workflow_node_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '工作流任务父批次id',
  `workflow_task_batch_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '工作流任务批次id',
  `task_batch_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '任务批次状态 0、失败 1、成功',
  `operation_reason` tinyint(4) NOT NULL DEFAULT '0' COMMENT '操作原因',
  `execution_at` bigint(13) NOT NULL DEFAULT '0' COMMENT '任务执行时间',
  `system_task_type` tinyint(4) NOT NULL DEFAULT '3' COMMENT '任务类型 3、JOB任务 4、WORKFLOW任务',
  `parent_id` varchar(64) NOT NULL DEFAULT '' COMMENT '父节点',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 1、删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_job_id_task_batch_status` (`job_id`,`task_batch_status`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`),
  KEY `idx_workflow_task_batch_id_workflow_node_id` (`workflow_task_batch_id`,`workflow_node_id`)
) ENGINE=InnoDB AUTO_INCREMENT=723 DEFAULT CHARSET=utf8mb4 COMMENT='任务批次';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_job_task_batch`
--

LOCK TABLES `sj_job_task_batch` WRITE;
/*!40000 ALTER TABLE `sj_job_task_batch` DISABLE KEYS */;
INSERT INTO `sj_job_task_batch` VALUES (604,'dev','ruoyi_group',1,0,0,0,3,0,1773714463162,3,'','',0,'2026-03-17 10:27:43','2026-03-17 10:27:43'),(605,'dev','ruoyi_group',1,0,0,0,3,0,1773714523159,3,'','',0,'2026-03-17 10:28:43','2026-03-17 10:28:43'),(606,'dev','ruoyi_group',1,0,0,0,3,0,1773714583167,3,'','',0,'2026-03-17 10:29:43','2026-03-17 10:29:43'),(607,'dev','ruoyi_group',1,0,0,0,3,0,1773714643161,3,'','',0,'2026-03-17 10:30:43','2026-03-17 10:30:43'),(608,'dev','ruoyi_group',1,0,0,0,3,0,1773714703370,3,'','',0,'2026-03-17 10:31:43','2026-03-17 10:31:43'),(609,'dev','ruoyi_group',1,0,0,0,3,0,1773714763167,3,'','',0,'2026-03-17 10:32:43','2026-03-17 10:32:43'),(610,'dev','ruoyi_group',1,0,0,0,3,0,1773714823168,3,'','',0,'2026-03-17 10:33:43','2026-03-17 10:33:43'),(611,'dev','ruoyi_group',1,0,0,0,3,0,1773714883167,3,'','',0,'2026-03-17 10:34:43','2026-03-17 10:34:43'),(612,'dev','ruoyi_group',1,0,0,0,3,0,1773714943165,3,'','',0,'2026-03-17 10:35:43','2026-03-17 10:35:43'),(613,'dev','ruoyi_group',1,0,0,0,3,0,1773715003160,3,'','',0,'2026-03-17 10:36:43','2026-03-17 10:36:43'),(614,'dev','ruoyi_group',1,0,0,0,3,0,1773715063160,3,'','',0,'2026-03-17 10:37:43','2026-03-17 10:37:43'),(615,'dev','ruoyi_group',1,0,0,0,3,0,1773715123163,3,'','',0,'2026-03-17 10:38:43','2026-03-17 10:38:43'),(616,'dev','ruoyi_group',1,0,0,0,3,0,1773715183166,3,'','',0,'2026-03-17 10:39:43','2026-03-17 10:39:43'),(617,'dev','ruoyi_group',1,0,0,0,3,0,1773715243160,3,'','',0,'2026-03-17 10:40:43','2026-03-17 10:40:43'),(618,'dev','ruoyi_group',1,0,0,0,3,0,1773715303161,3,'','',0,'2026-03-17 10:41:43','2026-03-17 10:41:43'),(619,'dev','ruoyi_group',1,0,0,0,3,0,1773715363059,3,'','',0,'2026-03-17 10:42:43','2026-03-17 10:42:43'),(620,'dev','ruoyi_group',1,0,0,0,3,0,1773715423162,3,'','',0,'2026-03-17 10:43:43','2026-03-17 10:43:43'),(621,'dev','ruoyi_group',1,0,0,0,3,0,1773715483060,3,'','',0,'2026-03-17 10:44:43','2026-03-17 10:44:43'),(622,'dev','ruoyi_group',1,0,0,0,3,0,1773715543167,3,'','',0,'2026-03-17 10:45:43','2026-03-17 10:45:43'),(623,'dev','ruoyi_group',1,0,0,0,3,0,1773715603161,3,'','',0,'2026-03-17 10:46:43','2026-03-17 10:46:43'),(624,'dev','ruoyi_group',1,0,0,0,3,0,1773715663160,3,'','',0,'2026-03-17 10:47:43','2026-03-17 10:47:43'),(625,'dev','ruoyi_group',1,0,0,0,3,0,1773715723161,3,'','',0,'2026-03-17 10:48:43','2026-03-17 10:48:43'),(626,'dev','ruoyi_group',1,0,0,0,3,0,1773715783164,3,'','',0,'2026-03-17 10:49:43','2026-03-17 10:49:43'),(627,'dev','ruoyi_group',1,0,0,0,3,0,1773715843161,3,'','',0,'2026-03-17 10:50:43','2026-03-17 10:50:43'),(628,'dev','ruoyi_group',1,0,0,0,3,0,1773715903163,3,'','',0,'2026-03-17 10:51:43','2026-03-17 10:51:43'),(629,'dev','ruoyi_group',1,0,0,0,3,0,1773715963278,3,'','',0,'2026-03-17 10:52:43','2026-03-17 10:52:44'),(630,'dev','ruoyi_group',1,0,0,0,3,0,1773716023163,3,'','',0,'2026-03-17 10:53:43','2026-03-17 10:53:43'),(631,'dev','ruoyi_group',1,0,0,0,3,0,1773716083169,3,'','',0,'2026-03-17 10:54:43','2026-03-17 10:54:43'),(632,'dev','ruoyi_group',1,0,0,0,3,0,1773716143727,3,'','',0,'2026-03-17 10:55:43','2026-03-17 10:55:44'),(633,'dev','ruoyi_group',1,0,0,0,3,0,1773716203294,3,'','',0,'2026-03-17 10:56:43','2026-03-17 10:56:44'),(634,'dev','ruoyi_group',1,0,0,0,3,0,1773716263170,3,'','',0,'2026-03-17 10:57:43','2026-03-17 10:57:43'),(635,'dev','ruoyi_group',1,0,0,0,3,0,1773716323176,3,'','',0,'2026-03-17 10:58:43','2026-03-17 10:58:43'),(636,'dev','ruoyi_group',1,0,0,0,3,0,1773716383262,3,'','',0,'2026-03-17 10:59:43','2026-03-17 10:59:43'),(637,'dev','ruoyi_group',1,0,0,0,3,0,1773716443557,3,'','',0,'2026-03-17 11:00:43','2026-03-17 11:00:44'),(638,'dev','ruoyi_group',1,0,0,0,3,0,1773716503386,3,'','',0,'2026-03-17 11:01:43','2026-03-17 11:01:44'),(639,'dev','ruoyi_group',1,0,0,0,3,0,1773716563223,3,'','',0,'2026-03-17 11:02:43','2026-03-17 11:02:44'),(640,'dev','ruoyi_group',1,0,0,0,3,0,1773716623266,3,'','',0,'2026-03-17 11:03:43','2026-03-17 11:03:43'),(641,'dev','ruoyi_group',1,0,0,0,3,0,1773716683460,3,'','',0,'2026-03-17 11:04:43','2026-03-17 11:04:44'),(642,'dev','ruoyi_group',1,0,0,0,3,0,1773716743904,3,'','',0,'2026-03-17 11:05:44','2026-03-17 11:05:45'),(643,'dev','ruoyi_group',1,0,0,0,3,0,1773716804052,3,'','',0,'2026-03-17 11:06:44','2026-03-17 11:06:45'),(644,'dev','ruoyi_group',1,0,0,0,3,0,1773716864050,3,'','',0,'2026-03-17 11:07:44','2026-03-17 11:07:45'),(645,'dev','ruoyi_group',1,0,0,0,3,0,1773716923984,3,'','',0,'2026-03-17 11:08:44','2026-03-17 11:08:45'),(646,'dev','ruoyi_group',1,0,0,0,3,0,1773716983790,3,'','',0,'2026-03-17 11:09:43','2026-03-17 11:09:45'),(647,'dev','ruoyi_group',1,0,0,0,3,0,1773717043174,3,'','',0,'2026-03-17 11:10:43','2026-03-17 11:10:43'),(648,'dev','ruoyi_group',1,0,0,0,3,0,1773717103544,3,'','',0,'2026-03-17 11:11:43','2026-03-17 11:11:44'),(649,'dev','ruoyi_group',1,0,0,0,3,0,1773717163163,3,'','',0,'2026-03-17 11:12:43','2026-03-17 11:12:43'),(650,'dev','ruoyi_group',1,0,0,0,3,0,1773717223159,3,'','',0,'2026-03-17 11:13:43','2026-03-17 11:13:43'),(651,'dev','ruoyi_group',1,0,0,0,3,0,1773717283163,3,'','',0,'2026-03-17 11:14:43','2026-03-17 11:14:43'),(652,'dev','ruoyi_group',1,0,0,0,3,0,1773717343161,3,'','',0,'2026-03-17 11:15:43','2026-03-17 11:15:43'),(653,'dev','ruoyi_group',1,0,0,0,3,0,1773717403159,3,'','',0,'2026-03-17 11:16:43','2026-03-17 11:16:43'),(654,'dev','ruoyi_group',1,0,0,0,3,0,1773717463162,3,'','',0,'2026-03-17 11:17:43','2026-03-17 11:17:43'),(655,'dev','ruoyi_group',1,0,0,0,3,0,1773717523163,3,'','',0,'2026-03-17 11:18:43','2026-03-17 11:18:43'),(656,'dev','ruoyi_group',1,0,0,0,3,0,1773717583162,3,'','',0,'2026-03-17 11:19:43','2026-03-17 11:19:43'),(657,'dev','ruoyi_group',1,0,0,0,3,0,1773717643162,3,'','',0,'2026-03-17 11:20:43','2026-03-17 11:20:43'),(658,'dev','ruoyi_group',1,0,0,0,3,0,1773717703163,3,'','',0,'2026-03-17 11:21:43','2026-03-17 11:21:43'),(659,'dev','ruoyi_group',1,0,0,0,3,0,1773717763163,3,'','',0,'2026-03-17 11:22:43','2026-03-17 11:22:43'),(660,'dev','ruoyi_group',1,0,0,0,3,0,1773717823160,3,'','',0,'2026-03-17 11:23:43','2026-03-17 11:23:43'),(661,'dev','ruoyi_group',1,0,0,0,3,0,1773717883162,3,'','',0,'2026-03-17 11:24:43','2026-03-17 11:24:43'),(662,'dev','ruoyi_group',1,0,0,0,3,0,1773717943165,3,'','',0,'2026-03-17 11:25:43','2026-03-17 11:25:43'),(663,'dev','ruoyi_group',1,0,0,0,3,0,1773718003160,3,'','',0,'2026-03-17 11:26:43','2026-03-17 11:26:43'),(664,'dev','ruoyi_group',1,0,0,0,3,0,1773718063164,3,'','',0,'2026-03-17 11:27:43','2026-03-17 11:27:43'),(665,'dev','ruoyi_group',1,0,0,0,3,0,1773718123165,3,'','',0,'2026-03-17 11:28:43','2026-03-17 11:28:43'),(666,'dev','ruoyi_group',1,0,0,0,3,0,1773718183163,3,'','',0,'2026-03-17 11:29:43','2026-03-17 11:29:43'),(667,'dev','ruoyi_group',1,0,0,0,3,0,1773718243077,3,'','',0,'2026-03-17 11:30:43','2026-03-17 11:30:43'),(668,'dev','ruoyi_group',1,0,0,0,3,0,1773718303264,3,'','',0,'2026-03-17 11:31:43','2026-03-17 11:31:43'),(669,'dev','ruoyi_group',1,0,0,0,3,0,1773718363177,3,'','',0,'2026-03-17 11:32:43','2026-03-17 11:32:43'),(670,'dev','ruoyi_group',1,0,0,0,3,0,1773718423160,3,'','',0,'2026-03-17 11:33:43','2026-03-17 11:33:43'),(671,'dev','ruoyi_group',1,0,0,0,3,0,1773718483169,3,'','',0,'2026-03-17 11:34:43','2026-03-17 11:34:43'),(672,'dev','ruoyi_group',1,0,0,0,3,0,1773718543167,3,'','',0,'2026-03-17 11:35:43','2026-03-17 11:35:43'),(673,'dev','ruoyi_group',1,0,0,0,3,0,1773718603171,3,'','',0,'2026-03-17 11:36:43','2026-03-17 11:36:43'),(674,'dev','ruoyi_group',1,0,0,0,3,0,1773718663216,3,'','',0,'2026-03-17 11:37:43','2026-03-17 11:37:43'),(675,'dev','ruoyi_group',1,0,0,0,3,0,1773718723168,3,'','',0,'2026-03-17 11:38:43','2026-03-17 11:38:43'),(676,'dev','ruoyi_group',1,0,0,0,3,0,1773718783167,3,'','',0,'2026-03-17 11:39:43','2026-03-17 11:39:43'),(677,'dev','ruoyi_group',1,0,0,0,3,0,1773718843161,3,'','',0,'2026-03-17 11:40:43','2026-03-17 11:40:43'),(678,'dev','ruoyi_group',1,0,0,0,3,0,1773718903180,3,'','',0,'2026-03-17 11:41:43','2026-03-17 11:41:43'),(679,'dev','ruoyi_group',1,0,0,0,3,0,1773718963163,3,'','',0,'2026-03-17 11:42:43','2026-03-17 11:42:43'),(680,'dev','ruoyi_group',1,0,0,0,3,0,1773719023493,3,'','',0,'2026-03-17 11:43:43','2026-03-17 11:43:44'),(681,'dev','ruoyi_group',1,0,0,0,3,0,1773719083164,3,'','',0,'2026-03-17 11:44:43','2026-03-17 11:44:43'),(682,'dev','ruoyi_group',1,0,0,0,3,0,1773719143163,3,'','',0,'2026-03-17 11:45:43','2026-03-17 11:45:43'),(683,'dev','ruoyi_group',1,0,0,0,3,0,1773719203060,3,'','',0,'2026-03-17 11:46:43','2026-03-17 11:46:43'),(684,'dev','ruoyi_group',1,0,0,0,3,0,1773719263166,3,'','',0,'2026-03-17 11:47:43','2026-03-17 11:47:43'),(685,'dev','ruoyi_group',1,0,0,0,3,0,1773719323164,3,'','',0,'2026-03-17 11:48:43','2026-03-17 11:48:43'),(686,'dev','ruoyi_group',1,0,0,0,3,0,1773719383160,3,'','',0,'2026-03-17 11:49:43','2026-03-17 11:49:43'),(687,'dev','ruoyi_group',1,0,0,0,3,0,1773719443169,3,'','',0,'2026-03-17 11:50:43','2026-03-17 11:50:43'),(688,'dev','ruoyi_group',1,0,0,0,3,0,1773719503161,3,'','',0,'2026-03-17 11:51:43','2026-03-17 11:51:43'),(689,'dev','ruoyi_group',1,0,0,0,3,0,1773735239235,3,'','',0,'2026-03-17 16:13:59','2026-03-17 16:14:00'),(690,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-17 16:15:56','2026-03-17 16:15:56'),(691,'dev','ruoyi_group',1,0,0,0,3,0,1773735415792,3,'','',0,'2026-03-17 16:16:56','2026-03-17 16:16:56'),(692,'dev','ruoyi_group',1,0,0,0,3,0,1773735475666,3,'','',0,'2026-03-17 16:17:56','2026-03-17 16:17:56'),(693,'dev','ruoyi_group',1,0,0,0,3,0,1773735542971,3,'','',0,'2026-03-17 16:19:00','2026-03-17 16:19:03'),(694,'dev','ruoyi_group',1,0,0,0,3,0,1773735595667,3,'','',0,'2026-03-17 16:19:56','2026-03-17 16:19:56'),(695,'dev','ruoyi_group',1,0,0,0,3,0,1773735655665,3,'','',0,'2026-03-17 16:20:56','2026-03-17 16:20:56'),(696,'dev','ruoyi_group',1,0,0,0,3,0,1773735715665,3,'','',0,'2026-03-17 16:21:56','2026-03-17 16:21:56'),(697,'dev','ruoyi_group',1,0,0,0,3,0,1773735775663,3,'','',0,'2026-03-17 16:22:56','2026-03-17 16:22:56'),(698,'dev','ruoyi_group',1,0,0,0,3,0,1773735835665,3,'','',0,'2026-03-17 16:23:56','2026-03-17 16:23:56'),(699,'dev','ruoyi_group',1,0,0,0,3,0,1773735895664,3,'','',0,'2026-03-17 16:24:56','2026-03-17 16:24:56'),(700,'dev','ruoyi_group',1,0,0,0,3,0,1773735955664,3,'','',0,'2026-03-17 16:25:56','2026-03-17 16:25:56'),(701,'dev','ruoyi_group',1,0,0,0,3,0,1773736015666,3,'','',0,'2026-03-17 16:26:56','2026-03-17 16:26:56'),(702,'dev','ruoyi_group',1,0,0,0,3,0,1773736075667,3,'','',0,'2026-03-17 16:27:56','2026-03-17 16:27:56'),(703,'dev','ruoyi_group',1,0,0,0,3,0,1773736135663,3,'','',0,'2026-03-17 16:28:56','2026-03-17 16:28:56'),(704,'dev','ruoyi_group',1,0,0,0,3,0,1773736195674,3,'','',0,'2026-03-17 16:29:56','2026-03-17 16:29:56'),(705,'dev','ruoyi_group',1,0,0,0,3,0,1773736255668,3,'','',0,'2026-03-17 16:30:56','2026-03-17 16:30:56'),(706,'dev','ruoyi_group',1,0,0,0,3,0,1773736315666,3,'','',0,'2026-03-17 16:31:56','2026-03-17 16:31:56'),(707,'dev','ruoyi_group',1,0,0,0,3,0,1773736375665,3,'','',0,'2026-03-17 16:32:56','2026-03-17 16:32:56'),(708,'dev','ruoyi_group',1,0,0,0,3,0,1773736435672,3,'','',0,'2026-03-17 16:33:56','2026-03-17 16:33:56'),(709,'dev','ruoyi_group',1,0,0,0,3,0,1773736495669,3,'','',0,'2026-03-17 16:34:56','2026-03-17 16:34:56'),(710,'dev','ruoyi_group',1,0,0,0,3,0,1773736555665,3,'','',0,'2026-03-17 16:35:56','2026-03-17 16:35:56'),(711,'dev','ruoyi_group',1,0,0,0,3,0,1773736615663,3,'','',0,'2026-03-17 16:36:56','2026-03-17 16:36:56'),(712,'dev','ruoyi_group',1,0,0,0,3,0,1773736675665,3,'','',0,'2026-03-17 16:37:56','2026-03-17 16:37:56'),(713,'dev','ruoyi_group',1,0,0,0,3,0,1773736735665,3,'','',0,'2026-03-17 16:38:56','2026-03-17 16:38:56'),(714,'dev','ruoyi_group',1,0,0,0,3,0,1773736795681,3,'','',0,'2026-03-17 16:39:56','2026-03-17 16:39:56'),(715,'dev','ruoyi_group',1,0,0,0,3,0,1773736855672,3,'','',0,'2026-03-17 16:40:56','2026-03-17 16:40:56'),(716,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:28:06','2026-03-24 10:28:06'),(717,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:29:06','2026-03-24 10:29:06'),(718,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:30:06','2026-03-24 10:30:06'),(719,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:31:06','2026-03-24 10:31:06'),(720,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:32:06','2026-03-24 10:32:06'),(721,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:33:06','2026-03-24 10:33:06'),(722,'dev','ruoyi_group',1,0,0,0,6,2,0,3,'','',0,'2026-03-24 10:34:06','2026-03-24 10:34:06');
/*!40000 ALTER TABLE `sj_job_task_batch` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_namespace`
--

DROP TABLE IF EXISTS `sj_namespace`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_namespace` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(64) NOT NULL COMMENT '名称',
  `unique_id` varchar(64) NOT NULL COMMENT '唯一id',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '描述',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 1、删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_unique_id` (`unique_id`),
  KEY `idx_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COMMENT='命名空间';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_namespace`
--

LOCK TABLES `sj_namespace` WRITE;
/*!40000 ALTER TABLE `sj_namespace` DISABLE KEYS */;
INSERT INTO `sj_namespace` VALUES (1,'Development','dev','',0,'2026-01-23 15:29:37','2026-01-23 15:29:37'),(2,'Production','prod','',0,'2026-01-23 15:29:37','2026-01-23 15:29:37');
/*!40000 ALTER TABLE `sj_namespace` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_notify_config`
--

DROP TABLE IF EXISTS `sj_notify_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_notify_config` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `notify_name` varchar(64) NOT NULL DEFAULT '' COMMENT '通知名称',
  `system_task_type` tinyint(4) NOT NULL DEFAULT '3' COMMENT '任务类型 1. 重试任务 2. 重试回调 3、JOB任务 4、WORKFLOW任务',
  `notify_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '通知状态 0、未启用 1、启用',
  `recipient_ids` varchar(128) NOT NULL COMMENT '接收人id列表',
  `notify_threshold` int(11) NOT NULL DEFAULT '0' COMMENT '通知阈值',
  `notify_scene` tinyint(4) NOT NULL DEFAULT '0' COMMENT '通知场景',
  `rate_limiter_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '限流状态 0、未启用 1、启用',
  `rate_limiter_threshold` int(11) NOT NULL DEFAULT '0' COMMENT '每秒限流阈值',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '描述',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_namespace_id_group_name_scene_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_notify_config`
--

LOCK TABLES `sj_notify_config` WRITE;
/*!40000 ALTER TABLE `sj_notify_config` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_notify_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_notify_recipient`
--

DROP TABLE IF EXISTS `sj_notify_recipient`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_notify_recipient` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `recipient_name` varchar(64) NOT NULL COMMENT '接收人名称',
  `notify_type` tinyint(4) NOT NULL DEFAULT '0' COMMENT '通知类型 1、钉钉 2、邮件 3、企业微信 4 飞书 5 webhook',
  `notify_attribute` varchar(512) NOT NULL COMMENT '配置属性',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '描述',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_namespace_id` (`namespace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警通知接收人';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_notify_recipient`
--

LOCK TABLES `sj_notify_recipient` WRITE;
/*!40000 ALTER TABLE `sj_notify_recipient` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_notify_recipient` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_retry`
--

DROP TABLE IF EXISTS `sj_retry`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_retry` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `group_id` bigint(20) NOT NULL COMMENT '组Id',
  `scene_name` varchar(64) NOT NULL COMMENT '场景名称',
  `scene_id` bigint(20) NOT NULL COMMENT '场景ID',
  `idempotent_id` varchar(64) NOT NULL COMMENT '幂等id',
  `biz_no` varchar(64) NOT NULL DEFAULT '' COMMENT '业务编号',
  `executor_name` varchar(512) NOT NULL DEFAULT '' COMMENT '执行器名称',
  `args_str` text NOT NULL COMMENT '执行方法参数',
  `ext_attrs` text NOT NULL COMMENT '扩展字段',
  `serializer_name` varchar(32) NOT NULL DEFAULT 'jackson' COMMENT '执行方法参数序列化器名称',
  `next_trigger_at` bigint(13) NOT NULL COMMENT '下次触发时间',
  `retry_count` int(11) NOT NULL DEFAULT '0' COMMENT '重试次数',
  `retry_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '重试状态 0、重试中 1、成功 2、最大重试次数',
  `task_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '任务类型 1、重试数据 2、回调数据',
  `bucket_index` int(11) NOT NULL DEFAULT '0' COMMENT 'bucket',
  `parent_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '父节点id',
  `deleted` bigint(20) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_scene_tasktype_idempotentid_deleted` (`scene_id`,`task_type`,`idempotent_id`,`deleted`),
  KEY `idx_biz_no` (`biz_no`),
  KEY `idx_idempotent_id` (`idempotent_id`),
  KEY `idx_retry_status_bucket_index` (`retry_status`,`bucket_index`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_create_dt` (`create_dt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='重试信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_retry`
--

LOCK TABLES `sj_retry` WRITE;
/*!40000 ALTER TABLE `sj_retry` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_retry` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_retry_dead_letter`
--

DROP TABLE IF EXISTS `sj_retry_dead_letter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_retry_dead_letter` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `group_id` bigint(20) NOT NULL COMMENT '组Id',
  `scene_name` varchar(64) NOT NULL COMMENT '场景名称',
  `scene_id` bigint(20) NOT NULL COMMENT '场景ID',
  `idempotent_id` varchar(64) NOT NULL COMMENT '幂等id',
  `biz_no` varchar(64) NOT NULL DEFAULT '' COMMENT '业务编号',
  `executor_name` varchar(512) NOT NULL DEFAULT '' COMMENT '执行器名称',
  `serializer_name` varchar(32) NOT NULL DEFAULT 'jackson' COMMENT '执行方法参数序列化器名称',
  `args_str` text NOT NULL COMMENT '执行方法参数',
  `ext_attrs` text NOT NULL COMMENT '扩展字段',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_namespace_id_group_name_scene_name` (`namespace_id`,`group_name`,`scene_name`),
  KEY `idx_idempotent_id` (`idempotent_id`),
  KEY `idx_biz_no` (`biz_no`),
  KEY `idx_create_dt` (`create_dt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='死信队列表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_retry_dead_letter`
--

LOCK TABLES `sj_retry_dead_letter` WRITE;
/*!40000 ALTER TABLE `sj_retry_dead_letter` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_retry_dead_letter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_retry_scene_config`
--

DROP TABLE IF EXISTS `sj_retry_scene_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_retry_scene_config` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `scene_name` varchar(64) NOT NULL COMMENT '场景名称',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `scene_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '组状态 0、未启用 1、启用',
  `max_retry_count` int(11) NOT NULL DEFAULT '5' COMMENT '最大重试次数',
  `back_off` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1、默认等级 2、固定间隔时间 3、CRON 表达式',
  `trigger_interval` varchar(16) NOT NULL DEFAULT '' COMMENT '间隔时长',
  `notify_ids` varchar(128) NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
  `deadline_request` bigint(20) unsigned NOT NULL DEFAULT '60000' COMMENT 'Deadline Request 调用链超时 单位毫秒',
  `executor_timeout` int(11) unsigned NOT NULL DEFAULT '5' COMMENT '任务执行超时时间，单位秒',
  `route_key` tinyint(4) NOT NULL DEFAULT '4' COMMENT '路由策略',
  `block_strategy` tinyint(4) NOT NULL DEFAULT '1' COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行',
  `cb_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '回调状态 0、不开启 1、开启',
  `cb_trigger_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1、默认等级 2、固定间隔时间 3、CRON 表达式',
  `cb_max_count` int(11) NOT NULL DEFAULT '16' COMMENT '回调的最大执行次数',
  `cb_trigger_interval` varchar(16) NOT NULL DEFAULT '' COMMENT '回调的最大执行次数',
  `owner_id` bigint(20) DEFAULT NULL COMMENT '负责人id',
  `labels` varchar(512) DEFAULT '' COMMENT '标签',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '描述',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_namespace_id_group_name_scene_name` (`namespace_id`,`group_name`,`scene_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场景配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_retry_scene_config`
--

LOCK TABLES `sj_retry_scene_config` WRITE;
/*!40000 ALTER TABLE `sj_retry_scene_config` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_retry_scene_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_retry_summary`
--

DROP TABLE IF EXISTS `sj_retry_summary`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_retry_summary` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL DEFAULT '' COMMENT '组名称',
  `scene_name` varchar(64) NOT NULL DEFAULT '' COMMENT '场景名称',
  `trigger_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '统计时间',
  `running_num` int(11) NOT NULL DEFAULT '0' COMMENT '重试中-日志数量',
  `finish_num` int(11) NOT NULL DEFAULT '0' COMMENT '重试完成-日志数量',
  `max_count_num` int(11) NOT NULL DEFAULT '0' COMMENT '重试到达最大次数-日志数量',
  `suspend_num` int(11) NOT NULL DEFAULT '0' COMMENT '暂停重试-日志数量',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_scene_name_trigger_at` (`namespace_id`,`group_name`,`scene_name`,`trigger_at`) USING BTREE,
  KEY `idx_trigger_at` (`trigger_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DashBoard_Retry';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_retry_summary`
--

LOCK TABLES `sj_retry_summary` WRITE;
/*!40000 ALTER TABLE `sj_retry_summary` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_retry_summary` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_retry_task`
--

DROP TABLE IF EXISTS `sj_retry_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_retry_task` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `scene_name` varchar(64) NOT NULL COMMENT '场景名称',
  `retry_id` bigint(20) NOT NULL COMMENT '重试信息Id',
  `ext_attrs` text NOT NULL COMMENT '扩展字段',
  `task_status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '重试状态',
  `task_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '任务类型 1、重试数据 2、回调数据',
  `operation_reason` tinyint(4) NOT NULL DEFAULT '0' COMMENT '操作原因',
  `client_info` varchar(128) DEFAULT NULL COMMENT '客户端地址 clientId#ip:port',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_group_name_scene_name` (`namespace_id`,`group_name`,`scene_name`),
  KEY `task_status` (`task_status`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_retry_id` (`retry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='重试任务表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_retry_task`
--

LOCK TABLES `sj_retry_task` WRITE;
/*!40000 ALTER TABLE `sj_retry_task` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_retry_task` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_retry_task_log_message`
--

DROP TABLE IF EXISTS `sj_retry_task_log_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_retry_task_log_message` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `retry_id` bigint(20) NOT NULL COMMENT '重试信息Id',
  `retry_task_id` bigint(20) NOT NULL COMMENT '重试任务Id',
  `message` longtext NOT NULL COMMENT '异常信息',
  `log_num` int(11) NOT NULL DEFAULT '1' COMMENT '日志数量',
  `real_time` bigint(13) NOT NULL DEFAULT '0' COMMENT '上报时间',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_namespace_id_group_name_retry_task_id` (`namespace_id`,`group_name`,`retry_task_id`),
  KEY `idx_create_dt` (`create_dt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务调度日志信息记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_retry_task_log_message`
--

LOCK TABLES `sj_retry_task_log_message` WRITE;
/*!40000 ALTER TABLE `sj_retry_task_log_message` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_retry_task_log_message` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_server_node`
--

DROP TABLE IF EXISTS `sj_server_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_server_node` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `host_id` varchar(64) NOT NULL COMMENT '主机id',
  `host_ip` varchar(64) NOT NULL COMMENT '机器ip',
  `host_port` int(16) NOT NULL COMMENT '机器端口',
  `expire_at` datetime NOT NULL COMMENT '过期时间',
  `node_type` tinyint(4) NOT NULL COMMENT '节点类型 1、客户端 2、是服务端',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `labels` varchar(512) DEFAULT '' COMMENT '标签',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_host_id_host_ip` (`host_id`,`host_ip`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`),
  KEY `idx_expire_at_node_type` (`expire_at`,`node_type`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COMMENT='服务器节点';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_server_node`
--

LOCK TABLES `sj_server_node` WRITE;
/*!40000 ALTER TABLE `sj_server_node` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_server_node` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_system_user`
--

DROP TABLE IF EXISTS `sj_system_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_system_user` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(64) NOT NULL COMMENT '账号',
  `password` varchar(128) NOT NULL COMMENT '密码',
  `role` tinyint(4) NOT NULL DEFAULT '0' COMMENT '角色：1-普通用户、2-管理员',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_system_user`
--

LOCK TABLES `sj_system_user` WRITE;
/*!40000 ALTER TABLE `sj_system_user` DISABLE KEYS */;
INSERT INTO `sj_system_user` VALUES (1,'admin','465c194afb65670f38322df087f0a9bb225cc257e43eb4ac5a0c98ef5b3173ac',2,'2026-01-23 15:29:42','2026-01-23 15:29:42');
/*!40000 ALTER TABLE `sj_system_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_system_user_permission`
--

DROP TABLE IF EXISTS `sj_system_user_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_system_user_permission` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `system_user_id` bigint(20) NOT NULL COMMENT '系统用户id',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_namespace_id_group_name_system_user_id` (`namespace_id`,`group_name`,`system_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_system_user_permission`
--

LOCK TABLES `sj_system_user_permission` WRITE;
/*!40000 ALTER TABLE `sj_system_user_permission` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_system_user_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_workflow`
--

DROP TABLE IF EXISTS `sj_workflow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_workflow` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `workflow_name` varchar(64) NOT NULL COMMENT '工作流名称',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `workflow_status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '工作流状态 0、关闭、1、开启',
  `trigger_type` tinyint(4) NOT NULL COMMENT '触发类型 1.CRON 表达式 2. 固定时间',
  `trigger_interval` varchar(255) NOT NULL COMMENT '间隔时长',
  `next_trigger_at` bigint(20) NOT NULL COMMENT '下次触发时间',
  `block_strategy` tinyint(4) NOT NULL DEFAULT '1' COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行',
  `executor_timeout` int(11) NOT NULL DEFAULT '0' COMMENT '任务执行超时时间，单位秒',
  `description` varchar(256) NOT NULL DEFAULT '' COMMENT '描述',
  `flow_info` text COMMENT '流程信息',
  `wf_context` text COMMENT '上下文',
  `notify_ids` varchar(128) NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
  `bucket_index` int(11) NOT NULL DEFAULT '0' COMMENT 'bucket',
  `version` int(11) NOT NULL COMMENT '版本号',
  `owner_id` bigint(20) DEFAULT NULL COMMENT '负责人id',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 1、删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_workflow`
--

LOCK TABLES `sj_workflow` WRITE;
/*!40000 ALTER TABLE `sj_workflow` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_workflow` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_workflow_node`
--

DROP TABLE IF EXISTS `sj_workflow_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_workflow_node` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `node_name` varchar(64) NOT NULL COMMENT '节点名称',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `job_id` bigint(20) NOT NULL COMMENT '任务信息id',
  `workflow_id` bigint(20) NOT NULL COMMENT '工作流ID',
  `node_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1、任务节点 2、条件节点',
  `expression_type` tinyint(4) NOT NULL DEFAULT '0' COMMENT '1、SpEl、2、Aviator 3、QL',
  `fail_strategy` tinyint(4) NOT NULL DEFAULT '1' COMMENT '失败策略 1、跳过 2、阻塞',
  `workflow_node_status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '工作流节点状态 0、关闭、1、开启',
  `priority_level` int(11) NOT NULL DEFAULT '1' COMMENT '优先级',
  `node_info` text COMMENT '节点信息 ',
  `version` int(11) NOT NULL COMMENT '版本号',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 1、删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流节点';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_workflow_node`
--

LOCK TABLES `sj_workflow_node` WRITE;
/*!40000 ALTER TABLE `sj_workflow_node` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_workflow_node` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sj_workflow_task_batch`
--

DROP TABLE IF EXISTS `sj_workflow_task_batch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sj_workflow_task_batch` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `namespace_id` varchar(64) NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
  `group_name` varchar(64) NOT NULL COMMENT '组名称',
  `workflow_id` bigint(20) NOT NULL COMMENT '工作流任务id',
  `task_batch_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '任务批次状态 0、失败 1、成功',
  `operation_reason` tinyint(4) NOT NULL DEFAULT '0' COMMENT '操作原因',
  `flow_info` text COMMENT '流程信息',
  `wf_context` text COMMENT '全局上下文',
  `execution_at` bigint(13) NOT NULL DEFAULT '0' COMMENT '任务执行时间',
  `ext_attrs` varchar(256) DEFAULT '' COMMENT '扩展字段',
  `version` int(11) NOT NULL DEFAULT '1' COMMENT '版本号',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 1、删除',
  `create_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_dt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_job_id_task_batch_status` (`workflow_id`,`task_batch_status`),
  KEY `idx_create_dt` (`create_dt`),
  KEY `idx_namespace_id_group_name` (`namespace_id`,`group_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流批次';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sj_workflow_task_batch`
--

LOCK TABLES `sj_workflow_task_batch` WRITE;
/*!40000 ALTER TABLE `sj_workflow_task_batch` DISABLE KEYS */;
/*!40000 ALTER TABLE `sj_workflow_task_batch` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_client`
--

DROP TABLE IF EXISTS `sys_client`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_client` (
  `id` bigint(20) NOT NULL COMMENT 'id',
  `client_id` varchar(64) DEFAULT NULL COMMENT '客户端id',
  `client_key` varchar(32) DEFAULT NULL COMMENT '客户端key',
  `client_secret` varchar(255) DEFAULT NULL COMMENT '客户端秘钥',
  `grant_type` varchar(255) DEFAULT NULL COMMENT '授权类型',
  `device_type` varchar(32) DEFAULT NULL COMMENT '设备类型',
  `active_timeout` int(11) DEFAULT '1800' COMMENT 'token活跃超时时间',
  `timeout` int(11) DEFAULT '604800' COMMENT 'token固定超时',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统授权表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_client`
--

LOCK TABLES `sys_client` WRITE;
/*!40000 ALTER TABLE `sys_client` DISABLE KEYS */;
INSERT INTO `sys_client` VALUES (1,'e5cd7e4891bf95d1d19206ce24a7b32e','pc','pc123','password,social','pc',1800,604800,'0','0',103,1,'2026-01-23 15:32:15',1,'2026-01-23 15:32:15'),(2,'428a8310cd442757ae699df5d894f051','app','app123','password,sms,social','android',1800,604800,'0','0',103,1,'2026-01-23 15:32:16',1,'2026-01-23 15:32:16');
/*!40000 ALTER TABLE `sys_client` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_config`
--

DROP TABLE IF EXISTS `sys_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_config` (
  `config_id` bigint(20) NOT NULL COMMENT '参数主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `config_name` varchar(100) DEFAULT '' COMMENT '参数名称',
  `config_key` varchar(100) DEFAULT '' COMMENT '参数键名',
  `config_value` varchar(500) DEFAULT '' COMMENT '参数键值',
  `config_type` char(1) DEFAULT 'N' COMMENT '系统内置（Y是 N否）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='参数配置表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_config`
--

LOCK TABLES `sys_config` WRITE;
/*!40000 ALTER TABLE `sys_config` DISABLE KEYS */;
INSERT INTO `sys_config` VALUES (1,'000000','主框架页-默认皮肤样式名称','sys.index.skinName','skin-blue','Y',103,1,'2026-01-23 15:32:08',NULL,NULL,'蓝色 skin-blue、绿色 skin-green、紫色 skin-purple、红色 skin-red、黄色 skin-yellow'),(2,'000000','用户管理-账号初始密码','sys.user.initPassword','123456','Y',103,1,'2026-01-23 15:32:09',NULL,NULL,'初始化密码 123456'),(3,'000000','主框架页-侧边栏主题','sys.index.sideTheme','theme-dark','Y',103,1,'2026-01-23 15:32:09',NULL,NULL,'深色主题theme-dark，浅色主题theme-light'),(5,'000000','账号自助-是否开启用户注册功能','sys.account.registerUser','false','Y',103,1,'2026-01-23 15:32:09',NULL,NULL,'是否开启注册用户功能（true开启，false关闭）'),(11,'000000','OSS预览列表资源开关','sys.oss.previewListResource','true','Y',103,1,'2026-01-23 15:32:09',NULL,NULL,'true:开启, false:关闭');
/*!40000 ALTER TABLE `sys_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dept`
--

DROP TABLE IF EXISTS `sys_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dept` (
  `dept_id` bigint(20) NOT NULL COMMENT '部门id',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `parent_id` bigint(20) DEFAULT '0' COMMENT '父部门id',
  `ancestors` varchar(500) DEFAULT '' COMMENT '祖级列表',
  `dept_name` varchar(30) DEFAULT '' COMMENT '部门名称',
  `dept_category` varchar(100) DEFAULT NULL COMMENT '部门类别编码',
  `order_num` int(4) DEFAULT '0' COMMENT '显示顺序',
  `leader` bigint(20) DEFAULT NULL COMMENT '负责人',
  `phone` varchar(11) DEFAULT NULL COMMENT '联系电话',
  `email` varchar(50) DEFAULT NULL COMMENT '邮箱',
  `status` char(1) DEFAULT '0' COMMENT '部门状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dept`
--

LOCK TABLES `sys_dept` WRITE;
/*!40000 ALTER TABLE `sys_dept` DISABLE KEYS */;
INSERT INTO `sys_dept` VALUES (100,'000000',0,'0','XXX科技',NULL,0,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:21',NULL,NULL),(101,'000000',100,'0,100','深圳总公司',NULL,1,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:21',NULL,NULL),(102,'000000',100,'0,100','长沙分公司',NULL,2,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:22',NULL,NULL),(103,'000000',101,'0,100,101','研发部门',NULL,1,1,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:22',NULL,NULL),(104,'000000',101,'0,100,101','市场部门',NULL,2,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:22',NULL,NULL),(105,'000000',101,'0,100,101','测试部门',NULL,3,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:23',NULL,NULL),(106,'000000',101,'0,100,101','财务部门',NULL,4,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:23',NULL,NULL),(107,'000000',101,'0,100,101','运维部门',NULL,5,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:24',NULL,NULL),(108,'000000',102,'0,100,102','市场部门',NULL,1,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:24',NULL,NULL),(109,'000000',102,'0,100,102','财务部门',NULL,2,NULL,'15888888888','xxx@qq.com','0','0',103,1,'2026-01-23 15:30:24',NULL,NULL);
/*!40000 ALTER TABLE `sys_dept` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_data`
--

DROP TABLE IF EXISTS `sys_dict_data`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_data` (
  `dict_code` bigint(20) NOT NULL COMMENT '字典编码',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `dict_sort` int(4) DEFAULT '0' COMMENT '字典排序',
  `dict_label` varchar(100) DEFAULT '' COMMENT '字典标签',
  `dict_value` varchar(100) DEFAULT '' COMMENT '字典键值',
  `dict_type` varchar(100) DEFAULT '' COMMENT '字典类型',
  `css_class` varchar(100) DEFAULT NULL COMMENT '样式属性（其他样式扩展）',
  `list_class` varchar(100) DEFAULT NULL COMMENT '表格回显样式',
  `is_default` char(1) DEFAULT 'N' COMMENT '是否默认（Y是 N否）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典数据表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_data`
--

LOCK TABLES `sys_dict_data` WRITE;
/*!40000 ALTER TABLE `sys_dict_data` DISABLE KEYS */;
INSERT INTO `sys_dict_data` VALUES (1,'000000',1,'男','0','sys_user_sex','','','Y',103,1,'2026-01-23 15:31:56',NULL,NULL,'性别男'),(2,'000000',2,'女','1','sys_user_sex','','','N',103,1,'2026-01-23 15:31:57',NULL,NULL,'性别女'),(3,'000000',3,'未知','2','sys_user_sex','','','N',103,1,'2026-01-23 15:31:57',NULL,NULL,'性别未知'),(4,'000000',1,'显示','0','sys_show_hide','','primary','Y',103,1,'2026-01-23 15:31:57',NULL,NULL,'显示菜单'),(5,'000000',2,'隐藏','1','sys_show_hide','','danger','N',103,1,'2026-01-23 15:31:58',NULL,NULL,'隐藏菜单'),(6,'000000',1,'正常','0','sys_normal_disable','','primary','Y',103,1,'2026-01-23 15:31:58',NULL,NULL,'正常状态'),(7,'000000',2,'停用','1','sys_normal_disable','','danger','N',103,1,'2026-01-23 15:31:59',NULL,NULL,'停用状态'),(12,'000000',1,'是','Y','sys_yes_no','','primary','Y',103,1,'2026-01-23 15:31:59',NULL,NULL,'系统默认是'),(13,'000000',2,'否','N','sys_yes_no','','danger','N',103,1,'2026-01-23 15:31:59',NULL,NULL,'系统默认否'),(14,'000000',1,'通知','1','sys_notice_type','','warning','Y',103,1,'2026-01-23 15:31:59',NULL,NULL,'通知'),(15,'000000',2,'公告','2','sys_notice_type','','success','N',103,1,'2026-01-23 15:32:00',NULL,NULL,'公告'),(16,'000000',1,'正常','0','sys_notice_status','','primary','Y',103,1,'2026-01-23 15:32:00',NULL,NULL,'正常状态'),(17,'000000',2,'关闭','1','sys_notice_status','','danger','N',103,1,'2026-01-23 15:32:00',NULL,NULL,'关闭状态'),(18,'000000',1,'新增','1','sys_oper_type','','info','N',103,1,'2026-01-23 15:32:01',NULL,NULL,'新增操作'),(19,'000000',2,'修改','2','sys_oper_type','','info','N',103,1,'2026-01-23 15:32:01',NULL,NULL,'修改操作'),(20,'000000',3,'删除','3','sys_oper_type','','danger','N',103,1,'2026-01-23 15:32:01',NULL,NULL,'删除操作'),(21,'000000',4,'授权','4','sys_oper_type','','primary','N',103,1,'2026-01-23 15:32:02',NULL,NULL,'授权操作'),(22,'000000',5,'导出','5','sys_oper_type','','warning','N',103,1,'2026-01-23 15:32:02',NULL,NULL,'导出操作'),(23,'000000',6,'导入','6','sys_oper_type','','warning','N',103,1,'2026-01-23 15:32:02',NULL,NULL,'导入操作'),(24,'000000',7,'强退','7','sys_oper_type','','danger','N',103,1,'2026-01-23 15:32:03',NULL,NULL,'强退操作'),(25,'000000',8,'生成代码','8','sys_oper_type','','warning','N',103,1,'2026-01-23 15:32:03',NULL,NULL,'生成操作'),(26,'000000',9,'清空数据','9','sys_oper_type','','danger','N',103,1,'2026-01-23 15:32:03',NULL,NULL,'清空操作'),(27,'000000',1,'成功','0','sys_common_status','','primary','N',103,1,'2026-01-23 15:32:03',NULL,NULL,'正常状态'),(28,'000000',2,'失败','1','sys_common_status','','danger','N',103,1,'2026-01-23 15:32:04',NULL,NULL,'停用状态'),(29,'000000',99,'其他','0','sys_oper_type','','info','N',103,1,'2026-01-23 15:32:01',NULL,NULL,'其他操作'),(30,'000000',0,'密码认证','password','sys_grant_type','el-check-tag','default','N',103,1,'2026-01-23 15:32:04',NULL,NULL,'密码认证'),(31,'000000',0,'短信认证','sms','sys_grant_type','el-check-tag','default','N',103,1,'2026-01-23 15:32:04',NULL,NULL,'短信认证'),(32,'000000',0,'邮件认证','email','sys_grant_type','el-check-tag','default','N',103,1,'2026-01-23 15:32:04',NULL,NULL,'邮件认证'),(33,'000000',0,'小程序认证','xcx','sys_grant_type','el-check-tag','default','N',103,1,'2026-01-23 15:32:05',NULL,NULL,'小程序认证'),(34,'000000',0,'三方登录认证','social','sys_grant_type','el-check-tag','default','N',103,1,'2026-01-23 15:32:05',NULL,NULL,'三方登录认证'),(35,'000000',0,'PC','pc','sys_device_type','','default','N',103,1,'2026-01-23 15:32:05',NULL,NULL,'PC'),(36,'000000',0,'安卓','android','sys_device_type','','default','N',103,1,'2026-01-23 15:32:06',NULL,NULL,'安卓'),(37,'000000',0,'iOS','ios','sys_device_type','','default','N',103,1,'2026-01-23 15:32:06',NULL,NULL,'iOS'),(38,'000000',0,'小程序','xcx','sys_device_type','','default','N',103,1,'2026-01-23 15:32:07',NULL,NULL,'小程序'),(39,'000000',1,'已撤销','cancel','wf_business_status','','danger','N',103,1,'2026-01-23 15:41:45',NULL,NULL,'已撤销'),(40,'000000',2,'草稿','draft','wf_business_status','','info','N',103,1,'2026-01-23 15:41:46',NULL,NULL,'草稿'),(41,'000000',3,'待审核','waiting','wf_business_status','','primary','N',103,1,'2026-01-23 15:41:47',NULL,NULL,'待审核'),(42,'000000',4,'已完成','finish','wf_business_status','','success','N',103,1,'2026-01-23 15:41:47',NULL,NULL,'已完成'),(43,'000000',5,'已作废','invalid','wf_business_status','','danger','N',103,1,'2026-01-23 15:41:48',NULL,NULL,'已作废'),(44,'000000',6,'已退回','back','wf_business_status','','danger','N',103,1,'2026-01-23 15:41:48',NULL,NULL,'已退回'),(45,'000000',7,'已终止','termination','wf_business_status','','danger','N',103,1,'2026-01-23 15:41:48',NULL,NULL,'已终止'),(46,'000000',1,'自定义表单','static','wf_form_type','','success','N',103,1,'2026-01-23 15:41:49',NULL,NULL,'自定义表单'),(47,'000000',2,'动态表单','dynamic','wf_form_type','','primary','N',103,1,'2026-01-23 15:41:49',NULL,NULL,'动态表单'),(48,'000000',1,'撤销','cancel','wf_task_status','','danger','N',103,1,'2026-01-23 15:41:49',NULL,NULL,'撤销'),(49,'000000',2,'通过','pass','wf_task_status','','success','N',103,1,'2026-01-23 15:41:50',NULL,NULL,'通过'),(50,'000000',3,'待审核','waiting','wf_task_status','','primary','N',103,1,'2026-01-23 15:41:50',NULL,NULL,'待审核'),(51,'000000',4,'作废','invalid','wf_task_status','','danger','N',103,1,'2026-01-23 15:41:50',NULL,NULL,'作废'),(52,'000000',5,'退回','back','wf_task_status','','danger','N',103,1,'2026-01-23 15:41:51',NULL,NULL,'退回'),(53,'000000',6,'终止','termination','wf_task_status','','danger','N',103,1,'2026-01-23 15:41:51',NULL,NULL,'终止'),(54,'000000',7,'转办','transfer','wf_task_status','','primary','N',103,1,'2026-01-23 15:41:51',NULL,NULL,'转办'),(55,'000000',8,'委托','depute','wf_task_status','','primary','N',103,1,'2026-01-23 15:41:52',NULL,NULL,'委托'),(56,'000000',9,'抄送','copy','wf_task_status','','primary','N',103,1,'2026-01-23 15:41:52',NULL,NULL,'抄送'),(57,'000000',10,'加签','sign','wf_task_status','','primary','N',103,1,'2026-01-23 15:41:53',NULL,NULL,'加签'),(58,'000000',11,'减签','sign_off','wf_task_status','','danger','N',103,1,'2026-01-23 15:41:53',NULL,NULL,'减签'),(59,'000000',11,'超时','timeout','wf_task_status','','danger','N',103,1,'2026-01-23 15:41:53',NULL,NULL,'超时');
/*!40000 ALTER TABLE `sys_dict_data` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_type`
--

DROP TABLE IF EXISTS `sys_dict_type`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_type` (
  `dict_id` bigint(20) NOT NULL COMMENT '字典主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `dict_name` varchar(100) DEFAULT '' COMMENT '字典名称',
  `dict_type` varchar(100) DEFAULT '' COMMENT '字典类型',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `tenant_id` (`tenant_id`,`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_type`
--

LOCK TABLES `sys_dict_type` WRITE;
/*!40000 ALTER TABLE `sys_dict_type` DISABLE KEYS */;
INSERT INTO `sys_dict_type` VALUES (1,'000000','用户性别','sys_user_sex',103,1,'2026-01-23 15:31:52',NULL,NULL,'用户性别列表'),(2,'000000','菜单状态','sys_show_hide',103,1,'2026-01-23 15:31:52',NULL,NULL,'菜单状态列表'),(3,'000000','系统开关','sys_normal_disable',103,1,'2026-01-23 15:31:53',NULL,NULL,'系统开关列表'),(6,'000000','系统是否','sys_yes_no',103,1,'2026-01-23 15:31:53',NULL,NULL,'系统是否列表'),(7,'000000','通知类型','sys_notice_type',103,1,'2026-01-23 15:31:53',NULL,NULL,'通知类型列表'),(8,'000000','通知状态','sys_notice_status',103,1,'2026-01-23 15:31:54',NULL,NULL,'通知状态列表'),(9,'000000','操作类型','sys_oper_type',103,1,'2026-01-23 15:31:54',NULL,NULL,'操作类型列表'),(10,'000000','系统状态','sys_common_status',103,1,'2026-01-23 15:31:54',NULL,NULL,'登录状态列表'),(11,'000000','授权类型','sys_grant_type',103,1,'2026-01-23 15:31:54',NULL,NULL,'认证授权类型'),(12,'000000','设备类型','sys_device_type',103,1,'2026-01-23 15:31:55',NULL,NULL,'客户端设备类型'),(13,'000000','业务状态','wf_business_status',103,1,'2026-01-23 15:41:43',NULL,NULL,'业务状态列表'),(14,'000000','表单类型','wf_form_type',103,1,'2026-01-23 15:41:43',NULL,NULL,'表单类型列表'),(15,'000000','任务状态','wf_task_status',103,1,'2026-01-23 15:41:45',NULL,NULL,'任务状态');
/*!40000 ALTER TABLE `sys_dict_type` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_logininfor`
--

DROP TABLE IF EXISTS `sys_logininfor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_logininfor` (
  `info_id` bigint(20) NOT NULL COMMENT '访问ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `user_name` varchar(50) DEFAULT '' COMMENT '用户账号',
  `client_key` varchar(32) DEFAULT '' COMMENT '客户端',
  `device_type` varchar(32) DEFAULT '' COMMENT '设备类型',
  `ipaddr` varchar(128) DEFAULT '' COMMENT '登录IP地址',
  `login_location` varchar(255) DEFAULT '' COMMENT '登录地点',
  `browser` varchar(50) DEFAULT '' COMMENT '浏览器类型',
  `os` varchar(50) DEFAULT '' COMMENT '操作系统',
  `status` char(1) DEFAULT '0' COMMENT '登录状态（0成功 1失败）',
  `msg` varchar(255) DEFAULT '' COMMENT '提示消息',
  `login_time` datetime DEFAULT NULL COMMENT '访问时间',
  PRIMARY KEY (`info_id`),
  KEY `idx_sys_logininfor_s` (`status`),
  KEY `idx_sys_logininfor_lt` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统访问记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_logininfor`
--

LOCK TABLES `sys_logininfor` WRITE;
/*!40000 ALTER TABLE `sys_logininfor` DISABLE KEYS */;
INSERT INTO `sys_logininfor` VALUES (2015696201171558402,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-01-26 15:59:59'),(2018245906808090625,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-02-02 16:51:36'),(2019209885617451010,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-02-05 08:42:06'),(2019236991600652290,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-02-05 10:29:49'),(2019250552171360257,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-02-05 11:23:42'),(2033439242741309442,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-03-16 15:04:30'),(2033709953259077634,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-03-17 09:00:12'),(2033819795470614529,'000000','admin','pc','pc','127.0.0.1','内网IP','MSEdge','Windows 10 or Windows Server 2016','0','登录成功','2026-03-17 16:16:40');
/*!40000 ALTER TABLE `sys_logininfor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_menu`
--

DROP TABLE IF EXISTS `sys_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `menu_id` bigint(20) NOT NULL COMMENT '菜单ID',
  `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint(20) DEFAULT '0' COMMENT '父菜单ID',
  `order_num` int(4) DEFAULT '0' COMMENT '显示顺序',
  `path` varchar(200) DEFAULT '' COMMENT '路由地址',
  `component` varchar(255) DEFAULT NULL COMMENT '组件路径',
  `query_param` varchar(255) DEFAULT NULL COMMENT '路由参数',
  `is_frame` int(1) DEFAULT '1' COMMENT '是否为外链（0是 1否）',
  `is_cache` int(1) DEFAULT '0' COMMENT '是否缓存（0缓存 1不缓存）',
  `menu_type` char(1) DEFAULT '' COMMENT '菜单类型（M目录 C菜单 F按钮）',
  `visible` char(1) DEFAULT '0' COMMENT '显示状态（0显示 1隐藏）',
  `status` char(1) DEFAULT '0' COMMENT '菜单状态（0正常 1停用）',
  `perms` varchar(100) DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(100) DEFAULT '#' COMMENT '菜单图标',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT '' COMMENT '备注',
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_menu`
--

LOCK TABLES `sys_menu` WRITE;
/*!40000 ALTER TABLE `sys_menu` DISABLE KEYS */;
INSERT INTO `sys_menu` VALUES (1,'系统管理',0,1,'system',NULL,'',1,0,'M','0','0','','system',103,1,'2026-01-23 15:30:31',NULL,NULL,'系统管理目录'),(2,'系统监控',0,3,'monitor',NULL,'',1,0,'M','0','0','','monitor',103,1,'2026-01-23 15:30:32',NULL,NULL,'系统监控目录'),(3,'系统工具',0,4,'tool',NULL,'',1,0,'M','0','0','','tool',103,1,'2026-01-23 15:30:32',NULL,NULL,'系统工具目录'),(4,'PLUS官网',0,5,'https://gitee.com/dromara/RuoYi-Vue-Plus',NULL,'',0,0,'M','0','0','','guide',103,1,'2026-01-23 15:30:33',NULL,NULL,'RuoYi-Vue-Plus官网地址'),(5,'测试菜单',0,5,'demo',NULL,'',1,0,'M','0','0','','star',103,1,'2026-01-23 15:30:33',NULL,NULL,'测试菜单'),(6,'租户管理',0,2,'tenant',NULL,'',1,0,'M','0','0','','chart',103,1,'2026-01-23 15:30:31',NULL,NULL,'租户管理目录'),(100,'用户管理',1,1,'user','system/user/index','',1,0,'C','0','0','system:user:list','user',103,1,'2026-01-23 15:30:34',NULL,NULL,'用户管理菜单'),(101,'角色管理',1,2,'role','system/role/index','',1,0,'C','0','0','system:role:list','peoples',103,1,'2026-01-23 15:30:34',NULL,NULL,'角色管理菜单'),(102,'菜单管理',1,3,'menu','system/menu/index','',1,0,'C','0','0','system:menu:list','tree-table',103,1,'2026-01-23 15:30:34',NULL,NULL,'菜单管理菜单'),(103,'部门管理',1,4,'dept','system/dept/index','',1,0,'C','0','0','system:dept:list','tree',103,1,'2026-01-23 15:30:35',NULL,NULL,'部门管理菜单'),(104,'岗位管理',1,5,'post','system/post/index','',1,0,'C','0','0','system:post:list','post',103,1,'2026-01-23 15:30:35',NULL,NULL,'岗位管理菜单'),(105,'字典管理',1,6,'dict','system/dict/index','',1,0,'C','0','0','system:dict:list','dict',103,1,'2026-01-23 15:30:35',NULL,NULL,'字典管理菜单'),(106,'参数设置',1,7,'config','system/config/index','',1,0,'C','0','0','system:config:list','edit',103,1,'2026-01-23 15:30:36',NULL,NULL,'参数设置菜单'),(107,'通知公告',1,8,'notice','system/notice/index','',1,0,'C','0','0','system:notice:list','message',103,1,'2026-01-23 15:30:36',NULL,NULL,'通知公告菜单'),(108,'日志管理',1,9,'log','','',1,0,'M','0','0','','log',103,1,'2026-01-23 15:30:36',NULL,NULL,'日志管理菜单'),(109,'在线用户',2,1,'online','monitor/online/index','',1,0,'C','0','0','monitor:online:list','online',103,1,'2026-01-23 15:30:36',NULL,NULL,'在线用户菜单'),(113,'缓存监控',2,5,'cache','monitor/cache/index','',1,0,'C','0','0','monitor:cache:list','redis',103,1,'2026-01-23 15:30:37',NULL,NULL,'缓存监控菜单'),(115,'代码生成',3,2,'gen','tool/gen/index','',1,0,'C','0','0','tool:gen:list','code',103,1,'2026-01-23 15:30:37',NULL,NULL,'代码生成菜单'),(116,'修改生成配置',3,2,'gen-edit/index/:tableId','tool/gen/editTable','',1,1,'C','1','0','tool:gen:edit','#',103,1,'2026-01-23 15:30:38',NULL,NULL,'/tool/gen'),(117,'Admin监控',2,5,'Admin','monitor/admin/index','',1,0,'C','0','0','monitor:admin:list','dashboard',103,1,'2026-01-23 15:30:40',NULL,NULL,'Admin监控菜单'),(118,'文件管理',1,10,'oss','system/oss/index','',1,0,'C','0','0','system:oss:list','upload',103,1,'2026-01-23 15:30:40',NULL,NULL,'文件管理菜单'),(120,'任务调度中心',2,6,'snailjob','monitor/snailjob/index','',1,0,'C','0','0','monitor:snailjob:list','job',103,1,'2026-01-23 15:30:41',NULL,NULL,'SnailJob控制台菜单'),(121,'租户管理',6,1,'tenant','system/tenant/index','',1,0,'C','0','0','system:tenant:list','list',103,1,'2026-01-23 15:30:37',NULL,NULL,'租户管理菜单'),(122,'租户套餐管理',6,2,'tenantPackage','system/tenantPackage/index','',1,0,'C','0','0','system:tenantPackage:list','form',103,1,'2026-01-23 15:30:37',NULL,NULL,'租户套餐管理菜单'),(123,'客户端管理',1,11,'client','system/client/index','',1,0,'C','0','0','system:client:list','international',103,1,'2026-01-23 15:30:38',NULL,NULL,'客户端管理菜单'),(130,'分配用户',1,2,'role-auth/user/:roleId','system/role/authUser','',1,1,'C','1','0','system:role:edit','#',103,1,'2026-01-23 15:30:38',NULL,NULL,'/system/role'),(131,'分配角色',1,1,'user-auth/role/:userId','system/user/authRole','',1,1,'C','1','0','system:user:edit','#',103,1,'2026-01-23 15:30:39',NULL,NULL,'/system/user'),(132,'字典数据',1,6,'dict-data/index/:dictId','system/dict/data','',1,1,'C','1','0','system:dict:list','#',103,1,'2026-01-23 15:30:39',NULL,NULL,'/system/dict'),(133,'文件配置管理',1,10,'oss-config/index','system/oss/config','',1,1,'C','1','0','system:ossConfig:list','#',103,1,'2026-01-23 15:30:39',NULL,NULL,'/system/oss'),(500,'操作日志',108,1,'operlog','monitor/operlog/index','',1,0,'C','0','0','monitor:operlog:list','form',103,1,'2026-01-23 15:30:41',NULL,NULL,'操作日志菜单'),(501,'登录日志',108,2,'logininfor','monitor/logininfor/index','',1,0,'C','0','0','monitor:logininfor:list','logininfor',103,1,'2026-01-23 15:30:41',NULL,NULL,'登录日志菜单'),(1001,'用户查询',100,1,'','','',1,0,'F','0','0','system:user:query','#',103,1,'2026-01-23 15:30:42',NULL,NULL,''),(1002,'用户新增',100,2,'','','',1,0,'F','0','0','system:user:add','#',103,1,'2026-01-23 15:30:42',NULL,NULL,''),(1003,'用户修改',100,3,'','','',1,0,'F','0','0','system:user:edit','#',103,1,'2026-01-23 15:30:43',NULL,NULL,''),(1004,'用户删除',100,4,'','','',1,0,'F','0','0','system:user:remove','#',103,1,'2026-01-23 15:30:43',NULL,NULL,''),(1005,'用户导出',100,5,'','','',1,0,'F','0','0','system:user:export','#',103,1,'2026-01-23 15:30:43',NULL,NULL,''),(1006,'用户导入',100,6,'','','',1,0,'F','0','0','system:user:import','#',103,1,'2026-01-23 15:30:44',NULL,NULL,''),(1007,'重置密码',100,7,'','','',1,0,'F','0','0','system:user:resetPwd','#',103,1,'2026-01-23 15:30:44',NULL,NULL,''),(1008,'角色查询',101,1,'','','',1,0,'F','0','0','system:role:query','#',103,1,'2026-01-23 15:30:44',NULL,NULL,''),(1009,'角色新增',101,2,'','','',1,0,'F','0','0','system:role:add','#',103,1,'2026-01-23 15:30:44',NULL,NULL,''),(1010,'角色修改',101,3,'','','',1,0,'F','0','0','system:role:edit','#',103,1,'2026-01-23 15:30:45',NULL,NULL,''),(1011,'角色删除',101,4,'','','',1,0,'F','0','0','system:role:remove','#',103,1,'2026-01-23 15:30:45',NULL,NULL,''),(1012,'角色导出',101,5,'','','',1,0,'F','0','0','system:role:export','#',103,1,'2026-01-23 15:30:46',NULL,NULL,''),(1013,'菜单查询',102,1,'','','',1,0,'F','0','0','system:menu:query','#',103,1,'2026-01-23 15:30:46',NULL,NULL,''),(1014,'菜单新增',102,2,'','','',1,0,'F','0','0','system:menu:add','#',103,1,'2026-01-23 15:30:46',NULL,NULL,''),(1015,'菜单修改',102,3,'','','',1,0,'F','0','0','system:menu:edit','#',103,1,'2026-01-23 15:30:47',NULL,NULL,''),(1016,'菜单删除',102,4,'','','',1,0,'F','0','0','system:menu:remove','#',103,1,'2026-01-23 15:30:47',NULL,NULL,''),(1017,'部门查询',103,1,'','','',1,0,'F','0','0','system:dept:query','#',103,1,'2026-01-23 15:30:47',NULL,NULL,''),(1018,'部门新增',103,2,'','','',1,0,'F','0','0','system:dept:add','#',103,1,'2026-01-23 15:30:48',NULL,NULL,''),(1019,'部门修改',103,3,'','','',1,0,'F','0','0','system:dept:edit','#',103,1,'2026-01-23 15:30:48',NULL,NULL,''),(1020,'部门删除',103,4,'','','',1,0,'F','0','0','system:dept:remove','#',103,1,'2026-01-23 15:30:48',NULL,NULL,''),(1021,'岗位查询',104,1,'','','',1,0,'F','0','0','system:post:query','#',103,1,'2026-01-23 15:30:48',NULL,NULL,''),(1022,'岗位新增',104,2,'','','',1,0,'F','0','0','system:post:add','#',103,1,'2026-01-23 15:30:49',NULL,NULL,''),(1023,'岗位修改',104,3,'','','',1,0,'F','0','0','system:post:edit','#',103,1,'2026-01-23 15:30:49',NULL,NULL,''),(1024,'岗位删除',104,4,'','','',1,0,'F','0','0','system:post:remove','#',103,1,'2026-01-23 15:30:50',NULL,NULL,''),(1025,'岗位导出',104,5,'','','',1,0,'F','0','0','system:post:export','#',103,1,'2026-01-23 15:30:50',NULL,NULL,''),(1026,'字典查询',105,1,'#','','',1,0,'F','0','0','system:dict:query','#',103,1,'2026-01-23 15:30:50',NULL,NULL,''),(1027,'字典新增',105,2,'#','','',1,0,'F','0','0','system:dict:add','#',103,1,'2026-01-23 15:30:50',NULL,NULL,''),(1028,'字典修改',105,3,'#','','',1,0,'F','0','0','system:dict:edit','#',103,1,'2026-01-23 15:30:51',NULL,NULL,''),(1029,'字典删除',105,4,'#','','',1,0,'F','0','0','system:dict:remove','#',103,1,'2026-01-23 15:30:51',NULL,NULL,''),(1030,'字典导出',105,5,'#','','',1,0,'F','0','0','system:dict:export','#',103,1,'2026-01-23 15:30:51',NULL,NULL,''),(1031,'参数查询',106,1,'#','','',1,0,'F','0','0','system:config:query','#',103,1,'2026-01-23 15:30:51',NULL,NULL,''),(1032,'参数新增',106,2,'#','','',1,0,'F','0','0','system:config:add','#',103,1,'2026-01-23 15:30:52',NULL,NULL,''),(1033,'参数修改',106,3,'#','','',1,0,'F','0','0','system:config:edit','#',103,1,'2026-01-23 15:30:52',NULL,NULL,''),(1034,'参数删除',106,4,'#','','',1,0,'F','0','0','system:config:remove','#',103,1,'2026-01-23 15:30:52',NULL,NULL,''),(1035,'参数导出',106,5,'#','','',1,0,'F','0','0','system:config:export','#',103,1,'2026-01-23 15:30:53',NULL,NULL,''),(1036,'公告查询',107,1,'#','','',1,0,'F','0','0','system:notice:query','#',103,1,'2026-01-23 15:30:53',NULL,NULL,''),(1037,'公告新增',107,2,'#','','',1,0,'F','0','0','system:notice:add','#',103,1,'2026-01-23 15:30:53',NULL,NULL,''),(1038,'公告修改',107,3,'#','','',1,0,'F','0','0','system:notice:edit','#',103,1,'2026-01-23 15:30:53',NULL,NULL,''),(1039,'公告删除',107,4,'#','','',1,0,'F','0','0','system:notice:remove','#',103,1,'2026-01-23 15:30:54',NULL,NULL,''),(1040,'操作查询',500,1,'#','','',1,0,'F','0','0','monitor:operlog:query','#',103,1,'2026-01-23 15:30:54',NULL,NULL,''),(1041,'操作删除',500,2,'#','','',1,0,'F','0','0','monitor:operlog:remove','#',103,1,'2026-01-23 15:30:54',NULL,NULL,''),(1042,'日志导出',500,4,'#','','',1,0,'F','0','0','monitor:operlog:export','#',103,1,'2026-01-23 15:30:55',NULL,NULL,''),(1043,'登录查询',501,1,'#','','',1,0,'F','0','0','monitor:logininfor:query','#',103,1,'2026-01-23 15:30:55',NULL,NULL,''),(1044,'登录删除',501,2,'#','','',1,0,'F','0','0','monitor:logininfor:remove','#',103,1,'2026-01-23 15:30:55',NULL,NULL,''),(1045,'日志导出',501,3,'#','','',1,0,'F','0','0','monitor:logininfor:export','#',103,1,'2026-01-23 15:30:56',NULL,NULL,''),(1046,'在线查询',109,1,'#','','',1,0,'F','0','0','monitor:online:query','#',103,1,'2026-01-23 15:30:56',NULL,NULL,''),(1047,'批量强退',109,2,'#','','',1,0,'F','0','0','monitor:online:batchLogout','#',103,1,'2026-01-23 15:30:56',NULL,NULL,''),(1048,'单条强退',109,3,'#','','',1,0,'F','0','0','monitor:online:forceLogout','#',103,1,'2026-01-23 15:30:57',NULL,NULL,''),(1050,'账户解锁',501,4,'#','','',1,0,'F','0','0','monitor:logininfor:unlock','#',103,1,'2026-01-23 15:30:56',NULL,NULL,''),(1055,'生成查询',115,1,'#','','',1,0,'F','0','0','tool:gen:query','#',103,1,'2026-01-23 15:30:57',NULL,NULL,''),(1056,'生成修改',115,2,'#','','',1,0,'F','0','0','tool:gen:edit','#',103,1,'2026-01-23 15:30:57',NULL,NULL,''),(1057,'生成删除',115,3,'#','','',1,0,'F','0','0','tool:gen:remove','#',103,1,'2026-01-23 15:30:58',NULL,NULL,''),(1058,'导入代码',115,2,'#','','',1,0,'F','0','0','tool:gen:import','#',103,1,'2026-01-23 15:30:58',NULL,NULL,''),(1059,'预览代码',115,4,'#','','',1,0,'F','0','0','tool:gen:preview','#',103,1,'2026-01-23 15:30:58',NULL,NULL,''),(1060,'生成代码',115,5,'#','','',1,0,'F','0','0','tool:gen:code','#',103,1,'2026-01-23 15:30:58',NULL,NULL,''),(1061,'客户端管理查询',123,1,'#','','',1,0,'F','0','0','system:client:query','#',103,1,'2026-01-23 15:31:05',NULL,NULL,''),(1062,'客户端管理新增',123,2,'#','','',1,0,'F','0','0','system:client:add','#',103,1,'2026-01-23 15:31:05',NULL,NULL,''),(1063,'客户端管理修改',123,3,'#','','',1,0,'F','0','0','system:client:edit','#',103,1,'2026-01-23 15:31:06',NULL,NULL,''),(1064,'客户端管理删除',123,4,'#','','',1,0,'F','0','0','system:client:remove','#',103,1,'2026-01-23 15:31:06',NULL,NULL,''),(1065,'客户端管理导出',123,5,'#','','',1,0,'F','0','0','system:client:export','#',103,1,'2026-01-23 15:31:06',NULL,NULL,''),(1500,'测试单表',5,1,'demo','demo/demo/index','',1,0,'C','0','0','demo:demo:list','#',103,1,'2026-01-23 15:31:06',NULL,NULL,'测试单表菜单'),(1501,'测试单表查询',1500,1,'#','','',1,0,'F','0','0','demo:demo:query','#',103,1,'2026-01-23 15:31:07',NULL,NULL,''),(1502,'测试单表新增',1500,2,'#','','',1,0,'F','0','0','demo:demo:add','#',103,1,'2026-01-23 15:31:07',NULL,NULL,''),(1503,'测试单表修改',1500,3,'#','','',1,0,'F','0','0','demo:demo:edit','#',103,1,'2026-01-23 15:31:07',NULL,NULL,''),(1504,'测试单表删除',1500,4,'#','','',1,0,'F','0','0','demo:demo:remove','#',103,1,'2026-01-23 15:31:08',NULL,NULL,''),(1505,'测试单表导出',1500,5,'#','','',1,0,'F','0','0','demo:demo:export','#',103,1,'2026-01-23 15:31:08',NULL,NULL,''),(1506,'测试树表',5,1,'tree','demo/tree/index','',1,0,'C','0','0','demo:tree:list','#',103,1,'2026-01-23 15:31:08',NULL,NULL,'测试树表菜单'),(1507,'测试树表查询',1506,1,'#','','',1,0,'F','0','0','demo:tree:query','#',103,1,'2026-01-23 15:31:08',NULL,NULL,''),(1508,'测试树表新增',1506,2,'#','','',1,0,'F','0','0','demo:tree:add','#',103,1,'2026-01-23 15:31:09',NULL,NULL,''),(1509,'测试树表修改',1506,3,'#','','',1,0,'F','0','0','demo:tree:edit','#',103,1,'2026-01-23 15:31:09',NULL,NULL,''),(1510,'测试树表删除',1506,4,'#','','',1,0,'F','0','0','demo:tree:remove','#',103,1,'2026-01-23 15:31:09',NULL,NULL,''),(1511,'测试树表导出',1506,5,'#','','',1,0,'F','0','0','demo:tree:export','#',103,1,'2026-01-23 15:31:09',NULL,NULL,''),(1600,'文件查询',118,1,'#','','',1,0,'F','0','0','system:oss:query','#',103,1,'2026-01-23 15:30:59',NULL,NULL,''),(1601,'文件上传',118,2,'#','','',1,0,'F','0','0','system:oss:upload','#',103,1,'2026-01-23 15:30:59',NULL,NULL,''),(1602,'文件下载',118,3,'#','','',1,0,'F','0','0','system:oss:download','#',103,1,'2026-01-23 15:31:00',NULL,NULL,''),(1603,'文件删除',118,4,'#','','',1,0,'F','0','0','system:oss:remove','#',103,1,'2026-01-23 15:31:00',NULL,NULL,''),(1606,'租户查询',121,1,'#','','',1,0,'F','0','0','system:tenant:query','#',103,1,'2026-01-23 15:31:02',NULL,NULL,''),(1607,'租户新增',121,2,'#','','',1,0,'F','0','0','system:tenant:add','#',103,1,'2026-01-23 15:31:03',NULL,NULL,''),(1608,'租户修改',121,3,'#','','',1,0,'F','0','0','system:tenant:edit','#',103,1,'2026-01-23 15:31:03',NULL,NULL,''),(1609,'租户删除',121,4,'#','','',1,0,'F','0','0','system:tenant:remove','#',103,1,'2026-01-23 15:31:03',NULL,NULL,''),(1610,'租户导出',121,5,'#','','',1,0,'F','0','0','system:tenant:export','#',103,1,'2026-01-23 15:31:03',NULL,NULL,''),(1611,'租户套餐查询',122,1,'#','','',1,0,'F','0','0','system:tenantPackage:query','#',103,1,'2026-01-23 15:31:04',NULL,NULL,''),(1612,'租户套餐新增',122,2,'#','','',1,0,'F','0','0','system:tenantPackage:add','#',103,1,'2026-01-23 15:31:04',NULL,NULL,''),(1613,'租户套餐修改',122,3,'#','','',1,0,'F','0','0','system:tenantPackage:edit','#',103,1,'2026-01-23 15:31:04',NULL,NULL,''),(1614,'租户套餐删除',122,4,'#','','',1,0,'F','0','0','system:tenantPackage:remove','#',103,1,'2026-01-23 15:31:04',NULL,NULL,''),(1615,'租户套餐导出',122,5,'#','','',1,0,'F','0','0','system:tenantPackage:export','#',103,1,'2026-01-23 15:31:05',NULL,NULL,''),(1620,'配置列表',118,5,'#','','',1,0,'F','0','0','system:ossConfig:list','#',103,1,'2026-01-23 15:31:01',NULL,NULL,''),(1621,'配置添加',118,6,'#','','',1,0,'F','0','0','system:ossConfig:add','#',103,1,'2026-01-23 15:31:01',NULL,NULL,''),(1622,'配置编辑',118,6,'#','','',1,0,'F','0','0','system:ossConfig:edit','#',103,1,'2026-01-23 15:31:01',NULL,NULL,''),(1623,'配置删除',118,6,'#','','',1,0,'F','0','0','system:ossConfig:remove','#',103,1,'2026-01-23 15:31:02',NULL,NULL,''),(11616,'工作流',0,6,'workflow','','',1,0,'M','0','0','','workflow',103,1,'2026-01-23 15:41:29',NULL,NULL,''),(11618,'我的任务',0,7,'task','','',1,0,'M','0','0','','my-task',103,1,'2026-01-23 15:41:30',NULL,NULL,''),(11619,'我的待办',11618,2,'taskWaiting','workflow/task/taskWaiting','',1,1,'C','0','0','','waiting',103,1,'2026-01-23 15:41:30',NULL,NULL,''),(11620,'流程定义',11616,3,'processDefinition','workflow/processDefinition/index','',1,1,'C','0','0','','process-definition',103,1,'2026-01-23 15:41:31',NULL,NULL,''),(11621,'流程实例',11630,1,'processInstance','workflow/processInstance/index','',1,1,'C','0','0','','tree-table',103,1,'2026-01-23 15:41:32',NULL,NULL,''),(11622,'流程分类',11616,1,'category','workflow/category/index','',1,0,'C','0','0','workflow:category:list','category',103,1,'2026-01-23 15:41:33',NULL,NULL,''),(11623,'流程分类查询',11622,1,'#','','',1,0,'F','0','0','workflow:category:query','#',103,1,'2026-01-23 15:41:36',NULL,NULL,''),(11624,'流程分类新增',11622,2,'#','','',1,0,'F','0','0','workflow:category:add','#',103,1,'2026-01-23 15:41:37',NULL,NULL,''),(11625,'流程分类修改',11622,3,'#','','',1,0,'F','0','0','workflow:category:edit','#',103,1,'2026-01-23 15:41:37',NULL,NULL,''),(11626,'流程分类删除',11622,4,'#','','',1,0,'F','0','0','workflow:category:remove','#',103,1,'2026-01-23 15:41:37',NULL,NULL,''),(11627,'流程分类导出',11622,5,'#','','',1,0,'F','0','0','workflow:category:export','#',103,1,'2026-01-23 15:41:38',NULL,NULL,''),(11629,'我发起的',11618,1,'myDocument','workflow/task/myDocument','',1,1,'C','0','0','','guide',103,1,'2026-01-23 15:41:34',NULL,NULL,''),(11630,'流程监控',11616,4,'monitor','','',1,0,'M','0','0','','monitor',103,1,'2026-01-23 15:41:35',NULL,NULL,''),(11631,'待办任务',11630,2,'allTaskWaiting','workflow/task/allTaskWaiting','',1,1,'C','0','0','','waiting',103,1,'2026-01-23 15:41:35',NULL,NULL,''),(11632,'我的已办',11618,3,'taskFinish','workflow/task/taskFinish','',1,1,'C','0','0','','finish',103,1,'2026-01-23 15:41:30',NULL,NULL,''),(11633,'我的抄送',11618,4,'taskCopyList','workflow/task/taskCopyList','',1,1,'C','0','0','','my-copy',103,1,'2026-01-23 15:41:31',NULL,NULL,''),(11638,'请假申请',5,1,'leave','workflow/leave/index','',1,0,'C','0','0','workflow:leave:list','#',103,1,'2026-01-23 15:41:41',NULL,NULL,'请假申请菜单'),(11639,'请假申请查询',11638,1,'#','','',1,0,'F','0','0','workflow:leave:query','#',103,1,'2026-01-23 15:41:41',NULL,NULL,''),(11640,'请假申请新增',11638,2,'#','','',1,0,'F','0','0','workflow:leave:add','#',103,1,'2026-01-23 15:41:41',NULL,NULL,''),(11641,'请假申请修改',11638,3,'#','','',1,0,'F','0','0','workflow:leave:edit','#',103,1,'2026-01-23 15:41:42',NULL,NULL,''),(11642,'请假申请删除',11638,4,'#','','',1,0,'F','0','0','workflow:leave:remove','#',103,1,'2026-01-23 15:41:42',NULL,NULL,''),(11643,'请假申请导出',11638,5,'#','','',1,0,'F','0','0','workflow:leave:export','#',103,1,'2026-01-23 15:41:42',NULL,NULL,''),(11700,'流程设计',11616,5,'design/index','workflow/processDefinition/design','',1,1,'C','1','0','workflow:leave:edit','#',103,1,'2026-01-23 15:41:36',NULL,NULL,'/workflow/processDefinition'),(11701,'请假申请',11616,6,'leaveEdit/index','workflow/leave/leaveEdit','',1,1,'C','1','0','workflow:leave:edit','#',103,1,'2026-01-23 15:41:36',NULL,NULL,''),(11801,'流程表达式',11616,2,'spel','workflow/spel/index','',1,0,'C','0','0','workflow:spel:list','input',103,1,'2026-01-23 15:41:34',1,'2026-01-23 15:41:34','流程达式定义菜单'),(11802,'流程达式定义查询',11801,1,'#','',NULL,1,0,'F','0','0','workflow:spel:query','#',103,1,'2026-01-23 15:41:39',NULL,NULL,''),(11803,'流程达式定义新增',11801,2,'#','',NULL,1,0,'F','0','0','workflow:spel:add','#',103,1,'2026-01-23 15:41:39',NULL,NULL,''),(11804,'流程达式定义修改',11801,3,'#','',NULL,1,0,'F','0','0','workflow:spel:edit','#',103,1,'2026-01-23 15:41:39',NULL,NULL,''),(11805,'流程达式定义删除',11801,4,'#','',NULL,1,0,'F','0','0','workflow:spel:remove','#',103,1,'2026-01-23 15:41:40',NULL,NULL,''),(11806,'流程达式定义导出',11801,5,'#','',NULL,1,0,'F','0','0','workflow:spel:export','#',103,1,'2026-01-23 15:41:40',NULL,NULL,'');
/*!40000 ALTER TABLE `sys_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_notice`
--

DROP TABLE IF EXISTS `sys_notice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notice` (
  `notice_id` bigint(20) NOT NULL COMMENT '公告ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `notice_title` varchar(50) NOT NULL COMMENT '公告标题',
  `notice_type` char(1) NOT NULL COMMENT '公告类型（1通知 2公告）',
  `notice_content` longblob COMMENT '公告内容',
  `status` char(1) DEFAULT '0' COMMENT '公告状态（0正常 1关闭）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`notice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知公告表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_notice`
--

LOCK TABLES `sys_notice` WRITE;
/*!40000 ALTER TABLE `sys_notice` DISABLE KEYS */;
INSERT INTO `sys_notice` VALUES (1,'000000','温馨提醒：2018-07-01 新版本发布啦','2',_binary '新版本内容','0',103,1,'2026-01-23 15:32:11',NULL,NULL,'管理员'),(2,'000000','维护通知：2018-07-01 系统凌晨维护','1',_binary '维护内容','0',103,1,'2026-01-23 15:32:12',NULL,NULL,'管理员');
/*!40000 ALTER TABLE `sys_notice` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_oper_log`
--

DROP TABLE IF EXISTS `sys_oper_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_oper_log` (
  `oper_id` bigint(20) NOT NULL COMMENT '日志主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `title` varchar(50) DEFAULT '' COMMENT '模块标题',
  `business_type` int(2) DEFAULT '0' COMMENT '业务类型（0其它 1新增 2修改 3删除）',
  `method` varchar(100) DEFAULT '' COMMENT '方法名称',
  `request_method` varchar(10) DEFAULT '' COMMENT '请求方式',
  `operator_type` int(1) DEFAULT '0' COMMENT '操作类别（0其它 1后台用户 2手机端用户）',
  `oper_name` varchar(50) DEFAULT '' COMMENT '操作人员',
  `dept_name` varchar(50) DEFAULT '' COMMENT '部门名称',
  `oper_url` varchar(255) DEFAULT '' COMMENT '请求URL',
  `oper_ip` varchar(128) DEFAULT '' COMMENT '主机地址',
  `oper_location` varchar(255) DEFAULT '' COMMENT '操作地点',
  `oper_param` varchar(4000) DEFAULT '' COMMENT '请求参数',
  `json_result` varchar(4000) DEFAULT '' COMMENT '返回参数',
  `status` int(1) DEFAULT '0' COMMENT '操作状态（0正常 1异常）',
  `error_msg` varchar(4000) DEFAULT '' COMMENT '错误消息',
  `oper_time` datetime DEFAULT NULL COMMENT '操作时间',
  `cost_time` bigint(20) DEFAULT '0' COMMENT '消耗时间',
  PRIMARY KEY (`oper_id`),
  KEY `idx_sys_oper_log_bt` (`business_type`),
  KEY `idx_sys_oper_log_s` (`status`),
  KEY `idx_sys_oper_log_ot` (`oper_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_oper_log`
--

LOCK TABLES `sys_oper_log` WRITE;
/*!40000 ALTER TABLE `sys_oper_log` DISABLE KEYS */;
INSERT INTO `sys_oper_log` VALUES (2014615195765063681,'000000','代码生成',6,'org.dromara.generator.controller.GenController.importTableSave()','POST',1,'admin','研发部门','/tool/gen/importTable','127.0.0.1','内网IP','{\"tables\":\"test_leave,test_tree,test_demo,sys_client,sys_oss,sys_oss_config,sys_notice,sys_logininfor,sys_config,sys_dict_data\",\"dataName\":\"master\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-01-23 16:24:27',2472),(2014615316787511297,'000000','代码生成',6,'org.dromara.generator.controller.GenController.importTableSave()','POST',1,'admin','研发部门','/tool/gen/importTable','127.0.0.1','内网IP','{\"tables\":\"sys_dept,sys_tenant_package,sys_tenant,sys_social\",\"dataName\":\"master\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-01-23 16:24:56',933),(2014623270806896641,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.add()','POST',1,'admin','研发部门','/workflow/definition','127.0.0.1','内网IP','{\"id\":\"2014623270609764354\",\"createTime\":\"2026-01-23 16:56:32\",\"updateTime\":\"2026-01-23 16:56:32\",\"createBy\":\"1\",\"updateBy\":\"1\",\"tenantId\":null,\"delFlag\":null,\"flowCode\":\"1\",\"flowName\":\"事假\",\"modelValue\":\"CLASSICS\",\"category\":\"103\",\"version\":\"1\",\"isPublish\":null,\"formCustom\":\"N\",\"formPath\":\"\",\"activityStatus\":null,\"listenerType\":null,\"listenerPath\":null,\"ext\":\"{\\\"autoPass\\\":false}\",\"nodeList\":[],\"userList\":[]}','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-01-23 16:56:32',53),(2014625873162813442,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.copy()','POST',1,'admin','研发部门','/workflow/definition/copy/2014623270609764354','127.0.0.1','内网IP','\"2014623270609764354\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-01-23 17:06:53',149),(2014626001596596226,'000000','流程定义',3,'org.dromara.workflow.controller.FlwDefinitionController.remove()','DELETE',1,'admin','研发部门','/workflow/definition/2014623270609764354','127.0.0.1','内网IP','[]','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-01-23 17:07:23',82),(2014626111470583809,'000000','流程定义',3,'org.dromara.workflow.controller.FlwDefinitionController.remove()','DELETE',1,'admin','研发部门','/workflow/definition/2014625872709828609','127.0.0.1','内网IP','[]','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-01-23 17:07:50',82),(2014626187987271682,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.add()','POST',1,'admin','研发部门','/workflow/definition','127.0.0.1','内网IP','{\"id\":\"2014626187924357121\",\"createTime\":\"2026-01-23 17:08:07\",\"updateTime\":\"2026-01-23 17:08:07\",\"createBy\":\"1\",\"updateBy\":\"1\",\"tenantId\":null,\"delFlag\":null,\"flowCode\":\"1\",\"flowName\":\"事假\",\"modelValue\":\"CLASSICS\",\"category\":\"103\",\"version\":\"1\",\"isPublish\":null,\"formCustom\":\"N\",\"formPath\":\"\",\"activityStatus\":null,\"listenerType\":null,\"listenerPath\":null,\"ext\":\"{\\\"autoPass\\\":false}\",\"nodeList\":[],\"userList\":[]}','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-01-23 17:08:08',29),(2015705700322205698,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.add()','POST',1,'admin','研发部门','/workflow/definition','127.0.0.1','内网IP','{\"id\":\"2015705700192182274\",\"createTime\":\"2026-01-26 16:37:43\",\"updateTime\":\"2026-01-26 16:37:43\",\"createBy\":\"1\",\"updateBy\":\"1\",\"tenantId\":null,\"delFlag\":null,\"flowCode\":\"1\",\"flowName\":\"出差\",\"modelValue\":\"CLASSICS\",\"category\":\"104\",\"version\":\"2\",\"isPublish\":null,\"formCustom\":\"N\",\"formPath\":\"\",\"activityStatus\":null,\"listenerType\":null,\"listenerPath\":null,\"ext\":\"{\\\"autoPass\\\":false}\",\"nodeList\":[],\"userList\":[]}','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-01-26 16:37:44',48),(2015711023640567809,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.add()','POST',1,'admin','研发部门','/workflow/definition','127.0.0.1','内网IP','{\"id\":\"2015711023510544386\",\"createTime\":\"2026-01-26 16:58:52\",\"updateTime\":\"2026-01-26 16:58:52\",\"createBy\":\"1\",\"updateBy\":\"1\",\"tenantId\":null,\"delFlag\":null,\"flowCode\":\"2\",\"flowName\":\"加班\",\"modelValue\":\"CLASSICS\",\"category\":\"105\",\"version\":\"1\",\"isPublish\":null,\"formCustom\":\"N\",\"formPath\":\"\",\"activityStatus\":null,\"listenerType\":null,\"listenerPath\":null,\"ext\":\"{\\\"autoPass\\\":false}\",\"nodeList\":[],\"userList\":[]}','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-01-26 16:58:53',28),(2033463022121345026,'000000','请假',1,'org.dromara.workflow.controller.TestLeaveController.add()','POST',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033463021865492482\",\"flowCode\":null,\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-20\",\"leaveDays\":5,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":null}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033463021865492482\",\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-20 23:59:59\",\"leaveDays\":5,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 16:38:59',59),(2033463022897291265,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033463021865492482\",\"flowCode\":\"leave1\",\"handler\":null,\"variables\":{\"leaveDays\":5,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033463021865492482\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773650338977\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave1】未发布，请先在流程设计器中发布流程定义','2026-03-16 16:38:59',143),(2033463038684651522,'000000','请假',2,'org.dromara.workflow.controller.TestLeaveController.edit()','PUT',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033463021865492482\",\"flowCode\":null,\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-20\",\"leaveDays\":5,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":\"draft\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033463021865492482\",\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-20 23:59:59\",\"leaveDays\":5,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 16:39:03',27),(2033463039016001538,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033463021865492482\",\"flowCode\":\"leave1\",\"handler\":null,\"variables\":{\"leaveDays\":5,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033463021865492482\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773650338977\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave1】未发布，请先在流程设计器中发布流程定义','2026-03-16 16:39:03',47),(2033463102735867906,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.publish()','PUT',1,'admin','研发部门','/workflow/definition/publish/2014626187924357121','127.0.0.1','内网IP','\"2014626187924357121\"','',1,'节点【员工对应部门审批,人力部门审批】未配置办理人!','2026-03-16 16:39:18',77),(2033463127364820994,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.publish()','PUT',1,'admin','研发部门','/workflow/definition/publish/2014626187924357121','127.0.0.1','内网IP','\"2014626187924357121\"','',1,'节点【员工对应部门审批,人力部门审批】未配置办理人!','2026-03-16 16:39:24',53),(2033463340020228098,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.publish()','PUT',1,'admin','研发部门','/workflow/definition/publish/2014626187924357121','127.0.0.1','内网IP','\"2014626187924357121\"','',1,'节点【员工对应部门审批,人力部门审批】未配置办理人!','2026-03-16 16:40:15',55),(2033463668874633218,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.publish()','PUT',1,'admin','研发部门','/workflow/definition/publish/2014626187924357121','127.0.0.1','内网IP','\"2014626187924357121\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-03-16 16:41:33',84),(2033463735014612993,'000000','请假',2,'org.dromara.workflow.controller.TestLeaveController.edit()','PUT',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033463021865492482\",\"flowCode\":null,\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-20\",\"leaveDays\":5,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":\"draft\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033463021865492482\",\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-20 23:59:59\",\"leaveDays\":5,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 16:41:49',21),(2033463736591671297,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033463021865492482\",\"flowCode\":\"leave1\",\"handler\":null,\"variables\":{\"leaveDays\":5,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033463021865492482\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773650338977\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave1】未发布，请先在流程设计器中发布流程定义','2026-03-16 16:41:49',38),(2033463767910539265,'000000','请假',2,'org.dromara.workflow.controller.TestLeaveController.edit()','PUT',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033463021865492482\",\"flowCode\":null,\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-20\",\"leaveDays\":5,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":\"draft\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033463021865492482\",\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-20 23:59:59\",\"leaveDays\":5,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 16:41:57',25),(2033464516937736193,'000000','请假',2,'org.dromara.workflow.controller.TestLeaveController.edit()','PUT',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033463021865492482\",\"flowCode\":null,\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-20\",\"leaveDays\":5,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":\"draft\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033463021865492482\",\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-20 23:59:59\",\"leaveDays\":5,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 16:44:55',19),(2033464518560931841,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033463021865492482\",\"flowCode\":\"leave1\",\"handler\":null,\"variables\":{\"leaveDays\":5,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033463021865492482\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773650338977\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave1】未发布，请先在流程设计器中发布流程定义','2026-03-16 16:44:56',41),(2033464640564846594,'000000','请假',1,'org.dromara.workflow.controller.TestLeaveController.add()','POST',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033464640430628866\",\"flowCode\":null,\"applyCode\":\"1773650724883\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-17\",\"leaveDays\":2,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":null}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033464640430628866\",\"applyCode\":\"1773650724883\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-17 23:59:59\",\"leaveDays\":2,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 16:45:25',38),(2033464642183847938,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033464640430628866\",\"flowCode\":\"leave1\",\"handler\":null,\"variables\":{\"leaveDays\":2,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033464640430628866\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773650724883\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave1】未发布，请先在流程设计器中发布流程定义','2026-03-16 16:45:25',49),(2033464677705408513,'000000','请假',3,'org.dromara.workflow.controller.TestLeaveController.remove()','DELETE',1,'admin','研发部门','/workflow/leave/2033464640430628866','127.0.0.1','内网IP','[\"2033464640430628866\"]','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-03-16 16:45:34',45),(2033468895837249538,'000000','请假',2,'org.dromara.workflow.controller.TestLeaveController.edit()','PUT',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033463021865492482\",\"flowCode\":null,\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16\",\"endDate\":\"2026-03-20\",\"leaveDays\":5,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":\"draft\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033463021865492482\",\"applyCode\":\"1773650338977\",\"leaveType\":\"1\",\"startDate\":\"2026-03-16 00:00:00\",\"endDate\":\"2026-03-20 23:59:59\",\"leaveDays\":5,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-16 17:02:19',18),(2033468897443667970,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033463021865492482\",\"flowCode\":\"leave1\",\"handler\":null,\"variables\":{\"leaveDays\":5,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033463021865492482\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773650338977\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave1】未发布，请先在流程设计器中发布流程定义','2026-03-16 17:02:20',47),(2033469100552839169,'000000','流程定义',3,'org.dromara.workflow.controller.FlwDefinitionController.remove()','DELETE',1,'admin','研发部门','/workflow/definition/2015705700192182274','127.0.0.1','内网IP','[]','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-03-16 17:03:08',92),(2033715078660816898,'000000','请假',1,'org.dromara.workflow.controller.TestLeaveController.add()','POST',1,'admin','研发部门','/workflow/leave','127.0.0.1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":\"2033715078518210562\",\"flowCode\":null,\"applyCode\":\"1773710433969\",\"leaveType\":\"1\",\"startDate\":\"2026-03-18\",\"endDate\":\"2026-03-21\",\"leaveDays\":4,\"startLeaveDays\":null,\"endLeaveDays\":null,\"remark\":null,\"status\":null}','{\"code\":200,\"msg\":\"操作成功\",\"data\":{\"id\":\"2033715078518210562\",\"applyCode\":\"1773710433969\",\"leaveType\":\"1\",\"startDate\":\"2026-03-18 00:00:00\",\"endDate\":\"2026-03-21 23:59:59\",\"leaveDays\":4,\"remark\":null,\"status\":\"draft\"}}',0,'','2026-03-17 09:20:34',35),(2033715080405647362,'000000','任务管理',1,'org.dromara.workflow.controller.FlwTaskController.startWorkFlow()','POST',1,'admin','研发部门','/workflow/task/startWorkFlow','127.0.0.1','内网IP','{\"businessId\":\"2033715078518210562\",\"flowCode\":\"leave2\",\"handler\":null,\"variables\":{\"leaveDays\":4,\"userList\":[\"1\",\"3\",\"4\"],\"initiator\":\"1\",\"initiatorDeptId\":103,\"businessId\":\"2033715078518210562\"},\"bizExt\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"instanceId\":null,\"businessId\":null,\"businessCode\":\"1773710433969\",\"businessTitle\":\"请假申请\",\"delFlag\":null}}','',1,'流程【leave2】未发布，请先在流程设计器中发布流程定义','2026-03-17 09:20:34',80),(2033715508727971841,'000000','流程定义',1,'org.dromara.workflow.controller.FlwDefinitionController.add()','POST',1,'admin','研发部门','/workflow/definition','127.0.0.1','内网IP','{\"id\":\"2033715508539228161\",\"createTime\":\"2026-03-17 09:22:16\",\"updateTime\":\"2026-03-17 09:22:16\",\"createBy\":\"1\",\"updateBy\":\"1\",\"tenantId\":null,\"delFlag\":null,\"flowCode\":\"leave1\",\"flowName\":\"年休假\",\"modelValue\":\"CLASSICS\",\"category\":\"101\",\"version\":\"1\",\"isPublish\":null,\"formCustom\":\"N\",\"formPath\":\"\",\"activityStatus\":null,\"listenerType\":null,\"listenerPath\":null,\"ext\":\"{\\\"autoPass\\\":true}\",\"nodeList\":[],\"userList\":[]}','{\"code\":200,\"msg\":\"操作成功\",\"data\":true}',0,'','2026-03-17 09:22:17',64);
/*!40000 ALTER TABLE `sys_oper_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_oss`
--

DROP TABLE IF EXISTS `sys_oss`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_oss` (
  `oss_id` bigint(20) NOT NULL COMMENT '对象存储主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `file_name` varchar(255) NOT NULL DEFAULT '' COMMENT '文件名',
  `original_name` varchar(255) NOT NULL DEFAULT '' COMMENT '原名',
  `file_suffix` varchar(10) NOT NULL DEFAULT '' COMMENT '文件后缀名',
  `url` varchar(500) NOT NULL COMMENT 'URL地址',
  `ext1` text COMMENT '扩展字段',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '上传人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `service` varchar(20) NOT NULL DEFAULT 'minio' COMMENT '服务商',
  PRIMARY KEY (`oss_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OSS对象存储表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_oss`
--

LOCK TABLES `sys_oss` WRITE;
/*!40000 ALTER TABLE `sys_oss` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_oss` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_oss_config`
--

DROP TABLE IF EXISTS `sys_oss_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_oss_config` (
  `oss_config_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `config_key` varchar(20) NOT NULL DEFAULT '' COMMENT '配置key',
  `access_key` varchar(255) DEFAULT '' COMMENT 'accessKey',
  `secret_key` varchar(255) DEFAULT '' COMMENT '秘钥',
  `bucket_name` varchar(255) DEFAULT '' COMMENT '桶名称',
  `prefix` varchar(255) DEFAULT '' COMMENT '前缀',
  `endpoint` varchar(255) DEFAULT '' COMMENT '访问站点',
  `domain` varchar(255) DEFAULT '' COMMENT '自定义域名',
  `is_https` char(1) DEFAULT 'N' COMMENT '是否https（Y=是,N=否）',
  `region` varchar(255) DEFAULT '' COMMENT '域',
  `access_policy` char(1) NOT NULL DEFAULT '1' COMMENT '桶权限类型(0=private 1=public 2=custom)',
  `status` char(1) DEFAULT '1' COMMENT '是否默认（0=是,1=否）',
  `ext1` varchar(255) DEFAULT '' COMMENT '扩展字段',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`oss_config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对象存储配置表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_oss_config`
--

LOCK TABLES `sys_oss_config` WRITE;
/*!40000 ALTER TABLE `sys_oss_config` DISABLE KEYS */;
INSERT INTO `sys_oss_config` VALUES (1,'000000','minio','M1nt031019','M1nt031019','rpm','','127.0.0.1:9000','','N','','1','0','',103,1,'2026-01-23 15:32:13',1,'2026-01-23 15:32:13',NULL),(2,'000000','qiniu','XXXXXXXXXXXXXXX','XXXXXXXXXXXXXXX','ruoyi','','s3-cn-north-1.qiniucs.com','','N','','1','1','',103,1,'2026-01-23 15:32:14',1,'2026-01-23 15:32:14',NULL),(3,'000000','aliyun','XXXXXXXXXXXXXXX','XXXXXXXXXXXXXXX','ruoyi','','oss-cn-beijing.aliyuncs.com','','N','','1','1','',103,1,'2026-01-23 15:32:14',1,'2026-01-23 15:32:14',NULL),(4,'000000','qcloud','XXXXXXXXXXXXXXX','XXXXXXXXXXXXXXX','ruoyi-1240000000','','cos.ap-beijing.myqcloud.com','','N','ap-beijing','1','1','',103,1,'2026-01-23 15:32:14',1,'2026-01-23 15:32:14',NULL),(5,'000000','image','M1nt031019','M1nt031019','rpm','image','127.0.0.1:9000','','N','','1','1','',103,1,'2026-01-23 15:32:15',1,'2026-01-23 15:32:15',NULL);
/*!40000 ALTER TABLE `sys_oss_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_post`
--

DROP TABLE IF EXISTS `sys_post`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_post` (
  `post_id` bigint(20) NOT NULL COMMENT '岗位ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `dept_id` bigint(20) NOT NULL COMMENT '部门id',
  `post_code` varchar(64) NOT NULL COMMENT '岗位编码',
  `post_category` varchar(100) DEFAULT NULL COMMENT '岗位类别编码',
  `post_name` varchar(50) NOT NULL COMMENT '岗位名称',
  `post_sort` int(4) NOT NULL COMMENT '显示顺序',
  `status` char(1) NOT NULL COMMENT '状态（0正常 1停用）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_post`
--

LOCK TABLES `sys_post` WRITE;
/*!40000 ALTER TABLE `sys_post` DISABLE KEYS */;
INSERT INTO `sys_post` VALUES (1,'000000',103,'ceo',NULL,'董事长',1,'0',103,1,'2026-01-23 15:30:27',NULL,NULL,''),(2,'000000',100,'se',NULL,'项目经理',2,'0',103,1,'2026-01-23 15:30:28',NULL,NULL,''),(3,'000000',100,'hr',NULL,'人力资源',3,'0',103,1,'2026-01-23 15:30:28',NULL,NULL,''),(4,'000000',100,'user',NULL,'普通员工',4,'0',103,1,'2026-01-23 15:30:28',NULL,NULL,'');
/*!40000 ALTER TABLE `sys_post` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `role_name` varchar(30) NOT NULL COMMENT '角色名称',
  `role_key` varchar(100) NOT NULL COMMENT '角色权限字符串',
  `role_sort` int(4) NOT NULL COMMENT '显示顺序',
  `data_scope` char(1) DEFAULT '1' COMMENT '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限 6：部门及以下或本人数据权限）',
  `menu_check_strictly` tinyint(1) DEFAULT '1' COMMENT '菜单树选择项是否关联显示',
  `dept_check_strictly` tinyint(1) DEFAULT '1' COMMENT '部门树选择项是否关联显示',
  `status` char(1) NOT NULL COMMENT '角色状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` VALUES (1,'000000','超级管理员','superadmin',1,'1',1,1,'0','0',103,1,'2026-01-23 15:30:29',NULL,NULL,'超级管理员'),(3,'000000','本部门及以下','test1',3,'4',1,1,'0','0',103,1,'2026-01-23 15:30:30',NULL,NULL,''),(4,'000000','仅本人','test2',4,'5',1,1,'0','0',103,1,'2026-01-23 15:30:30',NULL,NULL,'');
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_dept`
--

DROP TABLE IF EXISTS `sys_role_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_dept` (
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `dept_id` bigint(20) NOT NULL COMMENT '部门ID',
  PRIMARY KEY (`role_id`,`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色和部门关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_dept`
--

LOCK TABLES `sys_role_dept` WRITE;
/*!40000 ALTER TABLE `sys_role_dept` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_role_dept` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_menu`
--

DROP TABLE IF EXISTS `sys_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `menu_id` bigint(20) NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色和菜单关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_menu`
--

LOCK TABLES `sys_role_menu` WRITE;
/*!40000 ALTER TABLE `sys_role_menu` DISABLE KEYS */;
INSERT INTO `sys_role_menu` VALUES (3,1),(3,5),(3,100),(3,101),(3,102),(3,103),(3,104),(3,105),(3,106),(3,107),(3,108),(3,118),(3,123),(3,130),(3,131),(3,132),(3,133),(3,500),(3,501),(3,1001),(3,1002),(3,1003),(3,1004),(3,1005),(3,1006),(3,1007),(3,1008),(3,1009),(3,1010),(3,1011),(3,1012),(3,1013),(3,1014),(3,1015),(3,1016),(3,1017),(3,1018),(3,1019),(3,1020),(3,1021),(3,1022),(3,1023),(3,1024),(3,1025),(3,1026),(3,1027),(3,1028),(3,1029),(3,1030),(3,1031),(3,1032),(3,1033),(3,1034),(3,1035),(3,1036),(3,1037),(3,1038),(3,1039),(3,1040),(3,1041),(3,1042),(3,1043),(3,1044),(3,1045),(3,1050),(3,1061),(3,1062),(3,1063),(3,1064),(3,1065),(3,1500),(3,1501),(3,1502),(3,1503),(3,1504),(3,1505),(3,1506),(3,1507),(3,1508),(3,1509),(3,1510),(3,1511),(3,1600),(3,1601),(3,1602),(3,1603),(3,1620),(3,1621),(3,1622),(3,1623),(3,11616),(3,11618),(3,11619),(3,11622),(3,11623),(3,11629),(3,11632),(3,11633),(3,11638),(3,11639),(3,11640),(3,11641),(3,11642),(3,11643),(3,11701),(4,5),(4,1500),(4,1501),(4,1502),(4,1503),(4,1504),(4,1505),(4,1506),(4,1507),(4,1508),(4,1509),(4,1510),(4,1511);
/*!40000 ALTER TABLE `sys_role_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_social`
--

DROP TABLE IF EXISTS `sys_social`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_social` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户id',
  `auth_id` varchar(255) NOT NULL COMMENT '平台+平台唯一id',
  `source` varchar(255) NOT NULL COMMENT '用户来源',
  `open_id` varchar(255) DEFAULT NULL COMMENT '平台编号唯一id',
  `user_name` varchar(30) NOT NULL COMMENT '登录账号',
  `nick_name` varchar(30) DEFAULT '' COMMENT '用户昵称',
  `email` varchar(255) DEFAULT '' COMMENT '用户邮箱',
  `avatar` varchar(500) DEFAULT '' COMMENT '头像地址',
  `access_token` varchar(2000) NOT NULL COMMENT '用户的授权令牌',
  `expire_in` int(11) DEFAULT NULL COMMENT '用户的授权令牌的有效期，部分平台可能没有',
  `refresh_token` varchar(255) DEFAULT NULL COMMENT '刷新令牌，部分平台可能没有',
  `access_code` varchar(2000) DEFAULT NULL COMMENT '平台的授权信息，部分平台可能没有',
  `union_id` varchar(255) DEFAULT NULL COMMENT '用户的 unionid',
  `scope` varchar(255) DEFAULT NULL COMMENT '授予的权限，部分平台可能没有',
  `token_type` varchar(255) DEFAULT NULL COMMENT '个别平台的授权信息，部分平台可能没有',
  `id_token` varchar(2000) DEFAULT NULL COMMENT 'id token，部分平台可能没有',
  `mac_algorithm` varchar(255) DEFAULT NULL COMMENT '小米平台用户的附带属性，部分平台可能没有',
  `mac_key` varchar(255) DEFAULT NULL COMMENT '小米平台用户的附带属性，部分平台可能没有',
  `code` varchar(255) DEFAULT NULL COMMENT '用户的授权code，部分平台可能没有',
  `oauth_token` varchar(255) DEFAULT NULL COMMENT 'Twitter平台用户的附带属性，部分平台可能没有',
  `oauth_token_secret` varchar(255) DEFAULT NULL COMMENT 'Twitter平台用户的附带属性，部分平台可能没有',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社会化关系表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_social`
--

LOCK TABLES `sys_social` WRITE;
/*!40000 ALTER TABLE `sys_social` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_social` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_tenant`
--

DROP TABLE IF EXISTS `sys_tenant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_tenant` (
  `id` bigint(20) NOT NULL COMMENT 'id',
  `tenant_id` varchar(20) NOT NULL COMMENT '租户编号',
  `contact_user_name` varchar(20) DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `company_name` varchar(30) DEFAULT NULL COMMENT '企业名称',
  `license_number` varchar(30) DEFAULT NULL COMMENT '统一社会信用代码',
  `address` varchar(200) DEFAULT NULL COMMENT '地址',
  `intro` varchar(200) DEFAULT NULL COMMENT '企业简介',
  `domain` varchar(200) DEFAULT NULL COMMENT '域名',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `package_id` bigint(20) DEFAULT NULL COMMENT '租户套餐编号',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `account_count` int(11) DEFAULT '-1' COMMENT '用户数量（-1不限制）',
  `status` char(1) DEFAULT '0' COMMENT '租户状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_tenant`
--

LOCK TABLES `sys_tenant` WRITE;
/*!40000 ALTER TABLE `sys_tenant` DISABLE KEYS */;
INSERT INTO `sys_tenant` VALUES (1,'000000','管理组','15888888888','XXX有限公司',NULL,NULL,'多租户通用后台管理管理系统',NULL,NULL,NULL,NULL,-1,'0','0',103,1,'2026-01-23 15:30:20',NULL,NULL);
/*!40000 ALTER TABLE `sys_tenant` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_tenant_package`
--

DROP TABLE IF EXISTS `sys_tenant_package`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_tenant_package` (
  `package_id` bigint(20) NOT NULL COMMENT '租户套餐id',
  `package_name` varchar(20) DEFAULT NULL COMMENT '套餐名称',
  `menu_ids` varchar(3000) DEFAULT NULL COMMENT '关联菜单id',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `menu_check_strictly` tinyint(1) DEFAULT '1' COMMENT '菜单树选择项是否关联显示',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`package_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户套餐表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_tenant_package`
--

LOCK TABLES `sys_tenant_package` WRITE;
/*!40000 ALTER TABLE `sys_tenant_package` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_tenant_package` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '部门ID',
  `user_name` varchar(30) NOT NULL COMMENT '用户账号',
  `nick_name` varchar(30) NOT NULL COMMENT '用户昵称',
  `user_type` varchar(10) DEFAULT 'sys_user' COMMENT '用户类型（sys_user系统用户）',
  `email` varchar(50) DEFAULT '' COMMENT '用户邮箱',
  `phonenumber` varchar(11) DEFAULT '' COMMENT '手机号码',
  `sex` char(1) DEFAULT '0' COMMENT '用户性别（0男 1女 2未知）',
  `avatar` bigint(20) DEFAULT NULL COMMENT '头像地址',
  `password` varchar(100) DEFAULT '' COMMENT '密码',
  `status` char(1) DEFAULT '0' COMMENT '账号状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `login_ip` varchar(128) DEFAULT '' COMMENT '最后登录IP',
  `login_date` datetime DEFAULT NULL COMMENT '最后登录时间',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'000000',103,'admin','疯狂的狮子Li','sys_user','crazyLionLi@163.com','15888888888','1',NULL,'$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2','0','0','127.0.0.1','2026-03-17 16:16:40',103,1,'2026-01-23 15:30:25',-1,'2026-03-17 16:16:40','管理员'),(3,'000000',108,'test','本部门及以下 密码666666','sys_user','','','0',NULL,'$2a$10$b8yUzN0C71sbz.PhNOCgJe.Tu1yWC3RNrTyjSQ8p1W0.aaUXUJ.Ne','0','0','127.0.0.1','2026-01-23 15:30:25',103,1,'2026-01-23 15:30:25',3,'2026-01-23 15:30:25',NULL),(4,'000000',102,'test1','仅本人 密码666666','sys_user','','','0',NULL,'$2a$10$b8yUzN0C71sbz.PhNOCgJe.Tu1yWC3RNrTyjSQ8p1W0.aaUXUJ.Ne','0','0','127.0.0.1','2026-01-23 15:30:26',103,1,'2026-01-23 15:30:26',4,'2026-01-23 15:30:26',NULL);
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_post`
--

DROP TABLE IF EXISTS `sys_user_post`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_post` (
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `post_id` bigint(20) NOT NULL COMMENT '岗位ID',
  PRIMARY KEY (`user_id`,`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户与岗位关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_post`
--

LOCK TABLES `sys_user_post` WRITE;
/*!40000 ALTER TABLE `sys_user_post` DISABLE KEYS */;
INSERT INTO `sys_user_post` VALUES (1,1);
/*!40000 ALTER TABLE `sys_user_post` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`user_id`,`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户和角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_role`
--

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` VALUES (1,1),(3,3),(4,4);
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `test_demo`
--

DROP TABLE IF EXISTS `test_demo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `test_demo` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '部门id',
  `user_id` bigint(20) DEFAULT NULL COMMENT '用户id',
  `order_num` int(11) DEFAULT '0' COMMENT '排序号',
  `test_key` varchar(255) DEFAULT NULL COMMENT 'key键',
  `value` varchar(255) DEFAULT NULL COMMENT '值',
  `version` int(11) DEFAULT '0' COMMENT '版本',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `del_flag` int(11) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测试单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `test_demo`
--

LOCK TABLES `test_demo` WRITE;
/*!40000 ALTER TABLE `test_demo` DISABLE KEYS */;
INSERT INTO `test_demo` VALUES (1,'000000',102,4,1,'测试数据权限','测试',0,103,'2026-01-23 15:32:18',1,NULL,NULL,0),(2,'000000',102,3,2,'子节点1','111',0,103,'2026-01-23 15:32:18',1,NULL,NULL,0),(3,'000000',102,3,3,'子节点2','222',0,103,'2026-01-23 15:32:19',1,NULL,NULL,0),(4,'000000',108,4,4,'测试数据','demo',0,103,'2026-01-23 15:32:19',1,NULL,NULL,0),(5,'000000',108,3,13,'子节点11','1111',0,103,'2026-01-23 15:32:19',1,NULL,NULL,0),(6,'000000',108,3,12,'子节点22','2222',0,103,'2026-01-23 15:32:19',1,NULL,NULL,0),(7,'000000',108,3,11,'子节点33','3333',0,103,'2026-01-23 15:32:20',1,NULL,NULL,0),(8,'000000',108,3,10,'子节点44','4444',0,103,'2026-01-23 15:32:20',1,NULL,NULL,0),(9,'000000',108,3,9,'子节点55','5555',0,103,'2026-01-23 15:32:21',1,NULL,NULL,0),(10,'000000',108,3,8,'子节点66','6666',0,103,'2026-01-23 15:32:21',1,NULL,NULL,0),(11,'000000',108,3,7,'子节点77','7777',0,103,'2026-01-23 15:32:22',1,NULL,NULL,0),(12,'000000',108,3,6,'子节点88','8888',0,103,'2026-01-23 15:32:22',1,NULL,NULL,0),(13,'000000',108,3,5,'子节点99','9999',0,103,'2026-01-23 15:32:23',1,NULL,NULL,0);
/*!40000 ALTER TABLE `test_demo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `test_leave`
--

DROP TABLE IF EXISTS `test_leave`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `test_leave` (
  `id` bigint(20) NOT NULL COMMENT 'id',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `apply_code` varchar(50) NOT NULL COMMENT '申请编号',
  `leave_type` varchar(255) NOT NULL COMMENT '请假类型',
  `start_date` datetime NOT NULL COMMENT '开始时间',
  `end_date` datetime NOT NULL COMMENT '结束时间',
  `leave_days` int(10) NOT NULL COMMENT '请假天数',
  `remark` varchar(255) DEFAULT NULL COMMENT '请假原因',
  `status` varchar(255) DEFAULT NULL COMMENT '状态',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `test_leave`
--

LOCK TABLES `test_leave` WRITE;
/*!40000 ALTER TABLE `test_leave` DISABLE KEYS */;
INSERT INTO `test_leave` VALUES (2033463021865492482,'000000','1773650338977','1','2026-03-16 00:00:00','2026-03-20 23:59:59',5,NULL,'draft',103,1,'2026-03-16 16:38:59',1,'2026-03-16 17:02:19'),(2033715078518210562,'000000','1773710433969','1','2026-03-18 00:00:00','2026-03-21 23:59:59',4,NULL,'draft',103,1,'2026-03-17 09:20:34',1,'2026-03-17 09:20:34');
/*!40000 ALTER TABLE `test_leave` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `test_tree`
--

DROP TABLE IF EXISTS `test_tree`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `test_tree` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `parent_id` bigint(20) DEFAULT '0' COMMENT '父id',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '部门id',
  `user_id` bigint(20) DEFAULT NULL COMMENT '用户id',
  `tree_name` varchar(255) DEFAULT NULL COMMENT '值',
  `version` int(11) DEFAULT '0' COMMENT '版本',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `del_flag` int(11) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测试树表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `test_tree`
--

LOCK TABLES `test_tree` WRITE;
/*!40000 ALTER TABLE `test_tree` DISABLE KEYS */;
INSERT INTO `test_tree` VALUES (1,'000000',0,102,4,'测试数据权限',0,103,'2026-01-23 15:32:23',1,NULL,NULL,0),(2,'000000',1,102,3,'子节点1',0,103,'2026-01-23 15:32:23',1,NULL,NULL,0),(3,'000000',2,102,3,'子节点2',0,103,'2026-01-23 15:32:24',1,NULL,NULL,0),(4,'000000',0,108,4,'测试树1',0,103,'2026-01-23 15:32:24',1,NULL,NULL,0),(5,'000000',4,108,3,'子节点11',0,103,'2026-01-23 15:32:24',1,NULL,NULL,0),(6,'000000',4,108,3,'子节点22',0,103,'2026-01-23 15:32:25',1,NULL,NULL,0),(7,'000000',4,108,3,'子节点33',0,103,'2026-01-23 15:32:25',1,NULL,NULL,0),(8,'000000',5,108,3,'子节点44',0,103,'2026-01-23 15:32:25',1,NULL,NULL,0),(9,'000000',6,108,3,'子节点55',0,103,'2026-01-23 15:32:25',1,NULL,NULL,0),(10,'000000',7,108,3,'子节点66',0,103,'2026-01-23 15:32:26',1,NULL,NULL,0),(11,'000000',7,108,3,'子节点77',0,103,'2026-01-23 15:32:26',1,NULL,NULL,0),(12,'000000',10,108,3,'子节点88',0,103,'2026-01-23 15:32:26',1,NULL,NULL,0),(13,'000000',10,108,3,'子节点99',0,103,'2026-01-23 15:32:26',1,NULL,NULL,0);
/*!40000 ALTER TABLE `test_tree` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-03-24 10:58:54
