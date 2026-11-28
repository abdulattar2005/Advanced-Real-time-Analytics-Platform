import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// In development, /api and /ws are proxied to the Spring backend so no CORS setup is needed.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": "http://localhost:8080",
      "/ws": { target: "ws://localhost:8080", ws: true },
    },
  },
});
