import request from "@/utils/request";

export const attendanceApi = {
  getRecords() {
    return request.get("/attendance/records");
  },

  createRecord(data) {
    return request.post("/attendance/records", data);
  },

  correctRecord(id, data) {
    return request.post(`/attendance/records/${id}/correct`, data);
  },
};
