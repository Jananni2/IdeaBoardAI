
import React, { useState } from 'react';

const API_BASE = '/server/IdeaBoard';

// Converts agent output into readable text.
function formatValue(value) {
  if (value === null || value === undefined || value === '') {
    return 'Not available';
  }

  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }

  if (Array.isArray(value)) {
    return value.map((item) => formatValue(item)).join(', ');
  }

  if (typeof value === 'object') {
    return Object.entries(value)
      .map(([key, item]) => `${formatLabel(key)}: ${formatValue(item)}`)
      .join(' · ');
  }

  return String(value);
}

function formatLabel(value) {
  return String(value)
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function getArray(value) {
  if (Array.isArray(value)) return value;
  if (value && typeof value === 'object') {
    return Object.entries(value).map(([key, item]) => ({
      name: key,
      ...(
        item && typeof item === 'object' && !Array.isArray(item)
          ? item
          : { description: item }
      )
    }));
  }
  if (typeof value === 'string' && value.trim()) return [value];
  return [];
}

 

function InsightList({ items, emptyMessage }) {
  const list = getArray(items);

  if (list.length === 0) {
    return <p className="insights-empty">{emptyMessage}</p>;
  }

  return (
    <div className="insights-list">
      {list.map((item, index) => {
        const isObject = item && typeof item === 'object' && !Array.isArray(item);

        const title = isObject
          ? item.title || item.name || item.moduleName || item.ideaTitle ||
            item.improvement || item.trend || `Insight ${index + 1}`
          : `Insight ${index + 1}`;

        const description = isObject
          ? item.description || item.reason || item.summary ||
            item.explanation || item.details || ''
          : item;

        const extraFields = isObject
          ? Object.entries(item).filter(
              ([key]) =>
                ![
                  'title', 'name', 'moduleName', 'ideaTitle',
                  'improvement', 'trend', 'description',
                  'reason', 'summary', 'explanation', 'details'
                ].includes(key)
            )
          : [];

        return (
          <div className="insight-list-item" key={index}>
            <div className="insight-item-number">{index + 1}</div>

            <div className="insight-item-content">
              <h3>{title}</h3>

              {description && (
                <p>{formatValue(description)}</p>
              )}

              {extraFields.map(([key, value]) => (
                <p className="insight-extra-field" key={key}>
                  <strong>{formatLabel(key)}:</strong> {formatValue(value)}
                </p>
              ))}
            </div>
          </div>
        );
      })}
    </div>
  );
}

function InsightSection({ number, title, description, children }) {
  return (
    <section className="insights-section">
      <div className="insights-section-heading">
        <span className="insights-section-number">{number}</span>
        <div>
          <h2>{title}</h2>
          <p>{description}</p>
        </div>
      </div>

      <div className="insights-section-content">
        {children}
      </div>
    </section>
  );
}

function ProductInsightsPage() {
  const [insights, setInsights] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const generateInsights = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await fetch(`${API_BASE}/admin/product-insights`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({})
      });

      const responseText = await response.text();

      let data;

      try {
        data = JSON.parse(responseText);
      } catch {
        throw new Error('The server returned an invalid response.');
      }

      if (!response.ok) {
        throw new Error(
          data.message || data.error || 'Unable to generate product insights.'
        );
      }

      if (data.success === false || data.error) {
        throw new Error(data.message || data.error);
      }

      // Supports either a direct report or a report inside a data property.
      const report = data.data || data.insights || data;

      if (!report || typeof report !== 'object') {
        throw new Error('The agent did not return a valid insights report.');
      }

      setInsights(report);
    } catch (err) {
      console.error('Product Insights error:', err);
      setError(err.message || 'Something went wrong while generating insights.');
    } finally {
      setLoading(false);
    }
  };

  
const overview = insights?.overview || '';

const improvements = insights?.top_requested_improvements || [];
          

const totalIdeas = improvements.reduce(
  (sum, item) => sum + (Number(item.idea_count) || 0),
  0
);

