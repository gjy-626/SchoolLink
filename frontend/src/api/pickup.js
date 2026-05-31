import request from "@/utils/request";

export const pickupApi = {
  saveContact(data) {
    return request.post("/pickup/contacts", data);
  },

  getContacts(studentId) {
    return request.get(`/pickup/contacts?studentId=${studentId}`);
  },

  createRecord(data) {
    return request.post("/pickup/records", data);
  },

  getRecords(studentId) {
    return request.get(`/pickup/records?studentId=${studentId}`);
  },
};
