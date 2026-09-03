import axios from "axios";

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: {
    "Content-Type": "application/json",
  },
});

// Request Interceptor
axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem("crs_token");

  const url = config.url ?? "";

  // Các API public không cần JWT
  const isPublicRoute =
    url.startsWith("/courses") ||
    url.startsWith("courses") ||
    url.startsWith("/api/courses") ||
    url.startsWith("/auth/login") ||
    url.startsWith("auth/login") ||
    url.startsWith("/api/auth/login");

  if (token && !isPublicRoute) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Response Interceptor
axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      localStorage.removeItem("crs_token");
      localStorage.removeItem("crs_user");

      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }

    return Promise.reject(error);
  },
);

export default axiosClient;
