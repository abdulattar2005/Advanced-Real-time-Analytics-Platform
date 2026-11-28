import AsyncStorage from "@react-native-async-storage/async-storage";

const KEY = "analytics.snapshot.v1";

/** Offline caching: the last known metric snapshot is stored and shown when the network is gone. */
export async function saveSnapshot(series) {
  const trimmed = {};
  for (const [name, points] of Object.entries(series)) trimmed[name] = points.slice(-30);
  await AsyncStorage.setItem(KEY, JSON.stringify({ savedAt: Date.now(), series: trimmed }));
}

export async function loadSnapshot() {
  try {
    const raw = await AsyncStorage.getItem(KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}
