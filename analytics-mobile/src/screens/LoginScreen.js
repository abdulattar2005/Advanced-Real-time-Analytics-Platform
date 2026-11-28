import { useState } from "react";
import { ActivityIndicator, Pressable, StyleSheet, Text, TextInput, View } from "react-native";
import { login } from "../api";

export default function LoginScreen({ onLogin, message }) {
  const [username, setUsername] = useState("analyst");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(message || "");
  const [busy, setBusy] = useState(false);

  async function submit() {
    setBusy(true);
    setError("");
    try {
      const data = await login(username, password);
      onLogin({ token: data.token, username, roles: data.roles });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <View style={s.container}>
      <Text style={s.title}>Analytics</Text>
      <TextInput style={s.input} autoCapitalize="none" value={username} onChangeText={setUsername} placeholder="Username" />
      <TextInput style={s.input} secureTextEntry value={password} onChangeText={setPassword} placeholder="Password" />
      {!!error && <Text style={s.error}>{error}</Text>}
      <Pressable style={[s.button, (!password || busy) && s.disabled]} disabled={!password || busy} onPress={submit}>
        {busy ? <ActivityIndicator color="#fff" /> : <Text style={s.buttonText}>Sign in</Text>}
      </Pressable>
    </View>
  );
}

const s = StyleSheet.create({
  container: { flex: 1, justifyContent: "center", padding: 24, backgroundColor: "#f5f6f8" },
  title: { fontSize: 28, fontWeight: "700", marginBottom: 24 },
  input: { backgroundColor: "#fff", borderWidth: 1, borderColor: "#e5e7eb", borderRadius: 8, padding: 12, marginBottom: 12 },
  button: { backgroundColor: "#2563eb", padding: 14, borderRadius: 8, alignItems: "center" },
  disabled: { opacity: 0.5 },
  buttonText: { color: "#fff", fontWeight: "600" },
  error: { color: "#b91c1c", marginBottom: 12 },
});
