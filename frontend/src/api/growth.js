import request from "@/utils/request";

export const growthApi = {
  getRecords() {
    return request.get("/growth/records");
  },

  createRecord(data) {
    return request.post("/growth/records", data);
  },

  submitFeedback(recordId, data) {
    return request.post(`/growth/records/${recordId}/feedback`, data);
  },

  getReports() {
    return request.get("/growth/reports");
  },

  createReport(data) {
    return request.post("/growth/reports", data);
  },

  exportReport() {
    return request.get("/growth/reports/export");
  },

  getTemplates() {
    return request.get("/growth/templates");
  },

  createTemplate(data) {
    return request.post("/growth/templates", data);
  },
};
