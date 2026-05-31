-- 首次体验用示例数据（可选执行）
-- 前置：先执行 docs/数据库设计.sql

USE school_parent;

INSERT INTO schools (id, school_code, school_name, school_type, status)
VALUES (1, 'SCH001', '示例实验小学', 'primary', 1)
ON DUPLICATE KEY UPDATE school_name = VALUES(school_name);

INSERT INTO grades (school_id, grade_name, grade_level, academic_year, status)
VALUES (1, '一年级', 1, '2025-2026', 1)
ON DUPLICATE KEY UPDATE grade_name = VALUES(grade_name);

INSERT INTO classes (school_id, grade_id, class_name, class_no, status)
SELECT 1, g.id, '1班', 'C101', 1
FROM grades g
WHERE g.school_id = 1 AND g.grade_name = '一年级' AND g.academic_year = '2025-2026'
ON DUPLICATE KEY UPDATE class_name = VALUES(class_name);

INSERT INTO users (school_id, user_no, real_name, mobile, password_hash, status)
VALUES
  (1, 'T1001', '李老师', '13800000001', '$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G', 1),
  (1, 'P1001', '王家长', '13800000002', '$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G', 1),
  (1, 'A1001', '管理员', '13800000003', '$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G', 1)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);

INSERT INTO user_roles (user_id, role_id, scope_type, scope_id)
SELECT u.id, r.id, 'school', 1
FROM users u
JOIN roles r ON r.role_code = 'homeroom_teacher'
WHERE u.mobile = '13800000001'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO user_roles (user_id, role_id, scope_type, scope_id)
SELECT u.id, r.id, 'school', 1
FROM users u
JOIN roles r ON r.role_code = 'parent'
WHERE u.mobile = '13800000002'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO user_roles (user_id, role_id, scope_type, scope_id)
SELECT u.id, r.id, 'school', 1
FROM users u
JOIN roles r ON r.role_code = 'school_admin'
WHERE u.mobile = '13800000003'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO students (school_id, class_id, student_no, student_name, gender, status)
SELECT 1, c.id, 'S1001', '王小明', 'male', 'active'
FROM classes c
WHERE c.school_id = 1 AND c.class_name = '1班'
ON DUPLICATE KEY UPDATE student_name = VALUES(student_name);

INSERT INTO student_guardians (student_id, guardian_user_id, relation_type, is_primary, verified_status)
SELECT s.id, u.id, 'father', 1, 'approved'
FROM students s
JOIN users u ON u.mobile = '13800000002'
WHERE s.student_no = 'S1001'
ON DUPLICATE KEY UPDATE verified_status = VALUES(verified_status);

UPDATE classes c
JOIN users u ON u.mobile = '13800000001'
SET c.homeroom_teacher_id = u.id
WHERE c.school_id = 1 AND c.class_name = '1班';

-- 教师-班级-科目关联（家校沟通联系人列表需要）
INSERT INTO teacher_class_subjects (teacher_user_id, class_id, subject_name)
SELECT (SELECT id FROM users WHERE mobile = '13800000001'), c.id, '语文'
FROM classes c WHERE c.school_id = 1 AND c.class_name = '1班'
ON DUPLICATE KEY UPDATE subject_name = VALUES(subject_name);

INSERT INTO teacher_class_subjects (teacher_user_id, class_id, subject_name)
SELECT (SELECT id FROM users WHERE mobile = '13800000001'), c.id, '数学'
FROM classes c WHERE c.school_id = 1 AND c.class_name = '1班'
ON DUPLICATE KEY UPDATE subject_name = VALUES(subject_name);

-- ==================== 家校沟通示例数据 ====================

-- 1. 创建会话（李老师 ↔ 王家长，关于王小明）
INSERT INTO message_conversations (school_id, student_id, parent_user_id, teacher_user_id, status, last_message_at, created_at, updated_at)
SELECT
    1,
    (SELECT id FROM students WHERE student_no = 'S1001'),
    (SELECT id FROM users WHERE mobile = '13800000002'),
    (SELECT id FROM users WHERE mobile = '13800000001'),
    'active', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), NOW()
ON DUPLICATE KEY UPDATE status = 'active', updated_at = NOW();

-- 2. 插入历史消息记录
SET @conv_id = (SELECT id FROM message_conversations WHERE student_id = (SELECT id FROM students WHERE student_no = 'S1001') AND parent_user_id = (SELECT id FROM users WHERE mobile = '13800000002'));
SET @teacher_id = (SELECT id FROM users WHERE mobile = '13800000001');
SET @parent_id = (SELECT id FROM users WHERE mobile = '13800000002');

-- 老师发起的第一条消息
INSERT INTO message_records (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, read_at, delivery_status)
VALUES (@conv_id, @teacher_id, @parent_id, 'text', '王家长您好，我是王小明的班主任李老师。想跟您沟通一下孩子最近的学习情况。', 0, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), 'delivered');

-- 家长回复
INSERT INTO message_records (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, read_at, delivery_status)
VALUES (@conv_id, @parent_id, @teacher_id, 'text', '李老师好！感谢您对孩子的关心。小明最近在学校表现怎么样？', 0, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), 'delivered');

-- 老师回复
INSERT INTO message_records (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, read_at, delivery_status)
VALUES (@conv_id, @teacher_id, @parent_id, 'text', '小明上课听讲很认真，数学进步明显。不过语文的阅读量还需要加强，建议每天回家读20分钟课外书。', 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), 'delivered');

-- 家长回复
INSERT INTO message_records (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, read_at, delivery_status)
VALUES (@conv_id, @parent_id, @teacher_id, 'text', '好的，谢谢李老师的建议！我们一定配合，每天督促他阅读。', 0, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), 'delivered');

-- 老师发紧急通知
INSERT INTO message_records (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, read_at, delivery_status)
VALUES (@conv_id, @teacher_id, @parent_id, 'text', '【紧急提醒】明天学校有消防演练，请提醒小明穿运动鞋到校，谢谢配合！', 1, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, 'delivered');

-- 系统消息
INSERT INTO message_records (conversation_id, sender_user_id, receiver_user_id, message_type, message_content, is_urgent, sent_at, read_at, delivery_status)
VALUES (@conv_id, @teacher_id, @parent_id, 'system', '会话已创建，双方可在此沟通学生的学习和在校情况。', 0, DATE_SUB(NOW(), INTERVAL 3 DAY), NULL, 'delivered');

-- 更新最后消息时间
UPDATE message_conversations SET last_message_at = (SELECT MAX(sent_at) FROM message_records WHERE conversation_id = @conv_id) WHERE id = @conv_id;
