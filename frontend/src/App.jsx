import { useCallback, useEffect, useState } from "react";

const TOKEN_KEY = "marketlane-token";
const USER_KEY = "marketlane-user";

async function api(path, options = {}) {
  const token = sessionStorage.getItem(TOKEN_KEY);
  const response = await fetch(path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  if (!response.ok) {
    const body = await response.json().catch(() => null);
    if (response.status === 401 && token) {
      sessionStorage.removeItem(TOKEN_KEY);
      sessionStorage.removeItem(USER_KEY);
      window.dispatchEvent(new Event("auth-expired"));
    }
    throw new Error(body?.message || body?.error || `Request failed (${response.status})`);
  }

  return response.status === 204 ? null : response.json();
}

function AuthScreen({ onAuthenticated }) {
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({ name: "", email: "", password: "" });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  function update(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  async function submit(event) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      const result = await api(`/user-service/auth/${mode === "login" ? "login" : "register"}`, {
        method: "POST",
        body: JSON.stringify(form),
      });
      onAuthenticated(result);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-layout">
      <section className="auth-story">
        <a className="brand brand-light" href="/" aria-label="Marketlane home">
          <span className="brand-mark">m</span> marketlane
        </a>
        <div className="story-copy">
          <p className="eyebrow">YOUR DAY, DELIVERED</p>
          <h1>Good things are just one order away.</h1>
          <p>Sign in, place an order, and keep every confirmation in one easy place.</p>
        </div>
        <div className="story-foot"><span>Simple ordering.</span><span>Clear updates.</span></div>
      </section>

      <section className="auth-panel">
        <div className="auth-card">
          <div className="mobile-brand"><span className="brand-mark">m</span> marketlane</div>
          <p className="eyebrow">{mode === "login" ? "WELCOME BACK" : "A FRESH START"}</p>
          <h2>{mode === "login" ? "Sign in to your account" : "Create your account"}</h2>
          <p className="muted">
            {mode === "login" ? "Your next order is waiting." : "It only takes a moment to get started."}
          </p>

          <div className="auth-tabs" role="tablist" aria-label="Account options">
            <button className={mode === "login" ? "active" : ""} onClick={() => { setMode("login"); setError(""); }}>
              Sign in
            </button>
            <button className={mode === "register" ? "active" : ""} onClick={() => { setMode("register"); setError(""); }}>
              Create account
            </button>
          </div>

          <form onSubmit={submit} className="form-stack">
            {mode === "register" && (
              <label>
                Full name
                <input autoComplete="name" name="name" value={form.name} onChange={update} placeholder="Jamie Parker" required />
              </label>
            )}
            <label>
              Email address
              <input autoComplete="email" name="email" type="email" value={form.email} onChange={update} placeholder="you@example.com" required />
            </label>
            <label>
              Password
              <input autoComplete={mode === "login" ? "current-password" : "new-password"} name="password" type="password" minLength="8" value={form.password} onChange={update} placeholder="At least 8 characters" required />
            </label>
            {error && <p className="notice error" role="alert">{error}</p>}
            <button className="button button-primary button-wide" disabled={busy}>
              {busy ? "Please wait…" : mode === "login" ? "Sign in" : "Create account"}
              {!busy && <span aria-hidden="true">→</span>}
            </button>
          </form>
          <p className="fine-print">Your password is securely hashed. Your account is only used to manage your orders.</p>
        </div>
      </section>
    </main>
  );
}

function Dashboard({ user, onSignOut }) {
  const [amount, setAmount] = useState("");
  const [orders, setOrders] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(true);
  const [loadingNotifications, setLoadingNotifications] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const loadOrders = useCallback(async () => {
    setError("");
    try {
      setOrders(await api("/order-service/orders"));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }, []);

  const loadNotifications = useCallback(async () => {
    try {
      setNotifications(await api("/notification-service/notifications"));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoadingNotifications(false);
    }
  }, []);

  useEffect(() => {
    loadOrders();
    loadNotifications();
  }, [loadOrders, loadNotifications]);

  async function placeOrder(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    setSubmitting(true);
    try {
      const order = await api("/order-service/orders", {
        method: "POST",
        body: JSON.stringify({ amount: Number(amount) }),
      });
      setMessage(`Order #${order.id} ${order.status === "CONFIRMED" ? "confirmed" : `created (${order.status})`}.`);
      setAmount("");
      await loadOrders();
      await loadNotifications();
    } catch (requestError) {
      setError(requestError.message);
      await Promise.all([loadOrders(), loadNotifications()]);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label="Marketlane home"><span className="brand-mark">m</span> marketlane</a>
        <div className="account-menu">
          <span className="avatar">{user.name?.charAt(0)?.toUpperCase() || "U"}</span>
          <span className="account-name">{user.name}</span>
          <button className="text-button" onClick={onSignOut}>Sign out</button>
        </div>
      </header>

      <main className="dashboard">
        <section className="welcome">
          <div>
            <p className="eyebrow">YOUR ORDER SPACE</p>
            <h1>Hi, {user.name?.split(" ")[0] || "there"}<span className="wave">.</span></h1>
            <p className="muted">Place an order and we’ll take care of the confirmation.</p>
          </div>
          <div className="welcome-icon" aria-hidden="true">✳</div>
        </section>

        <section className="order-panel">
          <div className="section-heading">
            <div>
              <p className="eyebrow">NEW ORDER</p>
              <h2>What would you like to order?</h2>
            </div>
            <span className="step-pill"><span>1</span> Order details</span>
          </div>
          <form className="order-form" onSubmit={placeOrder}>
            <label htmlFor="amount">Order amount</label>
            <div className="amount-row">
              <div className="amount-input">
                <span aria-hidden="true">$</span>
                <input id="amount" type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} placeholder="0.00" required />
              </div>
              <button className="button button-primary" disabled={submitting}>
                {submitting ? "Placing order…" : "Place order"} {!submitting && <span aria-hidden="true">→</span>}
              </button>
            </div>
            <p className="helper-text">Your order is sent for payment and confirmed automatically when successful.</p>
          </form>
          {message && <p className="notice success" role="status">{message}</p>}
          {error && <p className="notice error" role="alert">{error}</p>}
        </section>

        <section className="history-section">
          <div className="section-heading">
            <div>
              <p className="eyebrow">YOUR ACTIVITY</p>
              <h2>Order history</h2>
            </div>
            <button className="refresh-button" onClick={() => { loadOrders(); loadNotifications(); }} disabled={loading || loadingNotifications} aria-label="Refresh activity">↻ <span>Refresh</span></button>
          </div>
          {loading ? (
            <div className="empty-state">Loading your orders…</div>
          ) : orders.length === 0 ? (
            <div className="empty-state">
              <span className="empty-icon" aria-hidden="true">□</span>
              <strong>Your order history is clear.</strong>
              <span>Place your first order above and it will show up here.</span>
            </div>
          ) : (
            <div className="orders-table-wrap">
              <table className="orders-table">
                <thead><tr><th>ORDER</th><th>AMOUNT</th><th>STATUS</th></tr></thead>
                <tbody>
                  {orders.map((order) => (
                    <tr key={order.id}>
                      <td><span className="order-number">#{order.id}</span></td>
                      <td>${Number(order.amount).toFixed(2)}</td>
                      <td><span className={`status status-${order.status?.toLowerCase()}`}>{order.status?.replaceAll("_", " ")}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
        <section className="history-section">
          <div className="section-heading">
            <div>
              <p className="eyebrow">UPDATES</p>
              <h2>Notifications</h2>
            </div>
          </div>
          {loadingNotifications ? (
            <div className="empty-state">Loading updates…</div>
          ) : notifications.length === 0 ? (
            <div className="empty-state">Order confirmations and updates will appear here.</div>
          ) : (
            <div className="orders-table-wrap notification-list">
              {notifications.slice().reverse().map((notification, index) => (
                <div className="notification-row" key={`${index}-${notification}`}>
                  <span className="notification-dot" aria-hidden="true">✓</span>
                  <span>{notification}</span>
                </div>
              ))}
            </div>
          )}
        </section>
        <footer className="footer-note">Your orders are private to your account.</footer>
      </main>
    </div>
  );
}

export default function App() {
  const [user, setUser] = useState(() => {
    try {
      return sessionStorage.getItem(TOKEN_KEY) ? JSON.parse(sessionStorage.getItem(USER_KEY)) : null;
    } catch {
      return null;
    }
  });

  useEffect(() => {
    const expire = () => setUser(null);
    window.addEventListener("auth-expired", expire);
    return () => window.removeEventListener("auth-expired", expire);
  }, []);

  function authenticated(account) {
    sessionStorage.setItem(TOKEN_KEY, account.token);
    const profile = { id: account.id, name: account.name, email: account.email };
    sessionStorage.setItem(USER_KEY, JSON.stringify(profile));
    setUser(profile);
  }

  function signOut() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
    setUser(null);
  }

  return user ? <Dashboard user={user} onSignOut={signOut} /> : <AuthScreen onAuthenticated={authenticated} />;
}
