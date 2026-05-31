import request from "@/utils/request";

export const noticeApi = {
  getList() {
    return request.get("/notices");
  },

  publish(data) {
    return request.post("/notices", data);
  },

  markRead(noticeId) {
    return request.post(`/notices/${noticeId}/read`);
  },

  getReceiptStats(noticeId) {
    return request.get(`/notices/${noticeId}/receipt-stats`);
  },

  remind(noticeId) {
    return request.post(`/notices/${noticeId}/remind`);
  },

  revoke(noticeId) {
    return request.post(`/notices/${noticeId}/revoke`);
  },
};
