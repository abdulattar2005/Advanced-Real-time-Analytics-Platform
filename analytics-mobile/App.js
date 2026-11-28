import { StatusBar } from "expo-status-bar";
import * as LocalAuthentication from "expo-local-authentication";
import * as SecureStore from "expo-secure-store";
import { useEffect, useState } from "react";
import { ActivityIndicator, View } from "react-native";
import DashboardScreen from "./src/screens/DashboardScreen";
import LoginScreen from "./src/screens/LoginScreen";

const SESSION_KEY = "analytics.session";

export default function App() {
  const [session, setSession] = useState(null);
  const [booting, setBooting] = useState(true);
  const [message, setMessage] = useState("");

  // On launch: if a saved session exists, require biometrics (Face ID / fingerprint) before using it.
  useEffect(() => {
    (async () => {
      try {
        const saved = await SecureStore.getItemAsync(SESSION_KEY);
        if (saved) {
          const hasBiometrics = (await LocalAuthentication.hasHardwareAsync()) && (await LocalAuthentication.isEnrolledAsync());
          const ok = hasBiometrics ? (await LocalAuthentication.authenticateAsync({ promptMessage: "Unlock dashboard" })).success : false;
          if (ok) setSession(JSON.parse(saved));
          else if (!hasBiometrics) await SecureStore.deleteItemAsync(SESSION_KEY); // no biometrics: force password login
        }
      } catch {
        /* fall through to login */
      } finally {
        setBooting(false);
      }
    })();
  }, []);

  async function handleLogin(s) {
    await SecureStore.setItemAsync(SESSION_KEY, JSON.stringify(s));
    setSession(s);
  }

  async function handleLogout() {
    await SecureStore.deleteItemAsync(SESSION_KEY);
    setSession(null);
    setMessage("");
  }

  if (booting) return <View style={{ flex: 1, justifyContent: "center" }}><ActivityIndicator /></View>;
  return (
    <>
      <StatusBar style="dark" />
      {session ? <DashboardScreen session={session} onLogout={handleLogout} /> : <LoginScreen onLogin={handleLogin} message={message} />}
    </>
  );
}
