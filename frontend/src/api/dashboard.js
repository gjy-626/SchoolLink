import request from "@/utils/request";

export const dashboardApi = {
  getOverview() {
    return request.get("/dashboard/overview");
  },
  getMyClasses() {
    return request.get("/dashboard/my-classes");
  },
  getStudentsByClass(classId) {
    return request.get("/dashboard/class-students", { params: { classId } });
  },
  getStudentTeachers(studentId) {
    return request.get("/dashboard/student-teachers", { params: { studentId } });
  },
};
