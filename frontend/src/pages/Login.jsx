import { useState } from "react";
import "../App.css";

export default function Login({ onNavigate }) {
  const [studentId, setStudentId] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);

  function handleSubmit(e) {
    e.preventDefault();

    if (!studentId.trim() || !password) {
      alert("Please enter your Student ID and password.");
      return;
    }

    alert("Login form submitted! Backend authentication will be connected later.");
  }

  return (
    <main className="auth-page">
      <section className="hero-section">
        <div className="brand">
          <div className="brand-icon">📦</div>
          <span>NSBM ReturnTrail</span>
        </div>

        <div className="hero-content">
          <h1>
            Lost Something?
            <br />
            <span>Found</span> Something?
          </h1>

          <p>
            A smarter way to reconnect with
            <br className="desktop-break" />
            your lost belongings at NSBM.
          </p>
        </div>

        <div className="features">
          <div className="feature-card">
            <span>⌕</span>
            <strong>Search Matches</strong>
          </div>

          <div className="feature-card">
            <span>🛡</span>
            <strong>Verify Items</strong>
          </div>

          <div className="feature-card">
            <span>♧</span>
            <strong>Recover Together</strong>
          </div>
        </div>
      </section>

      <section className="form-section">
        <div className="login-card">
          <div className="login-logo">📦</div>

          <h2>NSBM ReturnTrail</h2>
          <p className="form-subtitle">Sign in to continue</p>

          <form onSubmit={handleSubmit}>
            <label className="input-field">
              <span>♙</span>
              <input
                type="text"
                placeholder="NSBM Student ID"
                value={studentId}
                onChange={(e) => setStudentId(e.target.value)}
                required
              />
            </label>

            <label className="input-field">
              <span>♙</span>
              <input
                type={showPassword ? "text" : "password"}
                placeholder="Password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
              <button
                type="button"
                className="visibility-button"
                onClick={() => setShowPassword(!showPassword)}
                aria-label="Toggle password visibility"
              >
                {showPassword ? "Hide" : "Show"}
              </button>
            </label>

            <div className="form-options">
              <label className="remember-option">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                />
                Remember Me
              </label>

              <button
                type="button"
                className="forgot-button"
                onClick={() => alert("Password recovery will be added later.")}
              >
                Forgot Password?
              </button>
            </div>

            <button type="submit" className="primary-button">
              Login <span>→</span>
            </button>
          </form>

          <div className="or-divider">
            <span></span>
            or
            <span></span>
          </div>

          <button
            className="secondary-button"
            onClick={() => onNavigate?.("register")}
          >
            ♙+ Create New Account
          </button>

          <p className="security-note">♢ Your data is secure with NSBM</p>
        </div>
      </section>
    </main>
  );
}