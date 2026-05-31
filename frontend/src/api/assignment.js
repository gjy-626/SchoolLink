import request from "@/utils/request";

export const assignmentApi = {
  getList() {
    return request.get("/assignments");
  },

  create(data) {
    return request.post("/assignments", data);
  },

  submit(assignmentId, data) {
    return request.post(`/assignments/${assignmentId}/submit`, data);
  },

  grade(assignmentId, data) {
    return request.post(`/assignments/${assignmentId}/grade`, data);
  },

  getStats(assignmentId) {
    return request.get(`/assignments/${assignmentId}/stats`);
  },
};
