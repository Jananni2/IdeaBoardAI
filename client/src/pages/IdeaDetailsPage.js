
import { useParams, Link } from 'react-router-dom';
import { useEffect, useState } from 'react';
import {
  getIdeas,
  getDevelopmentSummary
} from '../services/api';
 

function getTaskText(item) {
  if (typeof item === 'string') return item;
  return item?.task || item?.title || 'Untitled task';
}

function getTaskRemarks(item) {
  return typeof item === 'object' && item !== null
    ? item.remarks || ''
    : '';
}

function TaskSection({ title, tasks, type, icon }) {
  if (!Array.isArray(tasks) || tasks.length === 0) return null;

  return (
    <section className={`development-card ${type}`}>
      <div className="development-card-header">
        <div className="development-card-title">
          <span className="task-icon">{icon}</span>
          <h3>{title}</h3>
        </div>
        <span className="task-count">{tasks.length}</span>
      </div>

      <div className="task-list">
        {tasks.map((item, index) => (
          <div className="task-item" key={index}>
            <div className="task-marker" />
            <div className="task-content">
              <strong>{getTaskText(item)}</strong>
              {getTaskRemarks(item) && (
                <p>{getTaskRemarks(item)}</p>
              )}
            </div>
          </div>
        ))}
      </div>
    </section>
  );
}

function IdeaDetailsPage() {
  const { ideaId } = useParams();

  const [idea, setIdea] = useState(null);
  const [developmentSummary, setDevelopmentSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    async function loadDetails() {
      try {
        setLoading(true);
        setError('');

        const [ideasResponse, summaryResponse] = await Promise.all([
          getIdeas(),
          getDevelopmentSummary(ideaId)
        ]);

        const ideas = Array.isArray(ideasResponse)
          ? ideasResponse
          : ideasResponse.data || [];

        const selectedIdea = ideas.find(
          item => String(item.ROWID) === String(ideaId)
        );

        setIdea(selectedIdea || null);

        if (
          summaryResponse?.message === 'No development updates yet'
        ) {
          setDevelopmentSummary(null);
        } else {
          setDevelopmentSummary(summaryResponse?.summary || null);
        }
      } catch (err) {
        console.error('Idea details error:', err);
        setError('Unable to load idea details. Please try again.');
      } finally {
        setLoading(false);
      }
    }

    loadDetails();
  }, [ideaId]);

  const blockers = developmentSummary?.blockers_or_remarks;

  const status = idea?.status || idea?.moderationStatus || 'New';

  const hasBlockers = Array.isArray(blockers)
    ? blockers.length > 0
    : Boolean(blockers);

  if (loading) {
    return (
      <main className="idea-details-page">
        <div className="details-loading">
          <div className="loading-spinner" />
          <p>Loading idea details...</p>
        </div>
      </main>
    );
  }

  if (error) {
    return (
      <main className="idea-details-page">
        <div className="details-state-card">
          <span className="state-icon">!</span>
          <h2>Something went wrong</h2>
          <p>{error}</p>
          <Link to="/home" className="details-primary-button">
            Back to Ideas
          </Link>
        </div>
      </main>
    );
  }

  if (!idea) {
    return (
      <main className="idea-details-page">
        <div className="details-state-card">
          <span className="state-icon">?</span>
          <h2>Idea not found</h2>
          <p>This idea may have been removed or is no longer available.</p>
          <Link to="/home" className="details-primary-button">
            Back to Ideas
          </Link>
        </div>
      </main>
    );
  }

  return (
    <main className="idea-details-page">
      <div className="details-container">

        <Link to="/home" className="details-back-link">
          <span>←</span> Back to Ideas
        </Link>

        {/* Idea header */}
        <section className="idea-hero-card">
          <div className="idea-hero-top">
            <span className="idea-label">IDEA DETAILS</span>
            <span className={`idea-status-badge ${String(status).toLowerCase().replace(/\s+/g, '-')}`}>
              <span className="status-dot" />
              {status}
            </span>
          </div>

          <h1>{idea.title}</h1>

          <p className="idea-description">
            {idea.description || 'No description provided.'}
          </p>

          <div className="idea-author-row">
            <div className="author-avatar">
              {(idea.username || 'U').charAt(0).toUpperCase()}
            </div>
            <div>
              <span className="author-label">Submitted by</span>
              <strong>{idea.username || 'Anonymous user'}</strong>
            </div>
          </div>
        </section>

        {/* Development progress */}
        <section className="progress-section">
          <div className="section-heading">
            <div>
              <span className="section-eyebrow">PROJECT UPDATES</span>
              <h2>Development Progress</h2>
              <p>Track the progress of this idea as it moves forward.</p>
            </div>
            <div className="progress-heading-icon">↗</div>
          </div>

          {!developmentSummary ? (
            <div className="no-updates-card">
              <div className="no-updates-icon">◷</div>
              <h3>No development updates yet</h3>
              <p>
                Updates will appear here once the development team
                starts working on this idea.
              </p>
            </div>
          ) : (
            <>
              {developmentSummary.overall_progress && (
                <div className="overall-progress-card">
                  <div className="overall-progress-top">
                    <div>
                      <span className="progress-label">OVERALL PROGRESS</span>
                      <h3>Development update</h3>
                    </div>
                    <span className="progress-value">
                      {developmentSummary.overall_progress}
                    </span>
                  </div>
                </div>
              )}

              <div className="development-grid">
                <TaskSection
                  title="Completed Work"
                  tasks={developmentSummary.completed_work}
                  type="completed"
                  icon="✓"
                />

                <TaskSection
                  title="Work in Progress"
                  tasks={developmentSummary.work_in_progress}
                  type="ongoing"
                  icon="◷"
                />

                <TaskSection
                  title="Pending Work"
                  tasks={developmentSummary.pending_work}
                  type="pending"
                  icon="○"
                />
              </div>

              {hasBlockers && (
                <section className="blockers-card">
                  <div className="blockers-heading">
                    <span className="blockers-icon">!</span>
                    <h3>Blockers & Remarks</h3>
                  </div>

                  {Array.isArray(blockers) ? (
                    <ul>
                      {blockers.map((item, index) => (
                        <li key={index}>
                          {typeof item === 'string'
                            ? item
                            : item.remarks || item.task || 'Update'}
                        </li>
                      ))}
                    </ul>
                  ) : (
                    <p>{blockers}</p>
                  )}
                </section>
              )}
            </>
          )}
        </section>

        <div className="details-footer">
          <span>IdeaBoard</span>
          <span>Turning feedback into improvements.</span>
        </div>

      </div>
    </main>
  );
}

export default IdeaDetailsPage;
