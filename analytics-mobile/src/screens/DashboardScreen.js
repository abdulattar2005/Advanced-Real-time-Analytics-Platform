import { useEffect, useRef, useState } from "react";
import { Dimensions, FlatList, Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from "react-native";
import { LineChart } from "react-native-chart-kit";
import { getJson } from "../api";
import { FEATURED } from "../config";
import { useMetricsSocket } from "../hooks/useMetricsSocket";
import { registerForPush, showLocalAlert } from "../notifications";

const chartConfig = {
  backgroundGradientFrom: "#ffffff",
  backgroundGradientTo: "#ffffff",
  decimalPlaces: 1,
  color: (opacity = 1) => `rgba(37, 99, 235, ${opacity})`,
  labelColor: () => "#6b7280",
  propsForDots: { r: "0" },
};

export default function DashboardScreen({ session, onLogout }) {
  const { token } = session;
  const { series, status, cachedAt } = useMetricsSocket(token, FEATURED);
  const [selected, setSelected] = useState(FEATURED[0]);
  const [alerts, setAlerts] = useState([]);
  const [refreshing, setRefreshing] = useState(false);
  const [pushToken, setPushToken] = useState(null);
  const seenAlerts = useRef(null);

  async function fetchAlerts() {
    try {
      const list = await getJson("/api/alerts", token);
      if (seenAlerts.current === null) {
        seenAlerts.current = new Set(list.map((a) => a.id)); // do not notify about history on first load
      } else {
        list.filter((a) => !seenAlerts.current.has(a.id)).forEach((a) => {
          seenAlerts.current.add(a.id);
          showLocalAlert(a);
        });
      }
      setAlerts(list);
    } catch (e) {
      if (e.message === "SESSION_EXPIRED") onLogout();
    }
  }

  useEffect(() => {
    registerForPush().then(setPushToken);
    fetchAlerts();
    const id = setInterval(fetchAlerts, 15000); // React Native has no EventSource: poll alerts
    return () => clearInterval(id);
  }, []);

  const points = series[selected] || [];
  const values = points.map((p) => p.value);
  const last = points[points.length - 1];
  const width = Dimensions.get("window").width - 32;

  return (
    <ScrollView
      style={s.container}
      refreshControl={<RefreshControl refreshing={refreshing} onRefresh={async () => { setRefreshing(true); await fetchAlerts(); setRefreshing(false); }} />}
    >
      <View style={s.header}>
        <Text style={s.title}>Live metrics</Text>
        <Pressable onPress={onLogout}><Text style={s.link}>Sign out</Text></Pressable>
      </View>
      <Text style={[s.status, status === "live" ? s.live : s.off]}>
        {status === "live" ? "live" : cachedAt ? `offline - showing data from ${new Date(cachedAt).toLocaleTimeString()}` : status}
      </Text>

      <FlatList
        horizontal
        data={FEATURED.filter((n) => series[n])}
        keyExtractor={(n) => n}
        showsHorizontalScrollIndicator={false}
        renderItem={({ item }) => {
          const p = series[item][series[item].length - 1];
          return (
            <Pressable style={[s.card, item === selected && s.selected]} onPress={() => setSelected(item)}>
              <Text style={s.small}>{item.replaceAll("_", " ")}</Text>
              <Text style={s.value}>{p.value} {p.unit}</Text>
            </Pressable>
          );
        }}
      />

      {values.length > 1 && (
        <View style={s.chart}>
          <Text style={s.chartTitle}>{selected.replaceAll("_", " ")}{last ? ` - ${last.value} ${last.unit}` : ""}</Text>
          <LineChart data={{ labels: [], datasets: [{ data: values }] }} width={width} height={200} chartConfig={chartConfig} bezier withDots={false} withInnerLines={false} />
        </View>
      )}

      <Text style={s.section}>Alerts</Text>
      {alerts.length === 0 && <Text style={s.small}>No alerts yet</Text>}
      {alerts.slice(0, 10).map((a) => (
        <View key={a.id} style={[s.alert, a.severity === "critical" ? s.critical : s.warning]}>
          <Text style={s.alertTitle}>{a.severity.toUpperCase()}</Text>
          <Text>{a.message}</Text>
          <Text style={s.small}>{new Date(a.timestamp).toLocaleTimeString()}</Text>
        </View>
      ))}
      {pushToken && <Text style={[s.small, { marginTop: 16 }]}>Push token: {pushToken}</Text>}
    </ScrollView>
  );
}

const s = StyleSheet.create({
  container: { flex: 1, padding: 16, backgroundColor: "#f5f6f8" },
  header: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginTop: 40 },
  title: { fontSize: 24, fontWeight: "700" },
  link: { color: "#2563eb" },
  status: { alignSelf: "flex-start", paddingHorizontal: 8, paddingVertical: 2, borderRadius: 10, marginVertical: 8, fontSize: 12 },
  live: { backgroundColor: "#dcfce7" },
  off: { backgroundColor: "#fef3c7" },
  card: { backgroundColor: "#fff", borderWidth: 1, borderColor: "#e5e7eb", borderRadius: 10, padding: 12, marginRight: 8, minWidth: 130 },
  selected: { borderColor: "#2563eb" },
  small: { color: "#6b7280", fontSize: 12 },
  value: { fontSize: 18, fontWeight: "600", marginTop: 4 },
  chart: { backgroundColor: "#fff", borderRadius: 10, marginTop: 12, padding: 8, borderWidth: 1, borderColor: "#e5e7eb" },
  chartTitle: { fontWeight: "600", marginBottom: 4 },
  section: { fontSize: 18, fontWeight: "600", marginTop: 20, marginBottom: 8 },
  alert: { backgroundColor: "#fff", padding: 10, borderRadius: 8, marginBottom: 8, borderLeftWidth: 4 },
  critical: { borderLeftColor: "#dc2626" },
  warning: { borderLeftColor: "#f59e0b" },
  alertTitle: { fontWeight: "700", fontSize: 11 },
});