const totalVotes = improvements.reduce(
  (sum, item) => sum + (Number(item.total_votes) || 0),
  0
);

// Your current report explicitly states that no comments were submitted.
const overviewText =
  typeof overview === 'string'
    ? overview.toLowerCase()
    : '';

const totalComments = /no comments submitted|no comments/i.test(overviewText)
  ? 0
  : null;

const overviewCards = [
  {
    label: 'Total Ideas',
    value: totalIdeas || improvements.length ? totalIdeas : '—'
  },
  {
    label: 'Total Votes',
    value: totalIdeas || improvements.length ? totalVotes : '—'
  },
  {
    label: 'Total Comments',
    value: totalComments !== null ? totalComments : '—'
  }
];


  return (
    <main className="product-insights-page">
      <header className="product-insights-header">
        <div>
          <span className="product-insights-eyebrow">ANALYTICS</span>
          <h1>Product Insights</h1>
          <p>
            Discover what users want, identify feedback patterns,
            and find opportunities to improve your product.
          </p>
        </div>

        <button
          className="generate-insights-button"
          onClick={generateInsights}
          disabled={loading}
        >
          {loading ? (
            <>
              <span className="insights-spinner" />
              Analyzing Feedback...
            </>
          ) : (
            <>
              <span>✦</span>
              {insights ? 'Refresh Insights' : 'Generate Insights'}
            </>
          )}
        </button>
      </header>

      {error && (
        <div className="insights-error" role="alert">
          <strong>Unable to generate insights</strong>
          <p>{error}</p>
          <button onClick={generateInsights} disabled={loading}>
            Try Again
          </button>
        </div>
      )}

      {!insights && !loading && !error && (
        <div className="insights-welcome">
          <div className="insights-welcome-icon">✦</div>
          <h2>Understand your users better</h2>
          <p>
            Generate an analysis of ideas, votes, comments and modules
            to discover the improvements your users care about most.
          </p>
          <button onClick={generateInsights}>
            Generate Product Insights
          </button>
        </div>
      )}

      {loading && !insights && (
        <div className="insights-loading">
          <span className="insights-spinner large" />
          <h2>Analyzing your feedback</h2>
          <p>
            The Product Insights Agent is reviewing ideas, votes,
            comments and modules. This may take a moment.
          </p>
        </div>
      )}

      {insights && (
        <div className="product-insights-report">
          <div className="insights-report-intro">
            <div>
              <span className="insights-report-label">GENERATED REPORT</span>
              <h2>Your Product Feedback Report</h2>
              <p>Analysis based on the feedback currently available in IdeaBoard.</p>
            </div>
            <span className="insights-report-status">Analysis complete</span>
          </div>

          <InsightSection
            number="01"
            title="Feedback Overview"
            description="A snapshot of the feedback collected from your users."
          >
            <div className="insights-overview-grid">
              {overviewCards.map((card) => (
                <div className="insights-stat-card" key={card.label}>
                  <span className="insights-stat-label">{card.label}</span>
                  <strong>
                    {card.value !== null ? formatValue(card.value) : '—'}
                  </strong>
                </div>
              ))}
            </div>

            <div className="insights-overview-summary">
  <p>{formatValue(overview)}</p>
</div>
          </InsightSection>

           
<InsightSection
  number="02"
  title="Top Requested Improvements"
  description="Features receiving the most requests and community support."
>
  <div className="improvement-cards">
    {(insights.top_requested_improvements || []).map((item, index) => (
      <div className="improvement-card" key={index}>
        <div className="improvement-card-header">
          <div className="improvement-rank">{String(index + 1).padStart(2, '0')}</div>
          <h3>{item.title}</h3>
        </div>

        <div className="improvement-stats">
          <div className="improvement-stat">
            <strong>{item.idea_count ?? 0}</strong>
            <span>Ideas</span>
          </div>

          <div className="improvement-stat">
            <strong>{item.total_votes ?? 0}</strong>
            <span>Votes</span>
          </div>
        </div>

        {item.supporting_ideas?.length > 0 && (
          <details className="supporting-ideas">
            <summary>
              View supporting ideas ({item.supporting_ideas.length})
            </summary>

            <div className="supporting-ideas-list">
              {item.supporting_ideas.map((idea, ideaIndex) => (
                <div className="supporting-idea" key={idea.ROWID || ideaIndex}>
                  <span>{idea.title}</span>
                  <span className="supporting-idea-votes">
                    {idea.votes ?? 0} votes
                  </span>
                </div>
              ))}
            </div>
          </details>
        )}
      </div>
    ))}

    {(!insights.top_requested_improvements ||
      insights.top_requested_improvements.length === 0) && (
      <p className="insights-empty">No improvement requests available.</p>
    )}
  </div>
</InsightSection>


          <InsightSection
            number="03"
            title="Feedback Trends"
            description="Recurring patterns and common topics found across user feedback."
          >
            <InsightList
              items={insights.feedback_trends || insights.feedbackTrends}
              emptyMessage="No feedback trends were identified."
            />

            {insights.common_suggestions && (
              <div className="insights-subsection">
                <h3>Common Suggestions</h3>
                <InsightList
                  items={insights.common_suggestions}
                  emptyMessage="No common suggestions available."
                />
              </div>
            )}

            {insights.common_concerns && (
              <div className="insights-subsection">
                <h3>Common Concerns</h3>
                <InsightList
                  items={insights.common_concerns}
                  emptyMessage="No common concerns available."
                />
              </div>
            )}
          </InsightSection>

          
<InsightSection
  number="04"
  title="Module Insights"
  description="Explore feedback and engagement across your product modules."
>
  <div className="module-insights-grid">
    {(insights.module_insights || []).map((module, index) => (
      <div className="module-insight-card" key={module.module_id || index}>
        <div className="module-insight-top">
          <div className="module-icon">▦</div>
          <span className="module-label">MODULE {index + 1}</span>
        </div>

        <h3>{module.module_name || 'Unnamed Module'}</h3>

        <div className="module-insight-stats">
          <div>
            <strong>{module.idea_count ?? 0}</strong>
            <span>Ideas</span>
          </div>

          <div>
            <strong>{module.total_votes ?? 0}</strong>
            <span>Votes</span>
          </div>
        </div>

        {module.feedback_summary && (
          <div className="module-feedback-summary">
            <span>FEEDBACK SUMMARY</span>
            <p>{module.feedback_summary}</p>
          </div>
        )}
      </div>
    ))}

    {(!insights.module_insights ||
      insights.module_insights.length === 0) && (
      <p className="insights-empty">No module insights available.</p>
    )}
  </div>
</InsightSection>

 
<InsightSection
  number="05"
  title="Recommendations"
  description="Actionable suggestions based on the feedback analysis."
>
  <div className="recommendation-list">
    {(insights.recommendations || []).map((item, index) => {
      const confidence = (item.confidence || '').toLowerCase();

      return (
        <div className="recommendation-card" key={index}>
          <div className="recommendation-header">
            <div className="recommendation-number">{index + 1}</div>

            <div className="recommendation-title">
              <h3>{item.title}</h3>
              <span className={`confidence-badge ${confidence}`}>
                {item.confidence
                  ? `${item.confidence} confidence`
                  : 'Confidence not specified'}
              </span>
            </div>
          </div>

          {item.evidence && (
            <div className="recommendation-detail">
              <span>WHY THIS MATTERS</span>
              <p>{item.evidence}</p>
            </div>
          )}

          {item.suggested_action && (
            <div className="recommendation-action">
              <span> SUGGESTED ACTION</span>
              <p>{item.suggested_action}</p>
            </div>
          )}
        </div>
      );
    })}

    {(!insights.recommendations ||
      insights.recommendations.length === 0) && (
      <p className="insights-empty">No recommendations available.</p>
    )}
  </div>
</InsightSection>

        </div>
      )}
    </main>
  );
}

export default ProductInsightsPage;
