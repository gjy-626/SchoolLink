import request from "@/utils/request";

export const messagesApi = {
  getConversations() {
    return request.get("/messages/conversations");
  },

  createConversation(data) {
    return request.post("/messages/conversations", data);
  },

  getRecords(conversationId) {
    return request.get(`/messages/conversations/${conversationId}/records`);
  },

  sendMessage(conversationId, data) {
    return request.post(`/messages/conversations/${conversationId}/records`, data);
  },

  markAsRead(conversationId) {
    return request.post(`/messages/conversations/${conversationId}/read`);
  },

  getQuietHours() {
    return request.get("/messages/quiet-hours");
  },

  setQuietHours(data) {
    return request.post("/messages/quiet-hours", data);
  },

  getContacts() {
    return request.get("/messages/contacts");
  },
};
