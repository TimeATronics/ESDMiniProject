import { useEffect, useRef, useState } from "react";
import { api } from "../api";
import { errorText } from "../format";

export default function LoginPage({
  onLogin,
  initialError,
  clientId = import.meta.env.VITE_GOOGLE_CLIENT_ID || ""
}) {
  const buttonRef = useRef(null);
  const [error, setError] = useState(initialError || "");
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (!clientId) {
      setFailed(true);
      return undefined;
    }

    let cancelled = false;
    let timer;

    async function credentialReceived(response) {
      setError("");
      try {
        onLogin(await api("/auth/google", {
          method: "POST",
          body: JSON.stringify({ idToken: response.credential })
        }));
      } catch (caught) {
        setError(errorText(caught));
      }
    }

    function drawButton() {
      if (cancelled) return;
      if (!window.google?.accounts?.id) {
        timer = window.setTimeout(drawButton, 150);
        return;
      }
      window.google.accounts.id.initialize({ client_id: clientId, callback: credentialReceived });
      window.google.accounts.id.renderButton(buttonRef.current, {
        theme: "filled_blue",
        size: "large",
        shape: "pill",
        text: "signin_with",
        width: 260
      });
    }

    drawButton();
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [clientId, onLogin]);

  return (
    <div className="login">
      <div className="login-card">
        <h1>Student Fee Payment</h1>
        <div ref={buttonRef} className="login-button" />
        {failed && <p className="notice error">Google sign-in could not be loaded.</p>}
        {error && <p className="notice error">{error}</p>}
      </div>
    </div>
  );
}
