-- =====================================================================
-- 熙心健康体检管理系统 · 初始演示数据（对应需求规格说明书 6.8）
-- 依赖：先执行 schema.sql；MySQL 8.0（使用递归 CTE）
-- 内容：12 套餐 / 120 项目 / 10 医生账号 / 30 患者(+1家属) /
--       14 天×4 时段号源 / 5 预约单 / 5 危急值规则 / 3 份历史已发布报告
-- =====================================================================
USE xixin_health;
SET NAMES utf8mb4;

-- 1. 12 个套餐（编号 3 的倍数限女，除以 3 余 1 限男，其余不限）
INSERT INTO t_package (id, name, gender_limit, age_min, age_max, price, type) VALUES
(1,  '入职体检基础套餐',   '男', 16, 75, 287.00, '入职'),
(2,  '白领常规体检套餐',   '不限', 18, 75, 375.00, '常规'),
(3,  '女性关爱体检套餐',   '女', 18, 75, 463.00, '专项'),
(4,  '男性健康体检套餐',   '男', 16, 75, 551.00, '专项'),
(5,  '中老年深度体检套餐', '不限', 16, 75, 639.00, '深度'),
(6,  '女性两癌筛查套餐',   '女', 18, 75, 727.00, '专项'),
(7,  '入职体检升级套餐',   '男', 16, 75, 815.00, '入职'),
(8,  '男性肿瘤筛查套餐',   '男', 16, 75, 903.00, '专项'),
(9,  '女性孕前检查套餐',   '女', 18, 75, 991.00, '专项'),
(10, '心脑血管专项套餐',   '不限', 16, 75, 1079.00, '专项'),
(11, '青少年成长体检套餐', '不限', 16, 75, 1167.00, '常规'),
(12, 'VIP 全面体检套餐',   '不限', 16, 75, 1255.00, '深度');

-- 2. 120 个项目：数值 80、文本 30、选择 10；20 项参考范围按性别区分；9/19 为互斥组
INSERT INTO t_check_item
  (id, code, name, dept, type, unit, ref_range, ref_low, ref_high, price, gender_limit, exclude_group)
WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 120)
SELECT n,
       CONCAT('CI', LPAD(n, 3, '0')),
       CASE
         WHEN n = 9  THEN '胸部 X 光'
         WHEN n = 19 THEN '胸部 CT'
         WHEN n <= 80 THEN CONCAT(
           ELT(((n - 1) % 20) + 1,
               '白细胞计数','红细胞计数','血红蛋白','空腹血糖','总胆固醇','甘油三酯',
               '谷丙转氨酶','肌酐','尿素氮','收缩压','舒张压','心率','体重指数',
               '总蛋白','白蛋白','血小板','尿酸','低密度脂蛋白','高密度脂蛋白','甲胎蛋白'),
           IF(n > 20, CONCAT('·', n), ''))
         WHEN n <= 110 THEN CONCAT(
           ELT(((n - 81) % 10) + 1,
               '内科查体描述','外科查体描述','腹部超声描述','胸片描述','心电图描述',
               '眼科检查描述','耳鼻喉检查描述','口腔科描述','妇科检查描述','甲状腺触诊描述'),
           ' ', FLOOR((n - 81) / 10) + 1)
         ELSE CONCAT('选择型检查项 ', n - 110)
       END,
       ELT(((n - 1) % 6) + 1, '内科','外科','检验科','影像科','五官科','心电科'),
       IF(n <= 80, '数值', IF(n <= 110, '文本', '选择')),
       IF(n <= 80,
          ELT(((n - 1) % 20) + 1,
              '10^9/L','10^12/L','g/L','mmol/L','mmol/L','mmol/L','U/L','umol/L',
              'mmol/L','mmHg','mmHg','次/分','kg/m2','g/L','g/L','10^9/L','umol/L',
              'mmol/L','mmol/L','ng/mL'), ''),
       IF(n <= 80,
          CONCAT(FORMAT((2 + (n % 10)) - IF(n <= 20, 0.5, 0), 1), '-',
                 FORMAT((2 + (n % 10)) + 8 + (n % 5) - IF(n <= 20, 0.5, 0), 1)),
          IF(n <= 110, '未见异常', '正常/异常')),
       IF(n <= 80, (2 + (n % 10)) - IF(n <= 20, 0.5, 0), NULL),
       IF(n <= 80, (2 + (n % 10)) + 8 + (n % 5) - IF(n <= 20, 0.5, 0), NULL),
       15 + (n % 8) * 10,
       IF(n % 7 = 0, IF(n % 2 = 0, '男', '女'), '不限'),
       IF(n = 9 OR n = 19, '胸部影像', NULL)
