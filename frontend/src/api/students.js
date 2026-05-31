import request from "@/utils/request";

export const studentApi = {
  getMyStudents() {
    return request.get("/students/my");
  },

  bindStudent(data) {
    return request.post("/students/bind", data);
  },
};
