-- =====================================================================
-- 熙心健康体检管理系统 · MySQL 8.0 建表脚本（13 张表）
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci，全链路 UTF-8
-- 对应需求规格说明书 6.1~6.7 与 BR-01~BR-10
-- 执行方式：mysql -uroot -p < schema.sql && mysql -uroot -p xixin_health < seed.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS xixin_health
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE xixin_health;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 患者档案（6.1 / FR-02 / BR-02）
DROP TABLE IF EXISTS t_patient;
CREATE TABLE t_patient (
  id          INT           NOT NULL COMMENT '患者档案编号',
  name        VARCHAR(64)   NOT NULL COMMENT '姓名',
  id_card     CHAR(18)      NULL     COMMENT '18 位身份证号，唯一',
  gender      VARCHAR(4)    NOT NULL COMMENT '男/女，由身份证号推算',
  birth_date  DATE          NULL     COMMENT '出生日期',
  phone       CHAR(11)      NULL     COMMENT '手机号',
  openid      VARCHAR(128)  NULL     COMMENT '微信 openid',
  member_of   INT           NULL     COMMENT '所属主账号编号（家庭成员）',
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_patient_id_card (id_card),
  KEY idx_patient_openid (openid),
  KEY idx_patient_member_of (member_of),
  CONSTRAINT fk_patient_main FOREIGN KEY (member_of) REFERENCES t_patient(id)
) ENGINE=InnoDB COMMENT='患者档案表';

-- 2. 医生/护士/管理员账号（2.2 / FR-16）
DROP TABLE IF EXISTS t_doctor;
CREATE TABLE t_doctor (
  id          INT          NOT NULL COMMENT '工号',
  username    VARCHAR(64)  NOT NULL COMMENT '登录账号',
  password    VARCHAR(128) NOT NULL COMMENT '密码（生产须加盐哈希）',
  name        VARCHAR(64)  NOT NULL COMMENT '姓名',
  role        VARCHAR(32)  NOT NULL COMMENT '分科医生/总检医生/登记护士/系统管理员',
  dept        VARCHAR(64)  NOT NULL COMMENT '所属科室',
  PRIMARY KEY (id),
  UNIQUE KEY uk_doctor_username (username)
) ENGINE=InnoDB COMMENT='医生与管理员账号表';

-- 3. 体检套餐（6.2 / FR-04 / BR-03）
DROP TABLE IF EXISTS t_package;
CREATE TABLE t_package (
  id           INT            NOT NULL COMMENT '套餐编号',
  name         VARCHAR(128)   NOT NULL COMMENT '套餐名称',
  gender_limit VARCHAR(8)     NOT NULL DEFAULT '不限' COMMENT '适用性别：男/女/不限',
  age_min      INT            NOT NULL DEFAULT 16,
  age_max      INT            NOT NULL DEFAULT 75,
  price        DECIMAL(10,2)  NOT NULL COMMENT '套餐价格（元）',
  type         VARCHAR(32)    NOT NULL DEFAULT '常规' COMMENT '入职/常规/深度/专项',
  status       VARCHAR(16)    NOT NULL DEFAULT '在售',
  PRIMARY KEY (id),
  KEY idx_package_filter (status, gender_limit, type)
) ENGINE=InnoDB COMMENT='体检套餐表';

-- 4. 体检项目（6.3 / BR-09）
DROP TABLE IF EXISTS t_check_item;
CREATE TABLE t_check_item (
  id            INT           NOT NULL COMMENT '项目编号',
  code          VARCHAR(32)   NOT NULL COMMENT '项目编码，与检验申请单一致',
  name          VARCHAR(128)  NOT NULL COMMENT '项目名称',
  dept          VARCHAR(64)   NOT NULL COMMENT '所属科室',
  type          VARCHAR(16)   NOT NULL COMMENT '数值/文本/选择',
  unit          VARCHAR(32)   NULL     COMMENT '计量单位',
  ref_range     VARCHAR(64)   NULL     COMMENT '参考范围描述',
  ref_low       DECIMAL(10,2) NULL     COMMENT '参考下限（数值型）',
  ref_high      DECIMAL(10,2) NULL     COMMENT '参考上限（数值型）',
  price         DECIMAL(10,2) NOT NULL DEFAULT 0,
  gender_limit  VARCHAR(8)    NOT NULL DEFAULT '不限',
  exclude_group VARCHAR(64)   NULL     COMMENT '互斥组（BR-04）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_item_code (code),
  KEY idx_item_dept (dept)
) ENGINE=InnoDB COMMENT='体检项目表';