FROM seq;

-- 3. 套餐-项目关联（每套餐 10 项）
INSERT INTO t_package_item (package_id, item_id, sort_no)
WITH RECURSIVE p(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM p WHERE i < 12),
              j(k) AS (SELECT 0 UNION ALL SELECT k + 1 FROM j WHERE k < 9)
SELECT i, ((i - 1) * 10 + k) % 120 + 1, k
FROM p CROSS JOIN j;

-- 4. 10 个医生/护士/管理员账号（密码统一 123，生产环境须替换为加盐哈希）
INSERT INTO t_doctor (id, username, password, name, role, dept) VALUES
(1,  'doctor1', '123', '李内科',   '分科医生',   '内科'),
(2,  'doctor2', '123', '王外科',   '分科医生',   '外科'),
(3,  'doctor3', '123', '张检验',   '分科医生',   '检验科'),
(4,  'doctor4', '123', '刘影像',   '分科医生',   '影像科'),
(5,  'doctor5', '123', '陈五官',   '分科医生',   '五官科'),
(6,  'doctor6', '123', '赵心电',   '分科医生',   '心电科'),
(7,  'chief1',  '123', '孙总检',   '总检医生',   '总检室'),
(8,  'chief2',  '123', '周总检',   '总检医生',   '总检室'),
(9,  'nurse',   '123', '郑登记',   '登记护士',   '登记处'),
(10, 'zzj',     '123', '朱管理员', '系统管理员', '信息科');

-- 5. 30 名患者 + 1 名已授权家庭成员（2026001 的家属 2026031）
INSERT INTO t_patient (id, name, id_card, gender, birth_date, phone, openid, member_of)
WITH RECURSIVE seq(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM seq WHERE i < 30)
SELECT 2026000 + i,
       CONCAT(ELT(((i - 1) % 10) + 1, '张','李','王','赵','刘','陈','杨','黄','周','吴'),
              ELT(FLOOR((i - 1) / 10) + 1, '伟','芳','娜','敏','静','磊','洋','艳','勇','军'),
              IF(i > 20, '', '体检')),
       CONCAT('210102199', IF(i % 2 = 0, '0', '1'),
              LPAD(i % 12 + 1, 2, '0'), LPAD(i % 28 + 1, 2, '0'),
              SUBSTRING(LPAD(i, 6, '0'), 1, 4)),
       IF(i % 2 = 0, '女', '男'),
       CONCAT('199', i % 9, '-', LPAD(i % 12 + 1, 2, '0'), '-', LPAD(i % 28 + 1, 2, '0')),
       CONCAT('138', LPAD(i * 1111, 8, '0')),
       CONCAT('wx_openid_', LPAD(i, 3, '0')),
       NULL
FROM seq;
INSERT INTO t_patient (id, name, id_card, gender, birth_date, phone, openid, member_of)
VALUES (2026031, '张小家属', '210102201505060021', '女', '2015-05-06', '13800000031', 'wx_openid_031', 2026001);

-- 6. 未来 14 天 × 4 时段，每时段 5 人；首日首时段余 1、次时段已满
INSERT INTO t_time_slot (exam_date, time_range, capacity, used)
WITH RECURSIVE d(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM d WHERE n < 14),
              t(k) AS (SELECT 1 UNION ALL SELECT k + 1 FROM t WHERE k < 4)
SELECT DATE_ADD(CURDATE(), INTERVAL n DAY),
       ELT(k, '上午 08:00-09:00','上午 09:00-10:00','下午 13:30-14:30','下午 14:30-15:30'),
       5,
       IF(n = 1 AND k = 1, 4, IF(n = 1 AND k = 2, 5, 0))
FROM d CROSS JOIN t;

