 
import { useEffect, useState } from 'react';
import {
  HashRouter,
  Routes,
  Route,
  Link,
  NavLink,
  Navigate
} from 'react-router-dom';

import { getModules, getIdeas } from './services/api';
import LoginForm from './components/LoginForm';
import SignupForm from './components/SignupForm';
import ProductInsightsPage from './pages/ProductInsightsPage';
import HomePage from './pages/HomePage';
import ModulesPage from './pages/ModulesPage';
import SubmitIdeaPage from './pages/SubmitIdeaPage';
import IdeaDetailsPage from './pages/IdeaDetailsPage';
import AdminPage from './pages/AdminPage';

import './App.css';

function App() {
  const [modules, setModules] = useState([]);
  const [ideas, setIdeas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [authMode, setAuthMode] = useState('login');
  const [isAdmin, setIsAdmin] = useState(false);
  const [authChecked, setAuthChecked] = useState(false);
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  useEffect(() => {
    async function checkAuth() {
      try {
        const result = await window.catalyst.auth.isValidUser();

        console.log('Catalyst user details:', result);

        setIsAuthenticated(result.status === 200);

        setIsAdmin(
          result.status === 200 &&
          String(result.content?.role_details?.role_id) ===
            '103948000000110018'
        );
      } catch {
        setIsAuthenticated(false);
        setIsAdmin(false);
      } finally {
        setAuthChecked(true);
      }
    }

    checkAuth();

    window.addEventListener('focus', checkAuth);
    return () => window.removeEventListener('focus', checkAuth);
  }, []);

  async function refreshIdeas() {
    try {
      const ideasData = await getIdeas();

      setIdeas(
        Array.isArray(ideasData)
          ? ideasData
          : ideasData.data || []
      );
    } catch (err) {
      setError(err.message || 'Unable to refresh ideas.');
    }
  }

  async function refreshModulesAndIdeas() {
    try {
      const [modulesData, ideasData] = await Promise.all([
        getModules(),
        getIdeas()
      ]);

      setModules(
        Array.isArray(modulesData)
          ? modulesData
          : modulesData.data || []
      );

      setIdeas(
        Array.isArray(ideasData)
          ? ideasData
          : ideasData.data || []
      );
    } catch (err) {
      setError(err.message || 'Unable to refresh data.');
    }
  }

  useEffect(() => {
    if (!isAuthenticated) return;

    async function loadData() {
      setLoading(true);
      setError('');

      try {
        const [modulesData, ideasData] = await Promise.all([
          getModules(),
          getIdeas()
        ]);

        setModules(
          Array.isArray(modulesData)
            ? modulesData
            : modulesData.data || []
        );

        setIdeas(
          Array.isArray(ideasData)
            ? ideasData
            : ideasData.data || []
        );
      } catch (err) {
        setError(err.message || 'Unable to load data.');
      } finally {
        setLoading(false);
      }
    }

    loadData();
  }, [isAuthenticated]);

  if (!authChecked) {
    return (
      <main className="App">
        <p>Checking sign-in...</p>
      </main>
    );
  }

  // Authentication screen
  if (!isAuthenticated) {
    return (
      <div className="auth-screen">
        <div className="auth-mode-switch">
          <button
            type="button"
            className={authMode === 'login' ? 'active' : ''}
            onClick={() => setAuthMode('login')}
          >
            Sign in
          </button>

          <button
            type="button"
            className={authMode === 'signup' ? 'active' : ''}
            onClick={() => setAuthMode('signup')}
          >
            Sign up
          </button>
        </div>

        {authMode === 'login' ? (
          <LoginForm />
        ) : (
          <SignupForm />
        )}
      </div>
    );
  }

  // Main application
  return (
    <HashRouter>
      <div className="app-shell">
        <div className="app-layout">
          <aside className="sidebar">
            <Link to="/home" className="navbar-brand">
              <span className="brand-icon">I</span>
              <span>
                IdeaBoard <span className="brand-ai">AI</span>
              </span>
            </Link>

            <nav className="navbar-links">
              <NavLink to="/home">Home</NavLink>
              <NavLink to="/modules">Modules</NavLink>

              <NavLink to="/submit" className="nav-submit">
                + Submit Idea
              </NavLink>

              <NavLink to="/admin">Admin</NavLink>

              <NavLink
                to="/product-insights"
                className="sidebar-link"
              >
                <span>Product Insights</span>
              </NavLink>
            </nav>

            <div className="sidebar-footer">
              Your voice shapes what comes next.
            </div>
          </aside>

          <main className="main-content">
            {error && (
              <p role="alert">Backend error: {error}</p>
            )}

            {loading ? (
              <p>Loading IdeaBoard AI...</p>
            ) : (
              <Routes>
                <Route
                  path="/"
                  element={<Navigate to="/home" replace />}
                />

                <Route
                  path="/home"
                  element={
                    <HomePage
                      modules={modules}
                      ideas={ideas}
                    />
                  }
                />

                <Route
                  path="/product-insights"
                  element={<ProductInsightsPage />}
                />

                <Route
                  path="/modules"
                  element={
                    <ModulesPage
                      modules={modules}
                      ideas={ideas}
                      isAdmin={isAdmin}
                      onDataChanged={refreshModulesAndIdeas}
                    />
                  }
                />

                <Route
                  path="/submit"
                  element={
                    <SubmitIdeaPage
                      modules={modules}
                      onIdeaSubmitted={refreshIdeas}
                    />
                  }
                />

                <Route
                  path="/ideas/:ideaId"
                  element={<IdeaDetailsPage />}
                />

                <Route
                  path="/admin"
                  element={<AdminPage />}
                />

                <Route
                  path="*"
                  element={<Navigate to="/home" replace />}
                />
              </Routes>
            )}
          </main>
        </div>
      </div>
    </HashRouter>
  );
}

export default App;
