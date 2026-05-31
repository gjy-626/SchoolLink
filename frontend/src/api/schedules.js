import request from "@/utils/request";

export const schedulesApi = {
  getSchedules() {
    return request.get("/schedules");
  },

  createSchedule(data) {
    return request.post("/schedules", data);
  },

  getAdjustments() {
    return request.get("/schedules/adjustments");
  },

  createAdjustment(data) {
    return request.post("/schedules/adjustments", data);
  },

  getWeekView() {
    return request.get("/schedules/week-view");
  },
};
