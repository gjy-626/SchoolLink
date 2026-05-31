import request from "@/utils/request";

export const reportsApi = {
  getOverview() {
    return request.get("/reports/overview");
  },

  getTrend() {
    return request.get("/reports/trend");
  },
};
