import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  getVotes,
  voteIdea,
  removeVote,
  getComments,
  addComment
} from '../services/api';

function getDisplayName(item) {
  return (
    item?.username ||
    item?.userName ||
    item?.authorName ||
    item?.createdByName ||
    item?.user?.username ||
    item?.user?.name ||
    'Community member'
  );
}

function getRows(response) {
  if (Array.isArray(response)) return response;
  return response?.data || [];
}

function IdeaList({ ideas = [] }) {
  const [userId, setUserId] = useState('');
  const [votes, setVotes] = useState({});
  const [comments, setComments] = useState({});
  const [commentTexts, setCommentTexts] = useState({});
  const [messages, setMessages] = useState({});

  useEffect(() => {
    async function loadUser() {
      try {
        const authResult = await window.catalyst.auth.isValidUser();
        setUserId(String(authResult.content.zuid));
      } catch (error) {
        console.error('Could not get signed-in user:', error);
      }
    }

    loadUser();
  }, []);

  useEffect(() => {
    if (!userId) return;

    async function loadIdeaDetails() {
      const voteData = {};
      const commentData = {};

      await Promise.all(
        ideas.map(async (idea) => {
          const ideaId = String(idea.ROWID);

          try {
            voteData[ideaId] = await getVotes(ideaId, userId);
          } catch (error) {
            console.error('Could not load votes:', error);
          }

          try {
            commentData[ideaId] = getRows(await getComments(ideaId));
          } catch (error) {
            console.error('Could not load comments:', error);
          }
        })
      );

      setVotes(voteData);
      setComments(commentData);
    }

    loadIdeaDetails();
  }, [ideas, userId]);

  async function handleVote(ideaId) {
    if (!userId) return;

    setMessages((current) => ({ ...current, [ideaId]: '' }));

    try {
      if (votes[ideaId]?.hasVoted) {
        await removeVote(userId, ideaId);
      } else {
        await voteIdea(userId, ideaId);
      }

      const updatedVote = await getVotes(ideaId, userId);

      setVotes((current) => ({
        ...current,
        [ideaId]: updatedVote
      }));
    } catch (error) {
      setMessages((current) => ({
        ...current,
        [ideaId]: error.message || 'Could not update vote.'
      }));
    }
  }

  async function handleAddComment(ideaId) {
    const text = (commentTexts[ideaId] || '').trim();

    if (!text || !userId) return;

    setMessages((current) => ({ ...current, [ideaId]: '' }));

    try {
      await addComment(userId, ideaId, text);

      const updatedComments = getRows(await getComments(ideaId));

      setComments((current) => ({
        ...current,
        [ideaId]: updatedComments
      }));

      setCommentTexts((current) => ({
        ...current,
        [ideaId]: ''
      }));
    } catch (error) {
      setMessages((current) => ({
        ...current,
        [ideaId]: error.message || 'Could not add comment.'
      }));
    }
  }
console.log('Idea data:', ideas[0]);
  if (ideas.length === 0) {
    return (
      <div className="ideas-empty">
        <h2>No ideas yet</h2>
        <p>Be the first to share an idea with the community.</p>
      </div>
    );
  }

  return (
    <div className="idea-list">
      {ideas.map((idea, index) => {
        const ideaId = String(idea.ROWID);
        const ideaComments = comments[ideaId] || [];

        return (
          <article
            className="idea-card"
            key={idea.ROWID || idea.id || index}
          >
            <div className="idea-author">
              <span className="idea-author-avatar">
                {getDisplayName(idea).charAt(0).toUpperCase()}
              </span>

              <div>
                <strong>{getDisplayName(idea)}</strong>
                <span>Shared an idea</span>
              </div>
            </div>

            <h2>
  <Link
    to={`/ideas/${ideaId}`}
    className="idea-title-link"
  >
    {idea.title}
  </Link>
</h2>
            <p className="idea-description">{idea.description}</p>

            <div className="idea-card-actions">
              <button
                type="button"
                className={votes[ideaId]?.hasVoted ? 'vote-button voted' : 'vote-button'}
                onClick={() => handleVote(ideaId)}
                disabled={!userId || !votes[ideaId]}
              >
                {votes[ideaId]?.hasVoted ? '♥ Voted' : '♡ Upvote'}
              </button>

              <span className="idea-vote-count">
                {votes[ideaId]?.voteCount ?? 0}{' '}
                {(votes[ideaId]?.voteCount ?? 0) === 1 ? 'vote' : 'votes'}
              </span>
            </div>

            <details className="idea-comments">
              <summary>
                Comments
                <span>
                  {ideaComments.length}
                </span>
              </summary>

              <div className="idea-comments-content">
                {ideaComments.length === 0 ? (
                  <p className="no-comments">No comments yet.</p>
                ) : (
                  <div className="comment-list">
                    {ideaComments.map((comment, commentIndex) => (
                      <div
                        className="idea-comment"
                        key={comment.ROWID || commentIndex}
                      >
                        <strong>{getDisplayName(comment)}</strong>
                        <p>{comment.text}</p>
                      </div>
                    ))}
                  </div>
                )}

                <form
                  className="idea-comment-form"
                  onSubmit={(event) => {
                    event.preventDefault();
                    handleAddComment(ideaId);
                  }}
                >
                  <input
                    type="text"
                    value={commentTexts[ideaId] || ''}
                    onChange={(event) =>
                      setCommentTexts((current) => ({
                        ...current,
                        [ideaId]: event.target.value
                      }))
                    }
                    placeholder="Write a comment..."
                    aria-label="Write a comment"
                    required
                  />

                  <button type="submit" disabled={!userId}>
                    Comment
                  </button>
                </form>
              </div>
            </details>

            {messages[ideaId] && (
              <p className="idea-message">{messages[ideaId]}</p>
            )}
          </article>
        );
      })}
    </div>
  );
}

export default IdeaList;