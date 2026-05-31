import request from "@/utils/request";

export const scoreApi = {
  createExam(data) {
    return request.post("/scores/exams", data);
  },

  createEntry(data) {
    return request.post("/scores/entries", data);
  },

  publishExam(examId) {
    return request.post(`/scores/exams/${examId}/publish`);
  },

  reviseScore(scoreId, data) {
    return request.post(`/scores/${scoreId}/revise`, data);
  },

  getList() {
    return request.get("/scores/list");
  },

  logAccess(scoreId, data) {
    return request.post(`/scores/${scoreId}/access-log`, data);
  },
};
