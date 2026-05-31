<template>
  <div class="page-container">
    <h1 class="page-title">用户管理</h1>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <!-- ==================== 用户管理 Tab ==================== -->
      <el-tab-pane label="用户管理" name="users">
        <div class="toolbar">
          <div class="toolbar-left">
            <el-input v-model="userFilter.keyword" placeholder="搜索姓名/手机号" clearable style="width: 200px" @input="onUserSearch" />
            <el-select v-model="userFilter.role" placeholder="按角色筛选" clearable style="width: 160px" @change="loadUsers">
              <el-option label="管理员" value="school_admin" />
              <el-option label="班主任" value="homeroom_teacher" />
              <el-option label="任课教师" value="subject_teacher" />
              <el-option label="家长" value="parent" />
            </el-select>
            <el-select v-model="userFilter.status" placeholder="按状态筛选" clearable style="width: 140px" @change="loadUsers">
              <el-option label="启用" :value="1" />
              <el-option label="禁用" :value="0" />
            </el-select>
          </div>
          <el-button type="primary" @click="openUserDialog(null)">
            <el-icon><Plus /></el-icon>
            添加用户
          </el-button>
        </div>

        <el-table :data="users" v-loading="userLoading" border stripe>
          <el-table-column prop="user_no" label="编号" width="100" />
          <el-table-column prop="real_name" label="姓名" width="120" />
          <el-table-column prop="mobile" label="手机号" width="140" />
          <el-table-column label="角色" width="120">
            <template #default="{ row }">{{ roleLabel(row.role_code) }}</template>
          </el-table-column>
          <el-table-column prop="gender" label="性别" width="80">
            <template #default="{ row }">{{ row.gender === 'male' ? '男' : row.gender === 'female' ? '女' : '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                {{ row.status === 1 ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="created_at" label="创建时间" width="160" :formatter="fmtDate" />
          <el-table-column label="操作" min-width="160" fixed="right">
            <template #default="{ row }">
              <el-button size="small" @click="openUserDialog(row)">编辑</el-button>
              <el-button v-if="row.status === 1" size="small" type="warning" @click="toggleUser(row, 0)">禁用</el-button>
              <el-button v-else size="small" type="success" @click="toggleUser(row, 1)">启用</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap" v-if="userTotal > 0">
          <el-pagination
            v-model:current-page="userFilter.page"
            :page-size="userFilter.pageSize"
            :page-sizes="[10, 20, 50]"
            :total="userTotal"
            layout="total, sizes, prev, pager, next"
            @size-change="loadUsers"
            @current-change="loadUsers"
          />
        </div>
      </el-tab-pane>

      <!-- ==================== 学生管理 Tab ==================== -->
      <el-tab-pane label="学生管理" name="students">
        <div class="toolbar">
          <div class="toolbar-left">
            <el-input v-model="studentFilter.studentName" placeholder="搜索学生姓名" clearable style="width: 180px" @input="onStudentSearch" />
            <el-input v-model="studentFilter.teacherName" placeholder="搜索教师姓名" clearable style="width: 180px" @input="onStudentSearch" />
            <el-select v-model="studentFilter.classId" placeholder="按班级筛选" clearable style="width: 200px" @change="loadStudents">
              <el-option v-for="c in classes" :key="c.id" :label="c.grade_name + c.class_name" :value="c.id" />
            </el-select>
            <el-select v-model="studentFilter.status" placeholder="按状态筛选" clearable style="width: 120px" @change="loadStudents">
              <el-option label="在读" value="active" />
              <el-option label="已毕业" value="graduated" />
              <el-option label="已转学" value="transferred" />
            </el-select>
          </div>
          <el-button type="primary" @click="openStudentDialog(null)">
            <el-icon><Plus /></el-icon>
            录入学生
          </el-button>
        </div>

        <el-table :data="students" v-loading="studentLoading" border stripe>
          <el-table-column prop="student_no" label="学号" width="100" />
          <el-table-column prop="student_name" label="姓名" width="100" />
          <el-table-column label="班级" width="150">
            <template #default="{ row }">{{ row.grade_name }}{{ row.class_name }}</template>
          </el-table-column>
          <el-table-column label="性别" width="70">
            <template #default="{ row }">{{ row.gender === 'male' ? '男' : row.gender === 'female' ? '女' : '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="statusType(row.status)" size="small">{{ row.status === 'active' ? '在读' : row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="guardians" label="监护人" min-width="140" />
          <el-table-column prop="created_at" label="创建时间" width="160" :formatter="fmtDate" />
          <el-table-column label="操作" min-width="200" fixed="right">
            <template #default="{ row }">
              <el-button size="small" @click="openStudentDialog(row)">编辑</el-button>
              <el-button size="small" type="info" @click="openGuardianDialog(row)">监护人</el-button>
              <el-button v-if="row.status === 'active'" size="small" type="warning" @click="setStudentStatus(row, 'graduated')">毕业</el-button>
              <el-button v-if="row.status === 'active'" size="small" type="danger" @click="setStudentStatus(row, 'transferred')">转学</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap" v-if="studentTotal > 0">
          <el-pagination
            v-model:current-page="studentFilter.page"
            :page-size="studentFilter.pageSize"
            :page-sizes="[10, 20, 50]"
            :total="studentTotal"
            layout="total, sizes, prev, pager, next"
            @size-change="loadStudents"
            @current-change="loadStudents"
          />
        </div>
      </el-tab-pane>

      <!-- ==================== 班级管理 Tab ==================== -->
      <el-tab-pane label="班级管理" name="classes">
        <el-tabs v-model="classSubTab" type="card">
          <!-- 年级列表 -->
          <el-tab-pane label="年级列表" name="grades">
            <div style="margin-bottom: 16px;">
              <el-button type="primary" @click="openGradeDialog(null)">
                <el-icon><Plus /></el-icon>
                添加年级
              </el-button>
            </div>
            <el-table :data="grades" v-loading="gradeLoading" border stripe>
              <el-table-column prop="grade_name" label="年级名称" width="150" />
              <el-table-column prop="grade_level" label="级别" width="100" />
              <el-table-column prop="academic_year" label="学年" width="120" />
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                    {{ row.status === 1 ? '启用' : '禁用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" min-width="200">
                <template #default="{ row }">
                  <el-button size="small" @click="openGradeDialog(row)">编辑</el-button>
                  <el-button v-if="row.status === 1" size="small" type="warning" @click="toggleGrade(row, 0)">禁用</el-button>
                  <el-button v-else size="small" type="success" @click="toggleGrade(row, 1)">启用</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <!-- 班级列表 -->
          <el-tab-pane label="班级列表" name="classList">
            <div style="margin-bottom: 16px;">
              <el-button type="primary" @click="openClassDialog(null)">
                <el-icon><Plus /></el-icon>
                添加班级
              </el-button>
            </div>
            <el-table :data="allClasses" v-loading="classLoading" border stripe>
              <el-table-column prop="class_name" label="班级名称" width="120" />
              <el-table-column prop="class_no" label="班级编号" width="120" />
              <el-table-column label="所属年级" width="150">
                <template #default="{ row }">{{ row.grade_name }}（{{ row.grade_level }}年级）</template>
              </el-table-column>
              <el-table-column label="班主任" width="120">
                <template #default="{ row }">{{ row.homeroom_teacher_name || '-' }}</template>
              </el-table-column>
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                    {{ row.status === 1 ? '启用' : '禁用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" min-width="200">
                <template #default="{ row }">
                  <el-button size="small" @click="openClassDialog(row)">编辑</el-button>
                  <el-button v-if="row.status === 1" size="small" type="warning" @click="toggleClass(row, 0)">禁用</el-button>
                  <el-button v-else size="small" type="success" @click="toggleClass(row, 1)">启用</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </el-tab-pane>
    </el-tabs>

    <!-- ==================== 用户对话框 ==================== -->
    <el-dialog v-model="showUserDialog" :title="editingUser ? '编辑用户' : '添加用户'" width="520px" :close-on-click-modal="false">
      <el-form :model="userForm" label-width="80px">
        <el-form-item label="姓名">
          <el-input v-model="userForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="userForm.mobile" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item v-if="!editingUser" label="密码">
          <el-input v-model="userForm.password" placeholder="默认密码 123456" show-password />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="userForm.roleCode" placeholder="请选择角色" style="width: 100%">
            <el-option label="管理员" value="school_admin" />
            <el-option label="班主任" value="homeroom_teacher" />
            <el-option label="任课教师" value="subject_teacher" />
            <el-option label="家长" value="parent" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showUserDialog = false">取消</el-button>
        <el-button type="primary" @click="saveUser" :loading="savingUser">保存</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 学生对话框 ==================== -->
    <el-dialog v-model="showStudentDialog" :title="editingStudent ? '编辑学生' : '录入学生'" width="520px" :close-on-click-modal="false">
      <el-form :model="studentForm" label-width="80px">
        <el-form-item label="姓名">
          <el-input v-model="studentForm.studentName" placeholder="请输入学生姓名" />
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="studentForm.classId" placeholder="请选择班级" style="width: 100%">
            <el-option v-for="c in classes" :key="c.id" :label="c.grade_name + c.class_name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="studentForm.gender">
            <el-radio value="male">男</el-radio>
            <el-radio value="female">女</el-radio>
            <el-radio value="unknown">未知</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="生日">
          <el-date-picker v-model="studentForm.birthday" type="date" placeholder="选择生日" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="入学日期">
          <el-date-picker v-model="studentForm.enrollmentDate" type="date" placeholder="选择入学日期" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showStudentDialog = false">取消</el-button>
        <el-button type="primary" @click="saveStudent" :loading="savingStudent">保存</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 监护人对话框 ==================== -->
    <el-dialog v-model="showGuardianDialog" title="管理监护人" width="560px" :close-on-click-modal="false">
      <el-table v-if="guardianStudent" :data="guardians" border>
        <el-table-column prop="real_name" label="姓名" width="120" />
        <el-table-column prop="mobile" label="手机号" width="140" />
        <el-table-column label="关系" width="100">
          <template #default="{ row }">{{ relationLabel(row.relation_type) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button size="small" type="danger" @click="removeGuardianHandler(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-divider />

      <el-form :model="guardianForm" label-width="80px" inline>
        <el-form-item label="选择家长">
          <el-select v-model="guardianForm.userId" placeholder="请选择家长" filterable style="width: 200px">
            <el-option v-for="p in parentUsers" :key="p.id" :label="p.real_name + ' (' + p.mobile + ')'" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关系">
          <el-select v-model="guardianForm.relationType" style="width: 120px">
            <el-option label="父亲" value="father" />
            <el-option label="母亲" value="mother" />
            <el-option label="祖辈" value="grandparent" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="addGuardianHandler" :loading="addingGuardian">添加</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>

    <!-- ==================== 年级对话框 ==================== -->
    <el-dialog v-model="showGradeDialog" :title="editingGrade ? '编辑年级' : '添加年级'" width="460px" :close-on-click-modal="false">
      <el-form :model="gradeForm" label-width="80px">
        <el-form-item label="年级名称">
          <el-input v-model="gradeForm.gradeName" placeholder="如：一年级" />
        </el-form-item>
        <el-form-item label="级别">
          <el-input-number v-model="gradeForm.gradeLevel" :min="1" :max="12" />
        </el-form-item>
        <el-form-item label="学年">
          <el-input v-model="gradeForm.academicYear" placeholder="如：2025-2026" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showGradeDialog = false">取消</el-button>
        <el-button type="primary" @click="saveGrade" :loading="savingGrade">保存</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 班级对话框 ==================== -->
    <el-dialog v-model="showClassDialog" :title="editingClass ? '编辑班级' : '添加班级'" width="460px" :close-on-click-modal="false">
      <el-form :model="classForm" label-width="80px">
        <el-form-item label="班级名称">
          <el-input v-model="classForm.className" placeholder="如：1班" />
        </el-form-item>
        <el-form-item label="班级编号">
          <el-input v-model="classForm.classNo" placeholder="如：C101" />
        </el-form-item>
        <el-form-item label="所属年级">
          <el-select v-model="classForm.gradeId" placeholder="请选择年级" style="width: 100%">
            <el-option v-for="g in activeGrades" :key="g.id" :label="g.grade_name + '（' + g.academic_year + '）'" :value="g.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班主任">
          <el-select v-model="classForm.homeroomTeacherId" placeholder="请选择班主任" filterable clearable style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="t.real_name + ' (' + t.mobile + ')'" :value="t.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showClassDialog = false">取消</el-button>
        <el-button type="primary" @click="saveClass" :loading="savingClass">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { adminApi } from '@/api/admin'

const activeTab = ref('users')

// ==================== 用户管理 ====================
const users = ref([])
const userTotal = ref(0)
const userLoading = ref(false)
const userFilter = reactive({ role: '', status: null, keyword: '', page: 1, pageSize: 20 })
let userSearchTimer = null
const showUserDialog = ref(false)
const savingUser = ref(false)
const editingUser = ref(null)
const userForm = reactive({ realName: '', mobile: '', password: '', roleCode: 'parent' })

const roleLabel = (code) => {
  return { school_admin: '管理员', homeroom_teacher: '班主任', subject_teacher: '任课教师', parent: '家长', auditor: '审计' }[code] || code
}

const loadUsers = async () => {
  userLoading.value = true
  try {
    const params = { page: userFilter.page, pageSize: userFilter.pageSize }
    if (userFilter.role) params.role = userFilter.role
    if (userFilter.status !== null && userFilter.status !== '') params.status = userFilter.status
    if (userFilter.keyword) params.keyword = userFilter.keyword
    const res = await adminApi.listUsers(params)
    users.value = res.rows || []
    userTotal.value = res.total
  } catch { /* handled */ }
  finally { userLoading.value = false }
}

const onUserSearch = () => {
  clearTimeout(userSearchTimer)
  userSearchTimer = setTimeout(() => {
    userFilter.page = 1
    loadUsers()
  }, 300)
}

const openUserDialog = (row) => {
  editingUser.value = row
  if (row) {
    userForm.realName = row.real_name
    userForm.mobile = row.mobile
    userForm.roleCode = row.role_code
    userForm.password = ''
  } else {
    userForm.realName = ''
    userForm.mobile = ''
    userForm.password = ''
    userForm.roleCode = 'parent'
  }
  showUserDialog.value = true
}

const saveUser = async () => {
  if (!userForm.realName.trim() || !userForm.mobile.trim()) {
    ElMessage.warning('请填写姓名和手机号')
    return
  }
  savingUser.value = true
  try {
    if (editingUser.value) {
      await adminApi.updateUser(editingUser.value.id, {
        realName: userForm.realName,
        mobile: userForm.mobile,
        roleCode: userForm.roleCode,
      })
      ElMessage.success('用户已更新')
    } else {
      await adminApi.createUser({
        realName: userForm.realName,
        mobile: userForm.mobile,
        password: userForm.password || '123456',
        roleCode: userForm.roleCode,
      })
      ElMessage.success('用户已创建')
    }
    showUserDialog.value = false
    await loadUsers()
  } catch { /* handled */ }
  finally { savingUser.value = false }
}

const toggleUser = async (row, status) => {
  const label = status === 0 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${label}用户「${row.real_name}」吗？`, '提示', { type: 'warning' })
    await adminApi.toggleUserStatus(row.id, status)
    ElMessage.success(`用户已${label}`)
    await loadUsers()
  } catch { /* cancelled */ }
}

// ==================== 学生管理 ====================
const students = ref([])
const studentTotal = ref(0)
const studentLoading = ref(false)
const studentFilter = reactive({ classId: null, status: '', studentName: '', teacherName: '', page: 1, pageSize: 20 })
let studentSearchTimer = null
const showStudentDialog = ref(false)
const savingStudent = ref(false)
const editingStudent = ref(null)
const studentForm = reactive({ studentName: '', classId: null, gender: 'unknown', birthday: '', enrollmentDate: '' })
const classes = ref([])

const statusType = (s) => {
  return { active: 'success', graduated: 'info', transferred: 'warning', inactive: 'danger' }[s] || 'info'
}

const loadStudents = async () => {
  studentLoading.value = true
  try {
    const params = { page: studentFilter.page, pageSize: studentFilter.pageSize }
    if (studentFilter.classId) params.classId = studentFilter.classId
    if (studentFilter.status) params.status = studentFilter.status
    if (studentFilter.studentName) params.studentName = studentFilter.studentName
    if (studentFilter.teacherName) params.teacherName = studentFilter.teacherName
    const res = await adminApi.listStudents(params)
    students.value = res.rows || []
    studentTotal.value = res.total
  } catch { /* handled */ }
  finally { studentLoading.value = false }
}

const onStudentSearch = () => {
  clearTimeout(studentSearchTimer)
  studentSearchTimer = setTimeout(() => {
    studentFilter.page = 1
    loadStudents()
  }, 300)
}

const loadClasses = async () => {
  try { classes.value = await adminApi.listClasses() } catch { /* */ }
}

const openStudentDialog = (row) => {
  editingStudent.value = row
  if (row) {
    studentForm.studentName = row.student_name
    studentForm.classId = row.class_id
    studentForm.gender = row.gender || 'unknown'
    studentForm.birthday = row.birthday || ''
    studentForm.enrollmentDate = row.enrollment_date || ''
  } else {
    studentForm.studentName = ''
    studentForm.classId = null
    studentForm.gender = 'unknown'
    studentForm.birthday = ''
    studentForm.enrollmentDate = ''
  }
  showStudentDialog.value = true
}

const saveStudent = async () => {
  if (!studentForm.studentName.trim() || !studentForm.classId) {
    ElMessage.warning('请填写姓名并选择班级')
    return
  }
  savingStudent.value = true
  try {
    if (editingStudent.value) {
      await adminApi.updateStudent(editingStudent.value.id, { ...studentForm })
      ElMessage.success('学生已更新')
    } else {
      await adminApi.createStudent({ ...studentForm })
      ElMessage.success('学生已录入')
    }
    showStudentDialog.value = false
    await loadStudents()
  } catch { /* handled */ }
  finally { savingStudent.value = false }
}

const setStudentStatus = async (row, status) => {
  const label = status === 'graduated' ? '毕业' : '转学'
  try {
    await ElMessageBox.confirm(`确定将「${row.student_name}」标记为${label}吗？`, '提示', { type: 'warning' })
    await adminApi.updateStudentStatus(row.id, status)
    ElMessage.success(`学生已标记为${label}`)
    await loadStudents()
  } catch { /* cancelled */ }
}

// ==================== 监护人管理 ====================
const showGuardianDialog = ref(false)
const guardianStudent = ref(null)
const guardians = ref([])
const parentUsers = ref([])
const guardianForm = reactive({ userId: null, relationType: 'father' })
const addingGuardian = ref(false)

const relationLabel = (t) => ({ father: '父亲', mother: '母亲', grandparent: '祖辈', other: '其他' }[t] || t)

const openGuardianDialog = async (row) => {
  guardianStudent.value = row
  guardianForm.userId = null
  guardianForm.relationType = 'father'
  // Load guardians and parent users in parallel
  try {
    const [g, p] = await Promise.all([
      adminApi.listGuardians(row.id),
      adminApi.listUsers({ role: 'parent' }),
    ])
    guardians.value = g
    parentUsers.value = p.rows || []
  } catch { /* */ }
  showGuardianDialog.value = true
}

const addGuardianHandler = async () => {
  if (!guardianForm.userId) { ElMessage.warning('请选择家长'); return }
  addingGuardian.value = true
  try {
    await adminApi.assignGuardian(guardianStudent.value.id, {
      guardianUserId: guardianForm.userId,
      relationType: guardianForm.relationType,
      isPrimary: guardians.value.length === 0,
    })
    ElMessage.success('监护人已添加')
    guardians.value = await adminApi.listGuardians(guardianStudent.value.id)
    guardianForm.userId = null
  } catch { /* handled */ }
  finally { addingGuardian.value = false }
}

const removeGuardianHandler = async (row) => {
  try {
    await ElMessageBox.confirm(`确定移除监护人「${row.real_name}」吗？`, '提示', { type: 'warning' })
    await adminApi.removeGuardian(guardianStudent.value.id, row.id)
    ElMessage.success('监护人已移除')
    guardians.value = await adminApi.listGuardians(guardianStudent.value.id)
  } catch { /* cancelled */ }
}

// ==================== 通用 ====================
// ==================== 年级与班级管理 ====================
const classSubTab = ref('grades')
const grades = ref([])
const gradeLoading = ref(false)
const showGradeDialog = ref(false)
const savingGrade = ref(false)
const editingGrade = ref(null)
const gradeForm = reactive({ gradeName: '', gradeLevel: 1, academicYear: '' })

const allClasses = ref([])
const classLoading = ref(false)
const showClassDialog = ref(false)
const savingClass = ref(false)
const editingClass = ref(null)
const classForm = reactive({ className: '', classNo: '', gradeId: null, homeroomTeacherId: null })
const teachers = ref([])

const activeGrades = computed(() => grades.value.filter(g => g.status === 1))

const loadGrades = async () => {
  gradeLoading.value = true
  try { grades.value = await adminApi.listGrades() } catch { /* */ }
  finally { gradeLoading.value = false }
}

const loadAllClasses = async () => {
  classLoading.value = true
  try { allClasses.value = await adminApi.listClasses() } catch { /* */ }
  finally { classLoading.value = false }
}

const loadTeachers = async () => {
  try { teachers.value = await adminApi.listTeachers() } catch { /* */ }
}

// --- 年级操作 ---
const openGradeDialog = (row) => {
  editingGrade.value = row
  if (row) {
    gradeForm.gradeName = row.grade_name
    gradeForm.gradeLevel = row.grade_level
    gradeForm.academicYear = row.academic_year
  } else {
    gradeForm.gradeName = ''
    gradeForm.gradeLevel = (grades.value.length || 0) + 1
    gradeForm.academicYear = ''
  }
  showGradeDialog.value = true
}

const saveGrade = async () => {
  if (!gradeForm.gradeName.trim() || !gradeForm.academicYear.trim()) {
    ElMessage.warning('请填写年级名称和学年')
    return
  }
  savingGrade.value = true
  try {
    if (editingGrade.value) {
      await adminApi.updateGrade(editingGrade.value.id, { ...gradeForm })
      ElMessage.success('年级已更新')
    } else {
      await adminApi.createGrade({ ...gradeForm })
      ElMessage.success('年级已创建')
    }
    showGradeDialog.value = false
    await loadGrades()
  } catch { /* handled */ }
  finally { savingGrade.value = false }
}

const toggleGrade = async (row, status) => {
  const label = status === 0 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${label}「${row.grade_name}」吗？该年级下所有班级也会同步${label}。`, '提示', { type: 'warning' })
    await adminApi.toggleGradeStatus(row.id, status)
    ElMessage.success(`年级已${label}`)
    await loadGrades()
    await loadAllClasses()
  } catch { /* cancelled */ }
}

// --- 班级操作 ---
const openClassDialog = (row) => {
  editingClass.value = row
  if (row) {
    classForm.className = row.class_name
    classForm.classNo = row.class_no || ''
    classForm.gradeId = row.grade_id
    classForm.homeroomTeacherId = row.homeroom_teacher_id || null
  } else {
    classForm.className = ''
    classForm.classNo = ''
    classForm.gradeId = null
    classForm.homeroomTeacherId = null
  }
  showClassDialog.value = true
}

const saveClass = async () => {
  if (!classForm.className.trim() || !classForm.gradeId) {
    ElMessage.warning('请填写班级名称并选择年级')
    return
  }
  savingClass.value = true
  try {
    if (editingClass.value) {
      await adminApi.updateClass(editingClass.value.id, { ...classForm })
      ElMessage.success('班级已更新')
    } else {
      await adminApi.createClass({ ...classForm })
      ElMessage.success('班级已创建')
    }
    showClassDialog.value = false
    await loadAllClasses()
  } catch { /* handled */ }
  finally { savingClass.value = false }
}

const toggleClass = async (row, status) => {
  const label = status === 0 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${label}「${row.class_name}」吗？`, '提示', { type: 'warning' })
    await adminApi.toggleClassStatus(row.id, status)
    ElMessage.success(`班级已${label}`)
    await loadAllClasses()
  } catch { /* cancelled */ }
}

const fmtDate = (_row, _col, val) => {
  if (!val) return '-'
  return new Date(val).toLocaleString('zh-CN')
}

const handleTabChange = (tab) => {
  if (tab === 'users') loadUsers()
  else if (tab === 'students') { loadStudents(); loadClasses() }
  else if (tab === 'classes') { loadGrades(); loadAllClasses(); loadTeachers() }
}

onMounted(() => {
  loadUsers()
})
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
}

.toolbar-left {
  display: flex;
  gap: var(--spacing-sm);
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: var(--spacing-md);
}
</style>
