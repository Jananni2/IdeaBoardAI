 import SubmitIdeaForm from '../components/SubmitIdeaForm';

function SubmitIdeaPage({ modules, onIdeaSubmitted }) {
  return (
    <main className="submit-idea-page">
      <div className="submit-idea-header">
        <span className="submit-idea-label">YOUR VOICE MATTERS</span>
        <h1>Share your idea</h1>
        <p>Have a suggestion? Tell us how we can make things better.</p>
      </div>

      <div className="submit-idea-card">
        <SubmitIdeaForm
          modules={modules}
          onIdeaSubmitted={onIdeaSubmitted}
        />
      </div>
    </main>
  );
}

export default SubmitIdeaPage;