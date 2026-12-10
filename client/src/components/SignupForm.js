
import { useState } from 'react';
 

function SignupForm() {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setMessage('');
    setLoading(true);

    try {
      const response = await window.catalyst.auth.signUp({
        first_name: firstName.trim(),
        last_name: lastName.trim(),
        email_id: email.trim(),
        platform_type: 'web',
        redirect_url: `${window.location.origin}/app/`
      });

      if (response.status === 200) {
        setMessage('Check your email for the account verification link.');
      } else {
        setMessage(response.message || 'Signup could not be completed.');
      }
    } catch (error) {
      setMessage(error.message || 'Signup failed. Please try again.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="signup-page">
      <div className="signup-card">
        <div className="signup-brand">
          <div className="signup-brand-icon">✦</div>
          <span>IdeaBoard <strong>AI</strong></span>
        </div>

        <div className="signup-heading">
          <span className="signup-eyebrow">JOIN THE COMMUNITY</span>
          <h1>Create your account</h1>
          <p>Share ideas, explore feedback, and help shape better products.</p>
        </div>

        <form className="signup-form" onSubmit={handleSubmit}>
          <div className="signup-name-row">
            <label>
              First name
              <input
                type="text"
                placeholder="Enter first name"
                value={firstName}
                onChange={(event) => setFirstName(event.target.value)}
                required
              />
            </label>

            <label>
              Last name
              <input
                type="text"
                placeholder="Enter last name"
                value={lastName}
                onChange={(event) => setLastName(event.target.value)}
                required
              />
            </label>
          </div>

          <label>
            Email address
            <input
              type="email"
              placeholder="you@example.com"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              required
            />
          </label>

          <button type="submit" disabled={loading}>
            {loading ? 'Creating account...' : 'Create account'}
            {!loading && <span>→</span>}
          </button>

          {message && (
            <p className="signup-message" role="status">
              {message}
            </p>
          )}
        </form>

        <div className="signup-footer">
          Your ideas can make a difference.
        </div>
      </div>
    </div>
  );
}

export default SignupForm;