-- 5. 套餐-项目关联表（6.2 itemIds 的数组关系规范化）
DROP TABLE IF EXISTS t_package_item;
CREATE TABLE t_package_item (
  package_id INT NOT NULL,
  item_id    INT NOT NULL,
  sort_no    INT NOT NULL DEFAULT 0,
  PRIMARY KEY (package_id, item_id),
  KEY idx_pi_item (item_id),
  CONSTRAINT fk_pi_package FOREIGN KEY (package_id) REFERENCES t_package(id),
  CONSTRAINT fk_pi_item FOREIGN KEY (item_id) REFERENCES t_check_item(id)
) ENGINE=InnoDB COMMENT='套餐包含项目关联表';

-- 6. 号源时段（6.8 / BR-01 / BR-05）
DROP TABLE IF EXISTS t_time_slot;
CREATE TABLE t_time_slot (
  id       INT         NOT NULL AUTO_INCREMENT,
  exam_date DATE        NOT NULL COMMENT '体检日期',
  time_range VARCHAR(64) NOT NULL COMMENT '如 上午 08:00-09:00',
  capacity INT         NOT NULL DEFAULT 5 COMMENT '时段上限',
  used     INT         NOT NULL DEFAULT 0 COMMENT '已占用名额',
  PRIMARY KEY (id),
  UNIQUE KEY uk_slot_date_time (exam_date, time_range),
  KEY idx_slot_date (exam_date),
  CONSTRAINT chk_slot_used CHECK (used >= 0 AND used <= capacity)
) ENGINE=InnoDB COMMENT='可预约号源表';

-- 7. 预约单（6.4 / BR-01~BR-05）
DROP TABLE IF EXISTS t_appointment;
CREATE TABLE t_appointment (
  id              INT            NOT NULL AUTO_INCREMENT COMMENT '预约单号',
  patient_id      INT            NOT NULL,
  package_id      INT            NOT NULL,
  extra_item_ids  VARCHAR(512)   NULL     COMMENT '加项编号 JSON 数组',
  exam_date       DATE           NOT NULL,
  time_slot       VARCHAR(64)    NOT NULL,
  status          VARCHAR(16)    NOT NULL DEFAULT '待体检' COMMENT '待体检/已完成/已取消',
  reschedule_count INT           NOT NULL DEFAULT 0 COMMENT '改约次数（限 1 次）',
  total_price     DECIMAL(10,2)  NOT NULL DEFAULT 0,
  created_at      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_appt_patient_date (patient_id, exam_date, status),
  KEY idx_appt_slot (exam_date, time_slot),
  CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES t_patient(id),
  CONSTRAINT fk_appt_package FOREIGN KEY (package_id) REFERENCES t_package(id)
) ENGINE=InnoDB COMMENT='体检预约单表';

-- 8. 体检记录（6.5 / FR-17 / FR-18）
DROP TABLE IF EXISTS t_exam_record;
CREATE TABLE t_exam_record (
  id            VARCHAR(32)  NOT NULL COMMENT '体检号，如 TJ20261218001',
  appointment_id INT         NOT NULL COMMENT '关联预约单号',
  patient_id    INT          NOT NULL,
  exam_date     DATE         NOT NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT '在检' COMMENT '待检/在检/待总检/待审核/待终审/待发布/已发布',
  dept_progress JSON         NULL     COMMENT '各科室完成项目数',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_record_appointment (appointment_id),
  KEY idx_record_patient (patient_id),
  KEY idx_record_status (status),
  CONSTRAINT fk_rec_patient FOREIGN KEY (patient_id) REFERENCES t_patient(id)
) ENGINE=InnoDB COMMENT='体检记录表';

-- 9. 检查结果明细（6.6 / BR-08 / BR-09）
DROP TABLE IF EXISTS t_result_detail;
CREATE TABLE t_result_detail (
  record_id    VARCHAR(32)   NOT NULL,
  item_id      INT           NOT NULL,
  value        VARCHAR(1024) NOT NULL COMMENT '结果值',
  flag         VARCHAR(16)   NOT NULL DEFAULT '正常' COMMENT '正常/偏高/偏低/危急',
  doctor_id    INT           NOT NULL,
  dept_summary VARCHAR(512)  NULL     COMMENT '科室小结',
  attachment   VARCHAR(512)  NULL     COMMENT '图文报告地址',
  checked_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (record_id, item_id),
  KEY idx_result_flag (flag),
  CONSTRAINT fk_result_record FOREIGN KEY (record_id) REFERENCES t_exam_record(id),
  CONSTRAINT fk_result_item FOREIGN KEY (item_id) REFERENCES t_check_item(id),
  CONSTRAINT fk_result_doctor FOREIGN KEY (doctor_id) REFERENCES t_doctor(id)
) ENGINE=InnoDB COMMENT='检查结果明细表';

