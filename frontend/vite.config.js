import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/user-service": "http://localhost:8080",
      "/order-service": "http://localhost:8080",
      "/payment-service": "http://localhost:8080",
      "/notification-service": "http://localhost:8080",
    },
  },
});
