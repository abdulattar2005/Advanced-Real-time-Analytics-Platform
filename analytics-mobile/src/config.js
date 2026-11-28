// Use your computer's LAN IP when testing on a real phone (localhost points to the phone itself).
// Android emulator: 10.0.2.2 reaches the host machine.
export const API_URL = process.env.EXPO_PUBLIC_API_URL || "http://10.0.2.2:8080";
export const WS_URL = API_URL.replace(/^http/, "ws");
export const FEATURED = ["requests_per_second", "response_time_ms", "active_users", "cpu_usage", "error_rate"];
