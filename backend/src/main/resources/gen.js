// Compact data generator - writes SQL to stdout
const SURNAMES = ['王','李','张','刘','陈','杨','赵','黄','周','吴','徐','孙','胡','朱','高','林','何','郭','马','罗','梁','宋','郑','谢','韩','唐','冯','于','董','萧','程','曹','袁','邓','许','傅','沈','曾','彭','吕'];
const M_NAMES = ['浩宇','子轩','浩然','雨泽','宇轩','文博','一鸣','天佑','俊杰','志远','明哲','伟诚','鹏飞','思远','浩轩','嘉懿','煜城','烨霖','鸿涛','明辉','志豪','文昊','睿渊','博文','弘文','哲瀚','鑫磊','晟睿','致远','健雄','泽洋','弘毅','瀚文','志强','俊熙','烨华','冠宇','昊然','睿智','立轩','旭尧','振宇','鹏涛','文彦','皓轩','建辉','景行','乐天','明杰','思源','天磊','伟祺','修杰','炎彬','阳辉','英豪'];
const F_NAMES = ['诗涵','欣怡','梓涵','雨桐','语嫣','思雨','梦琪','雅琪','静怡','梓萱','婉婷','晓雪','佳琪','思颖','雨晴','乐瑶','芷若','若溪','语蝶','怡然','雪婷','涵蕾','紫萱','妙彤','慧妍','晓彤','芸熙','雨霏','欣妍','悦然','梦洁','清雅','芳华','欣悦','雅馨','安琪','沛玲','婉仪','悦心','思涵','曼琳','晓萌','姝涵','若兰','灵溪','佩瑶','子萱','丹妮','明美','书瑶','悦彤','晨萱','韵涵','依诺','雨萱','可馨'];
function P(a){return a[Math.floor(Math.random()*a.length)];}
function R(m,M){return Math.floor(Math.random()*(M-m+1))+m;}
const USED=new Set();
const STUDENTS=[];
for(let g=1;g<=6;g++){let gn=['一','二','三','四','五','六'][g-1]+'年级';
 for(let c=1;c<=4;c++)for(let i=1;i<=30;i++){
  let gen=Math.random()<0.52?'male':'female',sn=P(SURNAMES),gnm,at=0;
  do{gnm=gen==='male'?P(M_NAMES):P(F_NAMES);at++;}while(USED.has(sn+gnm)&&at<50);
  USED.add(sn+gnm);let n=sn+gnm,by=2019-g+R(-1,1);
  STUDENTS.push({g,c,gn,sno:'S2025'+String(g*10000+c*100+i).padStart(9,'0'),name:n,gen,bd:by+'-'+String(R(1,12)).padStart(2,'0')+'-'+String(R(1,28)).padStart(2,'0')});
}}

console.log("USE school_parent;");
// Grades
for(let g=1;g<=6;g++){let gn=['一年级','二年级','三年级','四年级','五年级','六年级'][g-1];
 console.log(`INSERT INTO grades (school_id,grade_name,grade_level,academic_year,status,created_at,updated_at) VALUES (1,'${gn}',${g},'2025-2026',1,NOW(),NOW()) ON DUPLICATE KEY UPDATE grade_name=VALUES(grade_name);`);}
// Teachers
const TR=[['T2001','陈志远','13800000101','homeroom_teacher'],['T2002','赵丽华','13800000102','homeroom_teacher'],['T2003','孙明辉','13800000103','homeroom_teacher'],['T2004','张慧芳','13800000104','homeroom_teacher'],['T2005','刘建平','13800000105','homeroom_teacher'],['T2006','黄美玲','13800000106','homeroom_teacher'],['T2007','周文博','13800000107','subject_teacher'],['T2008','吴晓燕','13800000108','subject_teacher'],['T2009','郑国栋','13800000109','subject_teacher'],['T2010','杨丽娟','13800000110','subject_teacher']];
TR.forEach(t=>{
 console.log(`INSERT INTO users (school_id,user_no,real_name,mobile,password_hash,status,created_at,updated_at) VALUES (1,'${t[0]}','${t[1]}','${t[2]}','$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G',1,NOW(),NOW()) ON DUPLICATE KEY UPDATE real_name=VALUES(real_name);`);
 console.log(`INSERT INTO user_roles (user_id,role_id,scope_type,scope_id) SELECT u.id,r.id,'school',1 FROM users u JOIN roles r ON r.role_code='${t[3]}' WHERE u.mobile='${t[2]}' ON DUPLICATE KEY UPDATE role_id=VALUES(role_id);`);
});
// Classes
for(let g=1;g<=6;g++){let gn=['一年级','二年级','三年级','四年级','五年级','六年级'][g-1],ti=(g-1)%6;
 for(let c=1;c<=4;c++){
  console.log(`INSERT INTO classes (school_id,grade_id,class_name,class_no,homeroom_teacher_id,status,created_at,updated_at) SELECT 1,gr.id,'${c}班','C${g}0${c}',u.id,1,NOW(),NOW() FROM grades gr,users u WHERE gr.school_id=1 AND gr.grade_name='${gn}' AND u.mobile='${TR[ti][2]}' ON DUPLICATE KEY UPDATE homeroom_teacher_id=VALUES(homeroom_teacher_id);`);
}}
// Students
STUDENTS.forEach(s=>{
 console.log(`INSERT INTO students (school_id,class_id,student_no,student_name,gender,birthday,enrollment_date,status,created_at,updated_at) SELECT 1,cl.id,'${s.sno}','${s.name}','${s.gen}','${s.bd}','2025-09-01','active',NOW(),NOW() FROM classes cl JOIN grades gr ON gr.id=cl.grade_id WHERE cl.school_id=1 AND cl.class_no='C${s.g}0${s.c}' AND gr.grade_name='${s.gn}' ON DUPLICATE KEY UPDATE student_name=VALUES(student_name);`);
});
// Parents for first 60 students
for(let i=0;i<60;i++){let s=STUDENTS[i],pn='P'+String(5001+i),pname=P(SURNAMES)+P(['建国','建华','志强','秀英','桂兰','玉珍','建军','卫东','志明','美华']),mob='139'+String(80000001+i);
 console.log(`INSERT INTO users (school_id,user_no,real_name,mobile,password_hash,status,created_at,updated_at) VALUES (1,'${pn}','${pname}','${mob}','$2a$10$djW0JSEK9Eg4nM8hw.8QfearTiY6fQjD8W5D4vNtkYJ1D2R7e2g8G',1,NOW(),NOW()) ON DUPLICATE KEY UPDATE real_name=VALUES(real_name);`);
 console.log(`INSERT INTO user_roles (user_id,role_id,scope_type,scope_id) SELECT u.id,r.id,'school',1 FROM users u JOIN roles r ON r.role_code='parent' WHERE u.mobile='${mob}' ON DUPLICATE KEY UPDATE role_id=VALUES(role_id);`);
 console.log(`INSERT INTO student_guardians (student_id,guardian_user_id,relation_type,is_primary,verified_status,created_at,updated_at) SELECT s2.id,u.id,'${['father','mother'][i%2]}',1,'approved',NOW(),NOW() FROM students s2,users u WHERE s2.student_no='${s.sno}' AND u.mobile='${mob}' ON DUPLICATE KEY UPDATE verified_status=VALUES(verified_status);`);
}
console.error("Done: " + STUDENTS.length + " students, " + TR.length + " teachers, 60 parents");
