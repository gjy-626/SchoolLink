import request from "@/utils/request";

export const safetyApi = {
  getIncidents() {
    return request.get("/safety/incidents");
  },

  createIncident(data) {
    return request.post("/safety/incidents", data);
  },

  closeIncident(incidentId) {
    return request.post(`/safety/incidents/${incidentId}/close`);
  },
};
