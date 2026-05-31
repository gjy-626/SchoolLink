import request from "@/utils/request";

export const teacherPlansApi = {
  getPlans() {
    return request.get("/teacher-plans");
  },

  createPlan(data) {
    return request.post("/teacher-plans", data);
  },

  submitPlan(planId) {
    return request.post(`/teacher-plans/${planId}/submit`);
  },

  reviewPlan(planId, data) {
    return request.post(`/teacher-plans/${planId}/review`, data);
  },

  getDutySchedules() {
    return request.get("/duty-schedules");
  },

  createDutySchedule(data) {
    return request.post("/duty-schedules", data);
  },

  updateDutyStatus(dutyId, data) {
    return request.post(`/duty-schedules/${dutyId}/status`, data);
  },

  remindDuty(dutyId) {
    return request.post(`/duty-schedules/${dutyId}/remind`);
  },
};
