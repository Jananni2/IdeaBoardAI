 
import { useState } from 'react';
 

function LoginForm() {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  function handleSignIn() {
    setError('');

    if (!window.catalyst?.auth) {
      setError('Catalyst authentication is unavailable. Please refresh the page.');
      return;
    }

    try {
      setLoading(true);
      window.catalyst.auth.signIn('loginDivElementId', {});
    } catch (err) {
      setError(err.message || 'Unable to open sign-in.');
      setLoading(false);
    }
  }

  return (
    <main className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <span className="login-brand-icon">I</span>
          <span>IdeaBoard AI</span>
        </div>

        <p className="login-eyebrow">WELCOME BACK</p>
        <h1>Sign in to your account</h1>
        <p className="login-description">
          Continue exploring ideas and sharing feedback with your community.
        </p>

        <div className="login-auth-container">
          <div id="loginDivElementId"></div>
        </div>

        <button
          className="login-button"
          type="button"
          onClick={handleSignIn}
          disabled={loading}
        >
          {loading ? 'Opening sign-in...' : 'Continue to sign in'}
        </button>

        {error && <p className="login-error" role="alert">{error}</p>}

        <p className="login-footer">
          Your ideas deserve to be heard.
        </p>
      </div>
    </main>
  );
}

export default LoginForm;
