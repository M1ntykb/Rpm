-- MySQL dump 10.13  Distrib 8.0.35, for Win64 (x86_64)
--
-- Host: 172.16.17.102    Database: rpm_research_project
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
-- Current Database: `rpm_research_project`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `rpm_research_project` /*!40100 DEFAULT CHARACTER SET utf8mb4 */;

USE `rpm_research_project`;

--
-- Table structure for table `rpm_achievement`
--

DROP TABLE IF EXISTS `rpm_achievement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_achievement` (
  `achievement_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `achv_type` varchar(32) NOT NULL COMMENT '成果类型（PAPER/PATENT/SOFTWARE_COPYRIGHT/BOOK/AWARD/STANDARD/OTHER）',
  `achv_title` varchar(500) NOT NULL COMMENT '成果名称/题名',
  `achv_no` varchar(128) DEFAULT NULL COMMENT '登记号/专利号/论文DOI等',
  `achv_level` varchar(64) DEFAULT NULL COMMENT '级别（如 SCI分区、专利类型等，可对接字典）',
  `publish_org` varchar(200) DEFAULT NULL COMMENT '发表单位/授予单位',
  `publish_date` date DEFAULT NULL COMMENT '发表/授权/获奖日期',
  `authors` varchar(1000) DEFAULT NULL COMMENT '作者/完成人（文本或JSON）',
  `main_oss_id` bigint(20) DEFAULT NULL COMMENT '主附件 OSS ID（关联框架 OSS）',
  `extra_oss_ids` varchar(1000) DEFAULT NULL COMMENT '其他附件 OSS ID，逗号分隔',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`achievement_id`),
  KEY `idx_rpm_achv_project` (`project_id`),
  KEY `idx_rpm_achv_type` (`achv_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目成果表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_achievement`
--

LOCK TABLES `rpm_achievement` WRITE;
/*!40000 ALTER TABLE `rpm_achievement` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_achievement` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_apply_plan`
--

DROP TABLE IF EXISTS `rpm_apply_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_apply_plan` (
  `plan_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `plan_name` varchar(200) NOT NULL COMMENT '计划名称',
  `plan_year` int(4) NOT NULL COMMENT '计划年度',
  `plan_code` varchar(64) DEFAULT NULL COMMENT '计划编号（租户内唯一）',
  `project_category` char(1) NOT NULL COMMENT '适用项目类别（A/B/C）',
  `undertaking_dept_id` bigint(20) DEFAULT NULL COMMENT '限定申报部门（为空表示全租户）',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `apply_start_time` datetime NOT NULL COMMENT '申报开始时间',
  `apply_end_time` datetime NOT NULL COMMENT '申报截止时间',
  `plan_status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0草稿 1已发布 2已截止 3已停用）',
  `can_pre_apply` char(1) NOT NULL DEFAULT 'Y' COMMENT '是否允许预申报（Y/N）',
  `can_formal_apply` char(1) NOT NULL DEFAULT 'Y' COMMENT '是否允许正式申报（Y/N）',
  `annual_budget_limit` decimal(18,2) DEFAULT NULL COMMENT '年度总预算上限（元）',
  `single_budget_limit` decimal(18,2) DEFAULT NULL COMMENT '单项目预算上限（元）',
  `guide_content` text COMMENT '申报指南内容',
  `attachment_oss_ids` varchar(1000) DEFAULT NULL COMMENT '指南附件OSS ID，逗号分隔',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`plan_id`),
  UNIQUE KEY `uk_rpm_apply_plan_code` (`tenant_id`,`plan_code`),
  KEY `idx_rpm_apply_plan_year` (`tenant_id`,`plan_year`),
  KEY `idx_rpm_apply_plan_status` (`tenant_id`,`plan_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目申报计划表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_apply_plan`
--

LOCK TABLES `rpm_apply_plan` WRITE;
/*!40000 ALTER TABLE `rpm_apply_plan` DISABLE KEYS */;
INSERT INTO `rpm_apply_plan` VALUES (300001,'000000','2026年度A类内部项目申报',2026,'PLAN-2026-A','A',NULL,'2026-03-24 10:23:19','2026-03-23 10:23:19','2026-09-20 10:23:19','1','Y','Y',5000000.00,500000.00,'示例指南：请填写研究内容与考核指标。',NULL,'示例数据',103,1,'2026-03-24 10:23:19',NULL,NULL,'0');
/*!40000 ALTER TABLE `rpm_apply_plan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_apply_rule`
--

DROP TABLE IF EXISTS `rpm_apply_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_apply_rule` (
  `rule_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_category` char(1) NOT NULL COMMENT '项目类别（A/B/C）',
  `apply_stage` char(1) NOT NULL COMMENT '适用阶段（1预申报 2正式申报）',
  `rule_code` varchar(100) NOT NULL COMMENT '规则编码（租户内唯一）',
  `rule_name` varchar(200) NOT NULL COMMENT '规则名称',
  `field_code` varchar(100) NOT NULL COMMENT '字段编码（如 expected_target、total_budget_amount）',
  `check_type` varchar(32) NOT NULL COMMENT '校验类型（REQUIRED/MIN/MAX/RANGE/REGEX/ENUM）',
  `check_expr` varchar(1000) DEFAULT NULL COMMENT '校验表达式（如 >=1, <=1000000, ^[A-Z].*）',
  `error_message` varchar(500) NOT NULL COMMENT '不通过提示',
  `sort_order` int(4) DEFAULT '0' COMMENT '排序',
  `status` char(1) DEFAULT '0' COMMENT '状态（0启用 1停用）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`rule_id`),
  UNIQUE KEY `uk_rpm_apply_rule_code` (`tenant_id`,`rule_code`),
  KEY `idx_rpm_apply_rule_cat_stage` (`tenant_id`,`project_category`,`apply_stage`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研申报规则表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_apply_rule`
--

LOCK TABLES `rpm_apply_rule` WRITE;
/*!40000 ALTER TABLE `rpm_apply_rule` DISABLE KEYS */;
INSERT INTO `rpm_apply_rule` VALUES (310001,'000000','A','1','RULE-A-PRE-TARGET','预申报-预期目标必填','expected_target','REQUIRED',NULL,'请填写预期目标与考核指标',1,'0',NULL,103,1,'2026-03-24 10:23:19',NULL,NULL,'0'),(310002,'000000','A','1','RULE-A-PRE-BUDGET','预申报-预算区间','total_budget_amount','RANGE','10000,500000','预算总额需在 1 万至 50 万之间',2,'0',NULL,103,1,'2026-03-24 10:23:19',NULL,NULL,'0');
/*!40000 ALTER TABLE `rpm_apply_rule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_apply_validate_log`
--

DROP TABLE IF EXISTS `rpm_apply_validate_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_apply_validate_log` (
  `validate_log_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `apply_stage` char(1) NOT NULL COMMENT '校验阶段（1预申报 2正式申报）',
  `validate_time` datetime NOT NULL COMMENT '校验时间',
  `validate_result` char(1) NOT NULL COMMENT '结果（0通过 1失败）',
  `fail_count` int(11) NOT NULL DEFAULT '0' COMMENT '失败条数',
  `validate_detail` text COMMENT '校验详情JSON',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`validate_log_id`),
  KEY `idx_rpm_validate_project` (`project_id`),
  KEY `idx_rpm_validate_time` (`validate_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研申报校验日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_apply_validate_log`
--

LOCK TABLES `rpm_apply_validate_log` WRITE;
/*!40000 ALTER TABLE `rpm_apply_validate_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_apply_validate_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_budget_execution`
--

DROP TABLE IF EXISTS `rpm_budget_execution`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_budget_execution` (
  `execution_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `budget_item_id` bigint(20) DEFAULT NULL COMMENT '关联预算明细ID（可空：未分项时）',
  `amount` decimal(18,2) NOT NULL COMMENT '发生金额（元，支出为正）',
  `occur_date` date NOT NULL COMMENT '发生日期',
  `voucher_no` varchar(64) DEFAULT NULL COMMENT '凭证号/报账单号',
  `summary` varchar(500) DEFAULT NULL COMMENT '摘要说明',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`execution_id`),
  KEY `idx_rpm_exec_project` (`project_id`),
  KEY `idx_rpm_exec_item` (`budget_item_id`),
  KEY `idx_rpm_exec_date` (`occur_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研预算执行记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_budget_execution`
--

LOCK TABLES `rpm_budget_execution` WRITE;
/*!40000 ALTER TABLE `rpm_budget_execution` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_budget_execution` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_equipment`
--

DROP TABLE IF EXISTS `rpm_equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_equipment` (
  `equipment_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `equipment_code` varchar(64) NOT NULL COMMENT '设备资产编码（租户内唯一）',
  `equipment_name` varchar(200) NOT NULL COMMENT '设备名称',
  `model` varchar(200) DEFAULT NULL COMMENT '型号',
  `spec` varchar(500) DEFAULT NULL COMMENT '规格参数',
  `dept_id` bigint(20) NOT NULL COMMENT '归属部门',
  `custodian_user_id` bigint(20) DEFAULT NULL COMMENT '保管人',
  `location` varchar(200) DEFAULT NULL COMMENT '存放位置',
  `purchase_date` date DEFAULT NULL COMMENT '购置日期',
  `asset_status` char(1) NOT NULL DEFAULT '0' COMMENT '资产状态（0在用 1闲置 2维修 3报废）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`equipment_id`),
  UNIQUE KEY `uk_rpm_equip_code` (`tenant_id`,`equipment_code`),
  KEY `idx_rpm_equip_dept` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研设备资源台账表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_equipment`
--

LOCK TABLES `rpm_equipment` WRITE;
/*!40000 ALTER TABLE `rpm_equipment` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_equipment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project`
--

DROP TABLE IF EXISTS `rpm_project`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project` (
  `project_id` bigint(20) NOT NULL COMMENT '项目主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_no` varchar(64) DEFAULT NULL COMMENT '项目编号（正式立项后生成，租户内唯一）',
  `project_name` varchar(200) NOT NULL COMMENT '项目名称',
  `project_category` char(1) NOT NULL COMMENT '项目类别（A/B/C）',
  `apply_status` char(1) NOT NULL DEFAULT '0' COMMENT '申报阶段（0草稿 1预申报 2正式申报）',
  `project_status` varchar(20) NOT NULL DEFAULT 'PREPARING' COMMENT '项目生命周期状态（见表尾枚举说明）',
  `leader_user_id` bigint(20) NOT NULL COMMENT '项目负责人（关联 sys_user.user_id）',
  `undertaking_dept_id` bigint(20) NOT NULL COMMENT '承担部门（关联 sys_dept.dept_id）',
  `partner_dept_ids` varchar(500) DEFAULT NULL COMMENT '协作部门ID，逗号分隔',
  `plan_start_date` date DEFAULT NULL COMMENT '计划开始日期',
  `plan_end_date` date DEFAULT NULL COMMENT '计划结束日期',
  `actual_start_date` date DEFAULT NULL COMMENT '实际开始日期',
  `actual_end_date` date DEFAULT NULL COMMENT '实际结束日期',
  `research_summary` text COMMENT '项目简介/研究内容摘要',
  `expected_target` text COMMENT '预期目标与考核指标',
  `keywords` varchar(500) DEFAULT NULL COMMENT '关键词',
  `total_budget_amount` decimal(18,2) DEFAULT '0.00' COMMENT '预算总额（冗余汇总，单位元）',
  `flow_instance_id` bigint(20) DEFAULT NULL COMMENT '当前关联工作流实例ID（warm-flow flow_instance.id，可空）',
  `pre_apply_time` datetime DEFAULT NULL COMMENT '提交预申报时间',
  `formal_apply_time` datetime DEFAULT NULL COMMENT '提交正式申报时间',
  `approve_pass_time` datetime DEFAULT NULL COMMENT '立项审批通过时间',
  `version` int(11) DEFAULT '0' COMMENT '乐观锁版本号',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`project_id`),
  UNIQUE KEY `uk_rpm_project_no` (`tenant_id`,`project_no`),
  KEY `idx_rpm_project_tenant_dept` (`tenant_id`,`undertaking_dept_id`),
  KEY `idx_rpm_project_leader` (`leader_user_id`),
  KEY `idx_rpm_project_apply` (`tenant_id`,`apply_status`),
  KEY `idx_rpm_project_status` (`tenant_id`,`project_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project`
--

LOCK TABLES `rpm_project` WRITE;
/*!40000 ALTER TABLE `rpm_project` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_apply`
--

DROP TABLE IF EXISTS `rpm_project_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_apply` (
  `apply_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `plan_id` bigint(20) NOT NULL COMMENT '申报计划ID',
  `apply_batch_no` varchar(64) DEFAULT NULL COMMENT '批次号',
  `submit_count` int(11) NOT NULL DEFAULT '0' COMMENT '提交次数',
  `latest_submit_time` datetime DEFAULT NULL COMMENT '最近提交时间',
  `latest_submit_stage` char(1) DEFAULT '0' COMMENT '最近提交阶段（0草稿 1预申报 2正式申报）',
  `apply_channel` varchar(32) DEFAULT NULL COMMENT '申报渠道（ONLINE/OFFLINE/IMPORT）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`apply_id`),
  UNIQUE KEY `uk_rpm_project_apply` (`project_id`,`plan_id`),
  KEY `idx_rpm_project_apply_plan` (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目申报关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_apply`
--

LOCK TABLES `rpm_project_apply` WRITE;
/*!40000 ALTER TABLE `rpm_project_apply` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_apply` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_approval`
--

DROP TABLE IF EXISTS `rpm_project_approval`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_approval` (
  `approval_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `approval_stage` varchar(64) NOT NULL COMMENT '审批阶段编码（如 PRE_APPLY/FORMAL_APPLY/CHANGE/CLOSURE）',
  `approval_title` varchar(200) DEFAULT NULL COMMENT '审批标题摘要',
  `flow_instance_id` bigint(20) DEFAULT NULL COMMENT '工作流实例ID',
  `node_code` varchar(100) DEFAULT NULL COMMENT '流程节点编码（对接工作流时填写）',
  `approver_user_id` bigint(20) NOT NULL COMMENT '审批人用户ID',
  `approval_result` char(1) NOT NULL DEFAULT '0' COMMENT '结果（0待处理 1通过 2驳回 3转办 4撤回）',
  `approval_opinion` varchar(2000) DEFAULT NULL COMMENT '审批意见',
  `approval_time` datetime DEFAULT NULL COMMENT '审批时间',
  `sort_order` int(4) DEFAULT '0' COMMENT '同一阶段内顺序',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`approval_id`),
  KEY `idx_rpm_appr_project` (`project_id`),
  KEY `idx_rpm_appr_flow` (`flow_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目审批记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_approval`
--

LOCK TABLES `rpm_project_approval` WRITE;
/*!40000 ALTER TABLE `rpm_project_approval` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_approval` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_budget`
--

DROP TABLE IF EXISTS `rpm_project_budget`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_budget` (
  `budget_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `version_no` int(11) NOT NULL DEFAULT '1' COMMENT '预算版本号（递增）',
  `budget_name` varchar(100) DEFAULT NULL COMMENT '预算名称/说明',
  `total_amount` decimal(18,2) NOT NULL DEFAULT '0.00' COMMENT '预算总金额（明细汇总，元）',
  `budget_status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0草稿 1已提交 2已锁定 3已变更作废）',
  `lock_time` datetime DEFAULT NULL COMMENT '锁定时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`budget_id`),
  UNIQUE KEY `uk_rpm_budget_ver` (`project_id`,`version_no`),
  KEY `idx_rpm_budget_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目预算主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_budget`
--

LOCK TABLES `rpm_project_budget` WRITE;
/*!40000 ALTER TABLE `rpm_project_budget` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_budget` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_budget_item`
--

DROP TABLE IF EXISTS `rpm_project_budget_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_budget_item` (
  `item_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `budget_id` bigint(20) NOT NULL COMMENT '预算主表ID',
  `subject_code` varchar(64) DEFAULT NULL COMMENT '预算科目编码（可对接字典）',
  `subject_name` varchar(200) NOT NULL COMMENT '预算科目名称',
  `amount` decimal(18,2) NOT NULL DEFAULT '0.00' COMMENT '预算金额（元）',
  `ratio_percent` decimal(5,2) DEFAULT NULL COMMENT '占预算总额比例（%）',
  `sort_order` int(4) DEFAULT '0' COMMENT '排序',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`item_id`),
  KEY `idx_rpm_budget_item_budget` (`budget_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目预算明细表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_budget_item`
--

LOCK TABLES `rpm_project_budget_item` WRITE;
/*!40000 ALTER TABLE `rpm_project_budget_item` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_budget_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_change`
--

DROP TABLE IF EXISTS `rpm_project_change`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_change` (
  `change_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `change_title` varchar(200) NOT NULL COMMENT '变更标题',
  `change_content` text COMMENT '变更说明',
  `before_snapshot` text COMMENT '变更前关键信息快照（JSON 或文本）',
  `after_snapshot` text COMMENT '变更后关键信息快照（JSON 或文本）',
  `change_status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态（DRAFT/APPROVING/APPROVED/REJECTED）',
  `flow_instance_id` bigint(20) DEFAULT NULL COMMENT '工作流实例ID',
  `apply_user_id` bigint(20) NOT NULL COMMENT '申请人',
  `apply_time` datetime DEFAULT NULL COMMENT '申请时间',
  `finish_time` datetime DEFAULT NULL COMMENT '审批结束时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`change_id`),
  KEY `idx_rpm_chg_project` (`project_id`),
  KEY `idx_rpm_chg_flow` (`flow_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目重大变更申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_change`
--

LOCK TABLES `rpm_project_change` WRITE;
/*!40000 ALTER TABLE `rpm_project_change` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_change` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_closure`
--

DROP TABLE IF EXISTS `rpm_project_closure`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_closure` (
  `closure_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `closure_summary` text COMMENT '结题总结摘要',
  `report_oss_id` bigint(20) DEFAULT NULL COMMENT '结题报告 OSS ID',
  `acceptance_result` varchar(500) DEFAULT NULL COMMENT '验收结论',
  `acceptance_date` date DEFAULT NULL COMMENT '验收日期',
  `archive_box_no` varchar(64) DEFAULT NULL COMMENT '档案盒号/档号',
  `archive_location` varchar(200) DEFAULT NULL COMMENT '物理库房位置',
  `archive_time` datetime DEFAULT NULL COMMENT '归档时间',
  `archive_user_id` bigint(20) DEFAULT NULL COMMENT '归档操作人',
  `digital_archive_path` varchar(500) DEFAULT NULL COMMENT '电子档案路径（如对象存储目录）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`closure_id`),
  UNIQUE KEY `uk_rpm_closure_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目结题归档表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_closure`
--

LOCK TABLES `rpm_project_closure` WRITE;
/*!40000 ALTER TABLE `rpm_project_closure` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_closure` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_equipment`
--

DROP TABLE IF EXISTS `rpm_project_equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_equipment` (
  `rel_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备ID',
  `relation_type` varchar(32) NOT NULL COMMENT '关联类型（OCCUPY占用/RESERVE预约/RELEASE释放记录）',
  `plan_start` datetime DEFAULT NULL COMMENT '计划开始',
  `plan_end` datetime DEFAULT NULL COMMENT '计划结束',
  `actual_start` datetime DEFAULT NULL COMMENT '实际开始',
  `actual_end` datetime DEFAULT NULL COMMENT '实际结束/归还',
  `usage_desc` varchar(1000) DEFAULT NULL COMMENT '用途说明',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`rel_id`),
  KEY `idx_rpm_pe_project` (`project_id`),
  KEY `idx_rpm_pe_equip` (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目设备关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_equipment`
--

LOCK TABLES `rpm_project_equipment` WRITE;
/*!40000 ALTER TABLE `rpm_project_equipment` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_equipment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_member`
--

DROP TABLE IF EXISTS `rpm_project_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_member` (
  `member_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `user_id` bigint(20) NOT NULL COMMENT '成员用户ID（sys_user.user_id）',
  `member_role` varchar(32) NOT NULL COMMENT '成员角色（LEADER负责人/CORE核心/PARTICIPANT参与等）',
  `join_date` date DEFAULT NULL COMMENT '加入日期',
  `leave_date` date DEFAULT NULL COMMENT '退出日期',
  `workload_ratio` decimal(5,2) DEFAULT NULL COMMENT '投入占比（0-100）',
  `sort_order` int(4) DEFAULT '0' COMMENT '排序',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`member_id`),
  UNIQUE KEY `uk_rpm_member_proj_user` (`project_id`,`user_id`),
  KEY `idx_rpm_member_project` (`project_id`),
  KEY `idx_rpm_member_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目成员表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_member`
--

LOCK TABLES `rpm_project_member` WRITE;
/*!40000 ALTER TABLE `rpm_project_member` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_member` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_milestone`
--

DROP TABLE IF EXISTS `rpm_project_milestone`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_milestone` (
  `milestone_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `milestone_name` varchar(200) NOT NULL COMMENT '里程碑名称',
  `milestone_desc` varchar(1000) DEFAULT NULL COMMENT '描述/交付物说明',
  `milestone_type` varchar(32) DEFAULT NULL COMMENT '节点类型（字典 rpm_milestone_type）',
  `report_period` varchar(64) DEFAULT NULL COMMENT '报告周期/期次',
  `plan_date` date DEFAULT NULL COMMENT '计划完成日期',
  `actual_date` date DEFAULT NULL COMMENT '实际完成日期',
  `milestone_status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0未开始 1进行中 2已完成 3延期）',
  `completion_note` varchar(2000) DEFAULT NULL COMMENT '完成情况说明',
  `document_url` varchar(500) DEFAULT NULL COMMENT '报告或文档外链地址',
  `attachment_oss_ids` varchar(500) DEFAULT NULL COMMENT '附件OSS主键，逗号分隔',
  `sort_order` int(4) DEFAULT '0' COMMENT '排序',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`milestone_id`),
  KEY `idx_rpm_ms_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目里程碑表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_milestone`
--

LOCK TABLES `rpm_project_milestone` WRITE;
/*!40000 ALTER TABLE `rpm_project_milestone` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_milestone` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rpm_project_status_log`
--

DROP TABLE IF EXISTS `rpm_project_status_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rpm_project_status_log` (
  `log_id` bigint(20) NOT NULL COMMENT '主键',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `change_type` varchar(32) NOT NULL COMMENT '变更类型（APPLY_STATUS申报阶段/PROJECT_STATUS项目状态/OTHER）',
  `field_code` varchar(64) DEFAULT NULL COMMENT '字段编码（如 apply_status、project_status）',
  `before_value` varchar(100) DEFAULT NULL COMMENT '变更前值',
  `after_value` varchar(100) DEFAULT NULL COMMENT '变更后值',
  `change_reason` varchar(2000) DEFAULT NULL COMMENT '变更原因',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人用户ID',
  `operate_time` datetime NOT NULL COMMENT '操作时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`log_id`),
  KEY `idx_rpm_log_project` (`project_id`),
  KEY `idx_rpm_log_time` (`operate_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目状态变更履历表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rpm_project_status_log`
--

LOCK TABLES `rpm_project_status_log` WRITE;
/*!40000 ALTER TABLE `rpm_project_status_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `rpm_project_status_log` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-03-24 10:58:02
