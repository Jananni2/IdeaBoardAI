 
import { useMemo, useState } from 'react';
import IdeaList from './IdeaList';
import { deleteModule } from '../services/api';
 

function ModuleList({
  modules = [],
  ideas = [],
  isAdmin = false,
  onDataChanged
}) {
  const [deletingId, setDeletingId] = useState(null);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');

  const filteredModules = useMemo(() => {
    return modules.filter((module) =>
      (module.name || '')
        .toLowerCase()
        .includes(search.trim().toLowerCase())
    );
  }, [modules, search]);

  async function handleDelete(moduleId, moduleName) {
    const confirmed = window.confirm(
      `Delete the module "${moduleName}"? Its ideas will be kept but will no longer belong to this module.`
    );

    if (!confirmed) return;

    try {
      setDeletingId(moduleId);
      setError('');

      await deleteModule(moduleId);

      if (onDataChanged) {
        await onDataChanged();
      }
    } catch (err) {
      setError(err.message || 'Unable to delete module.');
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div className="module-list-container">
      <div className="module-toolbar">
        <div className="module-search">
          <span className="module-search-icon">⌕</span>
          <input
            type="text"
            placeholder="Search modules..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            aria-label="Search modules"
          />
          {search && (
            <button
              type="button"
              className="module-clear-search"
              onClick={() => setSearch('')}
              aria-label="Clear search"
            >
              ×
            </button>
          )}
        </div>

        <span className="module-total">
          {modules.length} {modules.length === 1 ? 'module' : 'modules'}
        </span>
      </div>

      {error && (
        <div className="module-error" role="alert">
          {error}
        </div>
      )}

      {modules.length === 0 ? (
        <div className="module-empty">
          <div className="module-empty-icon">▦</div>
          <h3>No modules yet</h3>
          <p>Modules created for your ideas will appear here.</p>
        </div>
      ) : filteredModules.length === 0 ? (
        <div className="module-empty">
          <div className="module-empty-icon">⌕</div>
          <h3>No matching modules</h3>
          <p>Try searching with a different module name.</p>
        </div>
      ) : (
        <div className="module-grid">
          {filteredModules.map((module, index) => {
            const moduleId = String(module.ROWID || module.id);

            const moduleIdeas = ideas.filter(
              (idea) => String(idea.moduleId) === moduleId
            );

            const description =
              module.description ||
              module.moduleDescription ||
              'Explore the ideas and feedback collected in this module.';

            return (
              <article className="module-card" key={moduleId || index}>
                <div className="module-card-top">
                  <div className="module-card-icon">
                    {String(module.name || 'M').charAt(0).toUpperCase()}
                  </div>

                  <span className="module-idea-count">
                    {moduleIdeas.length}{' '}
                    {moduleIdeas.length === 1 ? 'idea' : 'ideas'}
                  </span>
                </div>

                <h3 className="module-card-title">
                  {module.name || 'Untitled module'}
                </h3>

                <p className="module-card-description">
                  {description}
                </p>

                <div className="module-card-bottom">
                  <details className="module-details">
                    <summary>
                      <span>Explore ideas</span>
                      <span className="module-chevron">⌄</span>
                    </summary>

                    <div className="module-ideas">
                      {moduleIdeas.length > 0 ? (
                        <IdeaList ideas={moduleIdeas} />
                      ) : (
                        <p className="module-no-ideas">
                          No ideas have been added to this module yet.
                        </p>
                      )}
                    </div>
                  </details>

                  {isAdmin && (
                    <button
                      type="button"
                      className="module-delete-button"
                      onClick={() => handleDelete(moduleId, module.name)}
                      disabled={deletingId === moduleId}
                    >
                      {deletingId === moduleId
                        ? 'Deleting...'
                        : 'Delete'}
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}

export default ModuleList;