-- 7. 5 张种子预约单（3 待体检 / 1 已完成 / 1 已取消）
INSERT INTO t_appointment (id, patient_id, package_id, extra_item_ids, exam_date, time_slot, status, total_price, created_at) VALUES
(10001, 2026001, 1,  '[]', DATE_ADD(CURDATE(), INTERVAL 1 DAY),  '上午 08:00-09:00', '待体检', 287.00,  CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY), ' 09:00:00')),
(10002, 2026003, 3,  '[]', DATE_ADD(CURDATE(), INTERVAL 2 DAY),  '下午 13:30-14:30', '待体检', 463.00,  CONCAT(DATE_ADD(CURDATE(), INTERVAL 2 DAY), ' 09:00:00')),
(10003, 2026005, 5,  '[]', DATE_ADD(CURDATE(), INTERVAL 3 DAY),  '下午 14:30-15:30', '待体检', 639.00,  CONCAT(DATE_ADD(CURDATE(), INTERVAL 3 DAY), ' 09:00:00')),
(10004, 2026007, 7,  '[]', DATE_SUB(CURDATE(), INTERVAL 3 DAY),  '上午 08:00-09:00', '已完成', 815.00,  CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 09:00:00')),
(10005, 2026009, 9,  '[]', DATE_SUB(CURDATE(), INTERVAL 2 DAY),  '上午 09:00-10:00', '已取消', 991.00,  CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 09:00:00'));

-- 8. 5 条危急值规则
INSERT INTO t_critical_rule (id, item_name, low_value, high_value, message) VALUES
(1, '收缩压',    90,  180, '血压达到危急值，请立即复核并通知总检医生'),
(2, '空腹血糖',  2.8, 16.7, '血糖达到危急值，建议立即复查并临床干预'),
(3, '血红蛋白',  60,  200, '血红蛋白达到危急值，请立即复核'),
(4, '肌酐',      20,  450, '肌酐达到危急值，提示肾功能异常'),
(5, '谷丙转氨酶', 5,   400, '转氨酶达到危急值，请结合临床');

-- 9. 患者 2026002 的 3 次历史已发布体检记录
INSERT INTO t_exam_record (id, appointment_id, patient_id, exam_date, status, dept_progress, created_at)
WITH RECURSIVE k(n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM k WHERE n < 2)
SELECT CONCAT('TJ', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), '%Y%m%d'), LPAD(n + 1, 3, '0')),
       0, 2026002, DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), '已发布',
       '{"内科":10,"外科":10,"检验科":10,"影像科":10,"五官科":10,"心电科":10}',
       CONCAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), ' 08:30:00')
FROM k;

-- 10. 3 份历史已发布报告（报告编号 5001~5003）
INSERT INTO t_report (id, record_id, patient_id, summary, conclusion, advice, version, status, audit_doctor_id, audit_time, publish_time)
WITH RECURSIVE k(n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM k WHERE n < 2)
SELECT 5001 + n,
       CONCAT('TJ', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), '%Y%m%d'), LPAD(n + 1, 3, '0')),
       2026002,
       '各科室检查已完成，主要指标基本正常，详见结论。',
       '本次体检未见重大异常，建议保持规律作息与均衡饮食。',
       '1. 每年定期体检一次；\n2. 适度运动，控制体重；\n3. 如有不适及时就诊。',
       1, '已发布', 7,
       CONCAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), ' 15:00:00'),
       CONCAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), ' 16:00:00')
FROM k;

-- 11. 每份历史报告 12 项结果明细（BR-10 / FR-13 历史对比）
INSERT INTO t_result_detail (record_id, item_id, value, flag, doctor_id, checked_at)
WITH RECURSIVE k(n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM k WHERE n < 2),
              i(item_id) AS (SELECT 1 UNION ALL SELECT item_id + 1 FROM i WHERE item_id < 12)
SELECT CONCAT('TJ', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), '%Y%m%d'), LPAD(n + 1, 3, '0')),
       item_id,
       FORMAT((SELECT ref_low FROM t_check_item WHERE id = item_id) +
              ((SELECT ref_high - ref_low FROM t_check_item WHERE id = item_id)) * (0.4 + n * 0.1), 1),
       '正常',
       1 + (item_id % 6),
       CONCAT(DATE_SUB(CURDATE(), INTERVAL 90 * (n + 1) DAY), ' 10:00:00')
FROM k CROSS JOIN i;

-- 12. 初始化操作日志
INSERT INTO t_operation_log (operator, action, target, detail)
VALUES ('system', '初始化', '演示数据', '载入 12 套餐 / 120 项目 / 30 患者 / 10 医生账号 / 3 份历史报告');
