import request from "@/utils/request";

export const classPostsApi = {
  getPosts() {
    return request.get("/class-posts");
  },

  createPost(data) {
    return request.post("/class-posts", data);
  },

  getMedia(postId) {
    return request.get(`/class-posts/${postId}/media`);
  },

  getComments(postId) {
    return request.get(`/class-posts/${postId}/comments`);
  },

  likePost(postId) {
    return request.post(`/class-posts/${postId}/like`);
  },

  addComment(postId, data) {
    return request.post(`/class-posts/${postId}/comments`, data);
  },

  moderateComment(postId, commentId, data) {
    return request.post(`/class-posts/${postId}/comments/${commentId}/moderate`, data);
  },
};
