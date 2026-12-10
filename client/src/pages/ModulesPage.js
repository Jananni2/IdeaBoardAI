 
import ModuleList from '../components/ModuleList';
 

function ModulesPage({
  modules = [],
  ideas = [],
  isAdmin = false,
  onDataChanged
}) {
  const totalIdeas = modules.reduce((total, module) => {
    const moduleId = String(module.ROWID || module.id);

    return total + ideas.filter(
      (idea) => String(idea.moduleId) === moduleId
    ).length;
  }, 0);

  return (
    <main className="modules-page">
      <div className="modules-page-header">
        <div>
          <span className="modules-eyebrow">IDEABOARD / COLLECTIONS</span>
          <h1>Explore Modules</h1>
          <p>
            Discover ideas, feedback, and improvements organized by module.
          </p>
        </div>

        <div className="modules-overview">
          <div className="modules-overview-item">
            <span className="modules-overview-number">{modules.length}</span>
            <span className="modules-overview-label">Modules</span>
          </div>

          <div className="modules-overview-divider" />

          <div className="modules-overview-item">
            <span className="modules-overview-number">{totalIdeas}</span>
            <span className="modules-overview-label">Ideas</span>
          </div>
        </div>
      </div>

      <section className="modules-content">
        <div className="modules-section-heading">
          <div>
            <h2>All modules</h2>
            <p>Browse the feedback collected in each area.</p>
          </div>
        </div>

        <ModuleList
          modules={modules}
          ideas={ideas}
          isAdmin={isAdmin}
          onDataChanged={onDataChanged}
        />
      </section>
    </main>
  );
}

export default ModulesPage;
