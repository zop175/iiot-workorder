-- =====================================================================
-- 工业设备运维工单管理系统 —— 一键建库脚本
-- 执行顺序: mysql -uroot -p < db/schema.sql  然后  mysql -uroot -p < db/data.sql
-- 共 10 张表: RBAC 5 张 + 业务 4 张 + token_blacklist 1 张
-- =====================================================================
DROP DATABASE IF EXISTS iiot_workorder;
CREATE DATABASE iiot_workorder DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE iiot_workorder;
SET NAMES utf8mb4;   -- 客户端默认 gbk 时保证中文按 UTF-8 写入

SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- RBAC 五张表
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username    VARCHAR(64)  NOT NULL                COMMENT '用户名(唯一)',
  password    VARCHAR(100) NOT NULL                COMMENT 'BCrypt 加盐哈希, 禁止明文',
  real_name   VARCHAR(64)  DEFAULT NULL            COMMENT '姓名',
  email       VARCHAR(128) DEFAULT NULL            COMMENT '邮箱(唯一)',
  enabled     TINYINT      NOT NULL DEFAULT 1      COMMENT '1启用 0禁用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_email (email)
) ENGINE=InnoDB COMMENT='用户表';

CREATE TABLE sys_role (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  role_code   VARCHAR(64) NOT NULL               COMMENT '角色编码(唯一)',
  role_name   VARCHAR(64) NOT NULL               COMMENT '角色名称',
  description VARCHAR(255) DEFAULT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB COMMENT='角色表';

CREATE TABLE sys_permission (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  perm_code  VARCHAR(64) NOT NULL               COMMENT '接口/操作级权限编码, 如 order:create',
  perm_name  VARCHAR(64) NOT NULL,
  module     VARCHAR(32) NOT NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_perm_code (perm_code)
) ENGINE=InnoDB COMMENT='权限表(接口级)';

CREATE TABLE sys_user_role (
  id      BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='用户-角色多对多(支持一个用户多个角色)';

CREATE TABLE sys_role_permission (
  id      BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL,
  perm_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_perm (role_id, perm_id),
  CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
  CONSTRAINT fk_rp_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='角色-权限多对多(权限可配置, 不写死代码)';

-- ---------------------------------------------------------------------
-- 业务表(均含 created_at / updated_at)
-- ---------------------------------------------------------------------
CREATE TABLE workshop (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '车间ID',
  workshop_code VARCHAR(64) NOT NULL               COMMENT '车间编号(唯一)',
  name          VARCHAR(128) NOT NULL              COMMENT '车间名称',
  location      VARCHAR(255) DEFAULT NULL,
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_workshop_code (workshop_code)
) ENGINE=InnoDB COMMENT='业务实体A: 车间/产线';

CREATE TABLE device (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '设备ID',
  device_code VARCHAR(64)  NOT NULL               COMMENT '设备编号(唯一)',
  name        VARCHAR(128) NOT NULL,
  model       VARCHAR(64)  DEFAULT NULL,
  workshop_id BIGINT       NOT NULL               COMMENT '所属车间 1:N',
  status      VARCHAR(20)  NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/FAULT/REPAIRING/SCRAPPED',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_device_code (device_code),
  KEY idx_device_workshop (workshop_id),
  CONSTRAINT fk_device_workshop FOREIGN KEY (workshop_id) REFERENCES workshop (id)
) ENGINE=InnoDB COMMENT='业务实体B: 设备台账';

CREATE TABLE work_order (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '工单ID',
  order_no       VARCHAR(64)  NOT NULL               COMMENT '工单号(唯一)',
  title          VARCHAR(128) NOT NULL,
  description    VARCHAR(1000) DEFAULT NULL,
  device_id      BIGINT       NOT NULL               COMMENT '报修设备 1:N',
  reporter_id    BIGINT       NOT NULL               COMMENT '报修人(数据归属)',
  assignee_id    BIGINT       DEFAULT NULL           COMMENT '处理人',
  status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/IN_PROGRESS/COMPLETED/REJECTED',
  fault_level    VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM'  COMMENT 'LOW/MEDIUM/HIGH/CRITICAL',
  approve_remark VARCHAR(255) DEFAULT NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_device (device_id),
  KEY idx_order_reporter (reporter_id),
  KEY idx_order_status (status),
  CONSTRAINT fk_order_device   FOREIGN KEY (device_id)   REFERENCES device (id),
  CONSTRAINT fk_order_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id),
  CONSTRAINT fk_order_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id)
) ENGINE=InnoDB COMMENT='业务实体C: 维修工单(跨角色状态流转)';

CREATE TABLE work_order_log (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  order_id    BIGINT      NOT NULL,
  from_status VARCHAR(20) DEFAULT NULL,
  to_status   VARCHAR(20) DEFAULT NULL,
  action      VARCHAR(32) NOT NULL COMMENT 'CREATE/APPROVE/REJECT/ASSIGN/COMPLETE',
  operator_id BIGINT      DEFAULT NULL,
  remark      VARCHAR(255) DEFAULT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_log_order (order_id),
  CONSTRAINT fk_log_order FOREIGN KEY (order_id) REFERENCES work_order (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='状态流转日志';

CREATE TABLE token_blacklist (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  jti        VARCHAR(64) NOT NULL COMMENT '退出登录的 JWT ID, 命中即 401',
  expire_at  DATETIME    DEFAULT NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_blacklist_jti (jti),
  KEY idx_blacklist_expire (expire_at)
) ENGINE=InnoDB COMMENT='退出登录凭证黑名单(持久化, 非内存Map)';

SET FOREIGN_KEY_CHECKS = 1;
-- 建库完成: 10 张表
