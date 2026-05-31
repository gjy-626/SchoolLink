// Run with: node generate-test-data.js | mysql -u root -p123456 school_parent --default-character-set=utf8mb4
// Generates: 6 grades, 24 classes, ~10 teachers, 720 students

const SURNAMES = [
  '王','李','张','刘','陈','杨','赵','黄','周','吴',
  '徐','孙','胡','朱','高','林','何','郭','马','罗',
  '梁','宋','郑','谢','韩','唐','冯','于','董','萧',
  '程','曹','袁','邓','许','傅','沈','曾','彭','吕',
];

const MALE_NAMES = [
  '浩宇','子轩','浩然','雨泽','宇轩','文博','一鸣','天佑',
  '俊杰','志远','明哲','伟诚','鹏飞','思远','浩轩','嘉懿',
  '煜城','烨霖','鸿涛','明辉','志豪','文昊','睿渊','博文',
  '弘文','哲瀚','鑫磊','晟睿','致远','健雄','泽洋','弘毅',
  '瀚文','志强','俊熙','烨华','冠宇','昊然','睿智','立轩',
  '旭尧','振宇','鹏涛','文彦','皓轩','建辉','景行','乐天',
  '明杰','思源','天磊','伟祺','修杰','炎彬','阳辉','英豪',
];

const FEMALE_NAMES = [
  '诗涵','欣怡','梓涵','雨桐','语嫣','思雨','梦琪','雅琪',
  '静怡','梓萱','婉婷','晓雪','佳琪','思颖','雨晴','乐瑶',
  '芷若','若溪','语蝶','怡然','雪婷','涵蕾','紫萱','妙彤',
  '慧妍','晓彤','芸熙','雨霏','欣妍','悦然','梦洁','清雅',
  '芳华','欣悦','雅馨','安琪','沛玲','婉仪','悦心','思涵',
  '曼琳','晓萌','姝涵','若兰','灵溪','佩瑶','子萱','丹妮',
  '明美','书瑶','悦彤','晨萱','韵涵','依诺','雨萱','可馨',
];

function pick(arr) { return arr[Math.floor(Math.random() * arr.length)]; }
function rand(min, max) { return Math.floor(Math.random() * (max - min + 1)) + min; }

// Students
const students = [];
const usedNames = new Set();

for (let grade = 1; grade <= 6; grade++) {
  const gradeName = ['一','二','三','四','五','六'][grade-1] + '年级';
  for (let classNo = 1; classNo <= 4; classNo++) {
    for (let i = 1; i <= 30; i++) {
      const gender = Math.random() < 0.52 ? 'male' : 'female';
      const surname = pick(SURNAMES);
      let given;
      let attempts = 0;
      do {
        given = gender === 'male' ? pick(MALE_NAMES) : pick(FEMALE_NAMES);
        attempts++;
      } while (usedNames.has(surname + given) && attempts < 50);
      const fullName = surname + given;
      usedNames.add(fullName);

      const birthYear = 2019 - grade + rand(-1, 1); // grade 1 ≈ 6-7 years old → born ~2019-2013

      students.push({
        grade, classNo, gradeName, studentNo: `S2025${String(grade*10000 + classNo*100 + i)}`,
        name: fullName, gender,
        birthday: `${birthYear}-${String(rand(1,12)).padStart(2,'0')}-${String(rand(1,28)).padStart(2,'0')}`,
      });
    }
  }
}

// Generate SQL
console.log("-- ==================== 自动生成测试数据 ====================");
console.log("USE school_parent;\n");

// Grades
console.log("-- 年级");
const academicYear = '2025-2026';
for (let g = 1; g <= 6; g++) {
  const gname = ['一年级','二年级','三年级','四年级','五年级','六年级'][g-1];
  console.log(`INSERT INTO grades (school_id, grade_name, grade_level, academic_year, status, created_at, updated_at)
VALUES (1, '${gname}', ${g}, '${academicYear}', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE grade_name = VALUES(grade_name);`);
}

// Teachers
console.log("\n-- 教师用户");
const teachers = [
  { no: 'T2001', name: '陈志远', mobile: '13800000101', role: 'homeroom_teacher' },
  { no: 'T2002', name: '赵丽华', mobile: '13800000102', role: 'homeroom_teacher' },
  { no: 'T2003', name: '孙明辉', mobile: '13800000103', role: 'homeroom_teacher' },
  { no: 'T2004', name: '张慧芳', mobile: '13800000104', role: 'homeroom_teacher' },
  { no: 'T2005', name: '刘建平', mobile: '13800000105', role: 'homeroom_teacher' },
  { no: 'T2006', name: '黄美玲', mobile: '13800000106', role: 'homeroom_teacher' },
  { no: 'T2007', name: '周文博', mobile: '13800000107', role: 'subject_teacher' },
  { no: 'T2008', name: '吴晓燕', mobile: '13800000108', role: 'subject_teacher' },
  { no: 'T2009', name: '郑国栋', mobile: '13800000109', role: 'subject_teacher' },
  { no: 'T2010', name: '杨丽娟', mobile: '13800000110', role: 'subject_teacher' },
];
for (const t of teachers) {
  console.log(`INSERT INTO users (school_id, user_no, real_name, mobile, password_hash, status, created_at, updated_at)
VALUES (1, '${t.no}', '${t.name}', '${t.mobile}', '$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);`);
}

