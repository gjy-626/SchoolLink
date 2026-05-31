import request from "@/utils/request";

export const adminApi = {
  // 用户管理
  listUsers(params) {
    return request.get("/admin/users", { params });
  },
  createUser(data) {
    return request.post("/admin/users", data);
  },
  updateUser(id, data) {
    return request.put(`/admin/users/${id}`, data);
  },
  toggleUserStatus(id, status) {
    return request.patch(`/admin/users/${id}/status`, { status });
  },

  // 学生管理
  listStudents(params) {
    return request.get("/admin/students", { params });
  },
  createStudent(data) {
    return request.post("/admin/students", data);
  },
  updateStudent(id, data) {
    return request.put(`/admin/students/${id}`, data);
  },
  updateStudentStatus(id, status) {
    return request.patch(`/admin/students/${id}/status`, { status });
  },

  // 监护人管理
  listGuardians(studentId) {
    return request.get(`/admin/students/${studentId}/guardians`);
  },
  assignGuardian(studentId, data) {
    return request.post(`/admin/students/${studentId}/guardians`, data);
  },
  removeGuardian(studentId, guardianId) {
    return request.delete(`/admin/students/${studentId}/guardians/${guardianId}`);
  },

  // 班级管理
  listClasses() {
    return request.get("/admin/classes");
  },
  createClass(data) {
    return request.post("/admin/classes", data);
  },
  updateClass(id, data) {
    return request.put(`/admin/classes/${id}`, data);
  },
  toggleClassStatus(id, status) {
    return request.patch(`/admin/classes/${id}/status`, { status });
  },

  // 年级管理
  listGrades() {
    return request.get("/admin/grades");
  },
  createGrade(data) {
    return request.post("/admin/grades", data);
  },
  updateGrade(id, data) {
    return request.put(`/admin/grades/${id}`, data);
  },
  toggleGradeStatus(id, status) {
    return request.patch(`/admin/grades/${id}/status`, { status });
  },

  // 教师列表（下拉选择用）
  listTeachers() {
    return request.get("/admin/teachers");
  },
};
