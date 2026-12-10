
 import { useEffect, useRef, useState } from 'react';
import { submitIdea, checkDuplicates } from '../services/api';
 
function SubmitIdeaForm({ modules, onIdeaSubmitted }) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [moduleId, setModuleId] = useState('');
  const [message, setMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
const [duplicateCheck, setDuplicateCheck] = useState({
    loading: false,
    hasDuplicates: false,
    matches: []
});

const duplicateRequestRef = useRef(0);
  const submittingRef = useRef(false);
useEffect(() => {
    if (!title.trim() || !description.trim()) {
        setDuplicateCheck({
            loading: false,
            hasDuplicates: false,
            matches: []
        });
        return;
    }

    const requestId = ++duplicateRequestRef.current;

    setDuplicateCheck({
        loading: false,
        hasDuplicates: false,
        matches: []
    });

    const timer = setTimeout(async () => {
        setDuplicateCheck(prev => ({
            ...prev,
            loading: true
        }));

        try {
            const result = await checkDuplicates(
                title.trim(),
                description.trim()
            );

            if (requestId === duplicateRequestRef.current) {
                setDuplicateCheck({
                    loading: false,
                    hasDuplicates: result.hasDuplicates,
                    matches: result.matches || []
                });
            }
        } catch (error) {
            console.error('Duplicate detection failed:', error);

            if (requestId === duplicateRequestRef.current) {
                setDuplicateCheck({
                    loading: false,
                    hasDuplicates: false,
                    matches: []
                });
            }
        }
    }, 800);

    return () => {
        clearTimeout(timer);
        duplicateRequestRef.current++;
    };
}, [title, description]);
  async function handleSubmit(event) {
    event.preventDefault();

    if (submittingRef.current) return;
    submittingRef.current = true;

    setMessage('');

    try {
      setIsSubmitting(true);

      const authResult = await window.catalyst.auth.isValidUser();
      const profile = authResult.content;

      const userId = String(profile.zuid);
      const username = [
        profile.first_name,
        profile.last_name
      ]
        .filter(Boolean)
        .join(' ')
        .trim();

      // Submit the idea only once
      await submitIdea({
        userId,
        username,
        title,
        description,
        ...(moduleId ? { moduleId } : {})
      });

      setTitle('');
      setDescription('');
      setModuleId('');
      setMessage('Idea submitted successfully.');

      if (onIdeaSubmitted) {
        await onIdeaSubmitted();
      }
    } catch (error) {
      setMessage(error.message || 'Could not submit the idea.');
    } finally {
      submittingRef.current = false;
      setIsSubmitting(false);
    }
  }

  return (
    <form className="submit-idea-form" onSubmit={handleSubmit}>
      <h2>Submit an idea</h2>

      <label htmlFor="idea-title">Title</label>
      <input
        id="idea-title"
        value={title}
        onChange={(event) => setTitle(event.target.value)}
        placeholder="Enter your idea title"
        required
      />

      <label htmlFor="idea-description">Description</label>
      <textarea
        id="idea-description"
        value={description}
        onChange={(event) => setDescription(event.target.value)}
        placeholder="Describe your idea"
        rows="4"
        required
      />

{duplicateCheck.loading && (
    <p className="duplicate-loading">
        Checking for similar ideas...
    </p>
)}

{duplicateCheck.hasDuplicates && (
    <div className="duplicate-results">
        <h3>Similar ideas already exist</h3>

        <p>
            These ideas may be similar to yours.
            Consider supporting an existing idea instead.
        </p>

        {duplicateCheck.matches.map((idea) => (
            <div
                className="duplicate-card"
                key={idea.ideaId}
            >
                <h4>{idea.title}</h4>

                <p>{idea.reason}</p>

                <span>
                    Similarity:{" "}
                    {(idea.similarityScore * 100).toFixed(0)}%
                </span>
            </div>
        ))}
    </div>
)}


      <label htmlFor="idea-module">Category / module (optional)</label>
      <select
        id="idea-module"
        value={moduleId}
        onChange={(event) => setModuleId(event.target.value)}
      >
        <option value="">No category selected</option>
         {modules.map((module) => {
  const id = module.ROWID ?? module.id;

   
  return (
    <div className="submit-idea-page">
      <div className="submit-page-header">
        <p className="submit-eyebrow">COMMUNITY FEEDBACK</p>
        <h1>Share your idea</h1>
        <p>
          Have a suggestion that could make things better?
          Share it with the community.
        </p>
      </div>

      <form className="submit-idea-form" onSubmit={handleSubmit}>
        <div className="submit-form-heading">
          <h2>Tell us about your idea</h2>
          <p>Fields marked with * are required.</p>
        </div>

        <div className="submit-field">
          <label htmlFor="idea-title">Idea title *</label>
          <input
            id="idea-title"
            type="text"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="Give your idea a clear title"
            required
          />
        </div>

        <div className="submit-field">
          <label htmlFor="idea-description">Description *</label>
          <textarea
            id="idea-description"
            value={description}
            onChange={(event) => setDescription(event.target.value)}
            placeholder="Explain what you would like to see and why it would be useful..."
            rows={5}
            required
          />
          <span className="submit-field-hint">
            Include enough detail for others to understand your suggestion.
          </span>
        </div>

        {duplicateCheck.loading && (
          <div className="duplicate-loading">
            Checking for similar ideas...
          </div>
        )}

        {duplicateCheck.hasDuplicates && (
          <div className="duplicate-results">
            <div className="duplicate-heading">
              <span className="duplicate-icon">!</span>
              <div>
                <h3>Similar ideas found</h3>
                <p>
                  These ideas may already cover your suggestion.
                  Consider supporting an existing idea.
                </p>
              </div>
            </div>

            {duplicateCheck.matches.map((idea) => (
              <div className="duplicate-card" key={idea.ideaId}>
                <h4>{idea.title}</h4>
                <p>{idea.reason}</p>
                <span>
                  {`Similarity: ${(idea.similarityScore * 100).toFixed(0)}%`}
                </span>
              </div>
            ))}
          </div>
        )}

        <div className="submit-field">
          <label htmlFor="idea-module">
            Module <span className="optional-label">Optional</span>
          </label>
          <select
            id="idea-module"
            value={moduleId}
            onChange={(event) => setModuleId(event.target.value)}
          >
            <option value="">No module selected</option>
            {modules.map((module) => {
              const id = module.ROWID ?? module.id;

              return (
                <option key={id} value={id}>
                  {module.name}
                </option>
              );
            })}
          </select>
        </div>

        <div className="submit-form-footer">
          <p>Your idea will be shared with the community for review.</p>
          <button type="submit" disabled={isSubmitting}>
            {isSubmitting ? 'Submitting...' : 'Submit idea'}
            {!isSubmitting && <span> →</span>}
          </button>
        </div>

        {message && (
          <p
            className={`form-message ${
              message.toLowerCase().includes('successfully')
                ? 'success-message'
                : 'error-message'
            }`}
            role="status"
          >
            {message}
          </p>
        )}
      </form>
    </div>
  );

})}
      </select>
      <button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Submitting…' : 'Submit idea'}
      </button>

      {message && <p className="form-message">{message}</p>}
    </form>
  );
}

export default SubmitIdeaForm;