// Teacher roles
console.log("\n-- 教师角色");
for (const t of teachers) {
  console.log(`INSERT INTO user_roles (user_id, role_id, scope_type, scope_id)
SELECT u.id, r.id, 'school', 1
FROM users u JOIN roles r ON r.role_code = '${t.role}'
WHERE u.mobile = '${t.mobile}'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);`);
}

// Classes (with homeroom teachers)
console.log("\n-- 班级");
for (let g = 1; g <= 6; g++) {
  const gname = ['一年级','二年级','三年级','四年级','五年级','六年级'][g-1];
  for (let c = 1; c <= 4; c++) {
    const teacherIdx = (g - 1) % teachers.filter(t => t.role === 'homeroom_teacher').length;
    const hrTeacher = teachers.filter(t => t.role === 'homeroom_teacher')[teacherIdx];
    console.log(`INSERT INTO classes (school_id, grade_id, class_name, class_no, homeroom_teacher_id, status, created_at, updated_at)
SELECT 1, g.id, '${c}班', 'C${g}0${c}', u.id, 1, NOW(), NOW()
FROM grades g, users u
WHERE g.school_id = 1 AND g.grade_name = '${gname}' AND g.academic_year = '${academicYear}'
  AND u.mobile = '${hrTeacher.mobile}'
ON DUPLICATE KEY UPDATE homeroom_teacher_id = VALUES(homeroom_teacher_id);`);
  }
}

// Teacher-Class-Subjects
console.log("\n-- 教师授课关联");
const subjects = ['语文','数学','英语','科学','道德与法治','体育','音乐','美术'];
for (const t of teachers) {
  const subj = subjects[teachers.indexOf(t) % subjects.length];
  for (let g = 1; g <= 6; g++) {
    const gname = ['一年级','二年级','三年级','四年级','五年级','六年级'][g-1];
    for (let c = 1; c <= 4; c++) {
      if (Math.random() < 0.25) continue; // not every teacher teaches every class
      console.log(`INSERT INTO teacher_class_subjects (teacher_user_id, class_id, subject_name)
SELECT u.id, cl.id, '${subj}'
FROM users u
JOIN classes cl ON cl.class_no = 'C${g}0${c}'
JOIN grades gr ON gr.id = cl.grade_id AND gr.grade_name = '${gname}'
WHERE u.mobile = '${t.mobile}'
ON DUPLICATE KEY UPDATE subject_name = VALUES(subject_name);`);
  }
}

// Students
console.log("\n-- 学生 (共" + students.length + "人)");
for (const s of students) {
  const genderVal = s.gender === 'male' ? "'male'" : "'female'";
  console.log(`INSERT INTO students (school_id, class_id, student_no, student_name, gender, birthday, enrollment_date, status, created_at, updated_at)
SELECT 1, cl.id, '${s.studentNo}', '${s.name}', ${genderVal}, '${s.birthday}', '2025-09-01', 'active', NOW(), NOW()
FROM classes cl
JOIN grades gr ON gr.id = cl.grade_id
WHERE cl.school_id = 1 AND cl.class_no = 'C${s.grade}0${s.classNo}' AND gr.grade_name = '${s.gradeName}'
ON DUPLICATE KEY UPDATE student_name = VALUES(student_name);`);
  if (students.indexOf(s) % 100 === 99) console.error(`  ... generated ${students.indexOf(s) + 1}/${students.length}`);
}

// Parents (for first 20 students, create parent accounts)
console.log("\n-- 示例家长");
for (let i = 0; i < 20; i++) {
  const s = students[i];
  const parentNo = 'P' + (2001 + i);
  const parentName = pick(SURNAMES) + pick(['建国','建华','志强','秀英','桂兰','玉珍','建军','卫东']);
  const mobile = '139' + String(10000001 + i);
  console.log(`INSERT INTO users (school_id, user_no, real_name, mobile, password_hash, status, created_at, updated_at)
VALUES (1, '${parentNo}', '${parentName}', '${mobile}', '$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);`);
  console.log(`INSERT INTO user_roles (user_id, role_id, scope_type, scope_id)
SELECT u.id, r.id, 'school', 1 FROM users u JOIN roles r ON r.role_code = 'parent' WHERE u.mobile = '${mobile}'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);`);
  const relation = ['father','mother','father','mother'][i % 4];
  console.log(`INSERT INTO student_guardians (student_id, guardian_user_id, relation_type, is_primary, verified_status, created_at, updated_at)
SELECT s.id, u.id, '${relation}', 1, 'approved', NOW(), NOW()
FROM students s, users u
WHERE s.student_no = '${s.studentNo}' AND u.mobile = '${mobile}'
ON DUPLICATE KEY UPDATE verified_status = VALUES(verified_status);`);
}

console.log("\n-- DONE");
