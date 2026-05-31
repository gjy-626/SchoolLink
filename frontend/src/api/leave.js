import request from "@/utils/request";

export const leaveApi = {
  getList() {
    return request.get("/leaves");
  },

  create(data) {
    return request.post("/leaves", data);
  },

  approve(leaveId, data) {
    return request.post(`/leaves/${leaveId}/approve`, data);
  },
};
