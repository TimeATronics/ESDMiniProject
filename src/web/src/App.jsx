import { useCallback, useEffect, useState } from "react";
import { api, clearToken, getToken, setToken } from "./api";
import LoginPage from "./components/LoginPage.jsx";
import StudentDashboard from "./components/StudentDashboard.jsx";
import AdminDashboard from "./components/AdminDashboard.jsx";

export default function App() {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(!getToken());
  const [sessionError, setSessionError] = useState("");

  useEffect(() => {
    if (!getToken()) return;
    api("/auth/me")
      .then(setUser)
      .catch(() => {
        clearToken();
        setSessionError("Session expired, sign in again.");
      })
      .finally(() => setReady(true));
  }, []);

  const login = useCallback((auth) => {
    setToken(auth.accessToken);
    setUser({ name: auth.name, role: auth.role });
    setSessionError("");
  }, []);

  function logout() {
    clearToken();
    setUser(null);
  }

  if (!ready) return null;

  if (!user) {
    return <LoginPage onLogin={login} initialError={sessionError} />;
  }

  return (
    <div className="app">
      <header className="topbar">
        <strong>Student Fee Payment</strong>
        <div className="account">
          {user.name}
          <button type="button" className="ghost" onClick={logout}>
            Sign out
          </button>
        </div>
      </header>

      <main className="content">
        {user.role === "ADMIN" ? <AdminDashboard /> : <StudentDashboard />}
      </main>
    </div>
  );
}
