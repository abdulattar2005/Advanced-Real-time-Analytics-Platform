import * as Device from "expo-device";
import * as Notifications from "expo-notifications";
import { Platform } from "react-native";

Notifications.setNotificationHandler({
  handleNotification: async () => ({ shouldShowAlert: true, shouldPlaySound: true, shouldSetBadge: false }),
});

/** Asks permission and returns the Expo push token (put it in EXPO_PUSH_TOKENS of the alerting-service). */
export async function registerForPush() {
  if (!Device.isDevice) return null; // push tokens need a physical device
  if (Platform.OS === "android") {
    await Notifications.setNotificationChannelAsync("alerts", {
      name: "Alerts", importance: Notifications.AndroidImportance.HIGH,
    });
  }
  const { status: existing } = await Notifications.getPermissionsAsync();
  const { status } = existing === "granted" ? { status: existing } : await Notifications.requestPermissionsAsync();
  if (status !== "granted") return null;
  try {
    return (await Notifications.getExpoPushTokenAsync()).data;
  } catch {
    return null; // e.g. no EAS projectId configured - local notifications still work
  }
}

export function showLocalAlert(alert) {
  return Notifications.scheduleNotificationAsync({
    content: { title: `${alert.severity.toUpperCase()}: ${alert.metricName}`, body: alert.message },
    trigger: null,
  });
}
