import { defineStore } from "pinia";
import { ref } from "vue";
import request from "@/utils/request";

export const useAuthStore = defineStore("auth", () => {
  const token = ref(localStorage.getItem("token") || "");
  const userInfo = ref(JSON.parse(localStorage.getItem("userInfo") || "null"));
  const role = ref(localStorage.getItem("role") || "");

  const setToken = (newToken) => {
    token.value = newToken;
    localStorage.setItem("token", newToken);
  };

  const setUserInfo = (info) => {
    userInfo.value = info;
    localStorage.setItem("userInfo", JSON.stringify(info));
  };

  const setRole = (newRole) => {
    role.value = newRole;
    localStorage.setItem("role", newRole);
  };

  const login = async (loginData) => {
    const res = await request.post("/auth/login", loginData);
    setToken(res.token);
    setUserInfo(res.user);
    setRole(res.user.role);
    return res;
  };

  const logout = () => {
    token.value = "";
    userInfo.value = null;
    role.value = "";
    localStorage.removeItem("token");
    localStorage.removeItem("userInfo");
    localStorage.removeItem("role");
  };

  return {
    token,
    userInfo,
    role,
    setToken,
    setUserInfo,
    setRole,
    login,
    logout,
  };
});