-- 10. 体检报告（6.7 / BR-06 / BR-07 / BR-08）
DROP TABLE IF EXISTS t_report;
CREATE TABLE t_report (
  id             INT          NOT NULL AUTO_INCREMENT COMMENT '报告编号',
  record_id      VARCHAR(32)  NOT NULL,
  patient_id     INT          NOT NULL,
  summary        TEXT         NULL COMMENT '总检综述',
  conclusion     TEXT         NULL COMMENT '体检结论',
  advice         TEXT         NULL COMMENT '健康建议',
  version        INT          NOT NULL DEFAULT 1 COMMENT '版本号，撤销重审后加 1',
  status         VARCHAR(16)  NOT NULL DEFAULT '草稿' COMMENT '草稿/待审核/初审通过/终审通过/已发布',
  audit_doctor_id INT         NULL,
  audit_time     DATETIME     NULL,
  publish_time   DATETIME     NULL,
  print_count    INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_record (record_id),
  KEY idx_report_patient_status (patient_id, status),
  CONSTRAINT fk_report_record FOREIGN KEY (record_id) REFERENCES t_exam_record(id),
  CONSTRAINT fk_report_patient FOREIGN KEY (patient_id) REFERENCES t_patient(id)
) ENGINE=InnoDB COMMENT='体检报告表';

-- 11. 危急值规则（6.8 / BR-09 / FR-28）
DROP TABLE IF EXISTS t_critical_rule;
CREATE TABLE t_critical_rule (
  id         INT          NOT NULL,
  item_name  VARCHAR(128) NOT NULL COMMENT '对应检查项目名称',
  low_value  DECIMAL(10,2) NOT NULL,
  high_value DECIMAL(10,2) NOT NULL,
  message    VARCHAR(255) NOT NULL COMMENT '提醒文案',
  PRIMARY KEY (id),
  KEY idx_rule_item (item_name)
) ENGINE=InnoDB COMMENT='危急值规则表';

-- 12. 操作日志（5.4 / BR-08 留痕）
DROP TABLE IF EXISTS t_operation_log;
CREATE TABLE t_operation_log (
  id       BIGINT       NOT NULL AUTO_INCREMENT,
  operator VARCHAR(64)  NOT NULL COMMENT '操作人',
  action   VARCHAR(64)  NOT NULL COMMENT '动作：登录/录入结果/审核/发布/撤销等',
  target   VARCHAR(128) NULL     COMMENT '操作对象',
  detail   VARCHAR(512) NULL     COMMENT '详情',
  op_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_log_time (op_time),
  KEY idx_log_action (action)
) ENGINE=InnoDB COMMENT='操作审计日志表';

-- 13. 登录会话令牌（三端独立令牌前缀 doctor:/admin:/patient:）
DROP TABLE IF EXISTS t_token;
CREATE TABLE t_token (
  token     VARCHAR(64)  NOT NULL,
  identity  VARCHAR(64)  NOT NULL COMMENT 'doctor:id / admin:id / patient:id',
  expire_at DATETIME     NOT NULL COMMENT '会话超时（30 分钟）',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (token),
  KEY idx_token_identity (identity)
) ENGINE=InnoDB COMMENT='三端登录令牌表';

SET FOREIGN_KEY_CHECKS = 1;

-- 并发原子扣减号源的标准写法（BR-01，避免先查后写导致超卖）
-- UPDATE t_time_slot SET used = used + 1
-- WHERE exam_date = ? AND time_range = ? AND used < capacity;
-- 影响行数为 0 时返回「该时段已约满」；
-- 同一患者当日唯一有效预约由业务校验 + 唯一索引 uk_appt_patient_date_active 共同保证：
-- ALTER TABLE t_appointment ADD COLUMN active_flag TINYINT AS (IF(status='待体检',1,NULL)) VIRTUAL,
--   ADD UNIQUE KEY uk_appt_one_active (patient_id, exam_date, active_flag);
