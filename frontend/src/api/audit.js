import request from "@/utils/request";

export const auditApi = {
  getLogs() {
    return request.get("/audit/logs");
  },
};
