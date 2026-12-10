 
import { Link } from 'react-router-dom';
import IdeaList from '../components/IdeaList';

function HomePage({ ideas = [] }) {
  const approvedIdeas = ideas.filter(
    (idea) =>
      (idea.moderationStatus || '').toLowerCase() === 'approved'
  );

  return (
    <main className="home-page">
      <div className="home-page-header">
        <div>
          <p className="home-section-label">COMMUNITY FEEDBACK</p>
          <h1>Ideas</h1>
          <p>Explore suggestions and support ideas you believe in.</p>
        </div>

        <Link to="/submit" className="home-submit-button">
          + Submit Idea
        </Link>
      </div>

      <div className="home-ideas">
        <div className="home-section-heading">
          <div>
            <h2>Community Ideas</h2>
            <p>Discover what the community is suggesting.</p>
          </div>

          <span className="home-idea-count">
            {approvedIdeas.length} Ideas
          </span>
        </div>

        <IdeaList ideas={approvedIdeas} />
      </div>
    </main>
  );
}

export default HomePage;
