 
import React, { useEffect, useMemo, useState } from "react";

const API_BASE = "/server/IdeaBoard";

function AdminPage() {
  const [ideas, setIdeas] = useState([]);
  const [filter, setFilter] = useState("All");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [actionMessage, setActionMessage] = useState("");
  const [actionLoadingId, setActionLoadingId] = useState(null);

  
 const [modules, setModules] = useState([]);
const [selectedModule, setSelectedModule] = useState("");
const [spreadsheetFile, setSpreadsheetFile] = useState(null);
const [uploadLoading, setUploadLoading] = useState(false);
const [uploadMessage, setUploadMessage] = useState("");
const [uploadError, setUploadError] = useState("");
  const fetchIdeas = async () => {
    try {
      setLoading(true);
      setError("");

      const response = await fetch(`${API_BASE}/ideas`);

      if (!response.ok) {
        throw new Error(`Failed to fetch ideas: ${response.status}`);
      }

      const result = await response.json();

      const ideaList = Array.isArray(result)
        ? result
        : result.ideas || result.data?.ideas || result.data || [];

      setIdeas(Array.isArray(ideaList) ? ideaList : []);
    } catch (err) {
      setError(err.message || "Unable to load ideas.");
    } finally {
      setLoading(false);
    }
  };
  const fetchModules = async () => {
  try {
    const response = await fetch(`${API_BASE}/modules`);
    if (!response.ok) {
      throw new Error("Failed to load modules");
    }

    const data = await response.json();

    const moduleList = Array.isArray(data)
      ? data
      : data.modules || data.data || [];

    setModules(moduleList);
  } catch (err) {
    console.error("Error loading modules:", err);
  }
};
useEffect(() => {
  fetchModules();
}, []);

  useEffect(() => {
    fetchIdeas();
  }, []);
  const handleSpreadsheetUpload = async () => {
  if (!selectedModule || !spreadsheetFile) {
    setUploadError("Select a module and an Excel file.");
    return;
  }

  if (!spreadsheetFile.name.toLowerCase().endsWith(".xlsx")) {
    setUploadError("Please select an .xlsx file.");
    return;
  }

  try {
    setUploadLoading(true);
    setUploadError("");
    setUploadMessage("");

    // Convert the selected Excel file to Base64.
    const base64 = await new Promise((resolve, reject) => {
      const reader = new FileReader();

      reader.onload = () => {
        const dataUrl = reader.result;
        resolve(dataUrl.split(",")[1]);
      };

      reader.onerror = () => reject(
        new Error("Could not read the selected file.")
      );

      reader.readAsDataURL(spreadsheetFile);
    });

    const response = await fetch(
      `${API_BASE}/admin/development-summary`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          moduleId: selectedModule,
          fileName: spreadsheetFile.name,
          fileBase64: base64,
        }),
      }
    );

    const result = await response.json();

    if (!response.ok) {
      throw new Error(
        result.details || result.error || "Spreadsheet processing failed."
      );
    }

    setUploadMessage(
      result.message || "Spreadsheet uploaded and agent triggered successfully."
    );

    setSpreadsheetFile(null);
    document.getElementById("development-spreadsheet").value = "";

  } catch (err) {
    setUploadError(err.message || "Unable to upload spreadsheet.");
  } finally {
    setUploadLoading(false);
  }
};

  // Handle admin moderation actions
  const handleModerationAction = async (idea, action) => {
    const ideaId = idea.ROWID || idea.id;

    if (!ideaId) {
      setActionError("Could not find the idea ID.");
      return;
    }

    try {
      setActionLoadingId(ideaId);
      setActionError("");
      setActionMessage("");

      const response = await fetch(`${API_BASE}/admin/moderate`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          ideaId: String(ideaId),
          action: action,
        }),
      });

      const result = await response.json();

      if (!response.ok) {
        throw new Error(
          result.error || result.message || "Moderation action failed."
        );
      }

      const messages = {
        approve: "Idea approved successfully.",
        decline: "Idea declined successfully.",
        keep_review: "Idea kept in the review queue.",
      };

      setActionMessage(result.message || messages[action]);

      await fetchIdeas();
    } catch (err) {
      setActionError(err.message || "Unable to process this action.");
    } finally {
      setActionLoadingId(null);
    }
  };


  const moderationQueue = useMemo(() => {
    return ideas.filter((idea) => {
      const status = (idea.moderationStatus || "").toLowerCase();

      return status === "flagged" || status === "pending review";
    });
  }, [ideas]);

  const filteredIdeas = moderationQueue.filter((idea) => {
    if (filter === "All") return true;

    return (
      (idea.moderationStatus || "").toLowerCase() ===
      filter.toLowerCase()
    );
  });

  const approvedIdeas = ideas.filter(
    (idea) =>
      (idea.moderationStatus || "").toLowerCase() === "approved"
  );

  const approvedCount = approvedIdeas.length;

  const flaggedCount = ideas.filter(
    (idea) =>
      (idea.moderationStatus || "").toLowerCase() === "flagged"
  ).length;

  const pendingCount = ideas.filter(
    (idea) =>
      (idea.moderationStatus || "").toLowerCase() === "pending review"
  ).length;

  return (
    <main className="admin-dashboard">
      <div className="admin-header">
        <div>
          <span className="admin-eyebrow">IDEABOARD AI</span>
          <h1>Admin Dashboard</h1>
          <p>Monitor submissions and review AI moderation results.</p>
        </div>

        <button
          className="admin-refresh"
          onClick={fetchIdeas}
          disabled={loading || actionLoadingId !== null}
        >
          {loading ? "Loading..." : "↻ Refresh"}
        </button>
      </div>

      {/* Dashboard Statistics */}
      <section className="admin-stats">
        <div className="admin-stat-card">
          <span>Total Ideas</span>
          <h2>{ideas.length}</h2>
        </div>

        <div className="admin-stat-card">
          <span>Approved</span>
          <h2>{approvedCount}</h2>
        </div>

        <div className="admin-stat-card">
          <span>Flagged</span>
          <h2>{flaggedCount}</h2>
        </div>

        <div className="admin-stat-card">
          <span>Pending Review</span>
          <h2>{pendingCount}</h2>
        </div>
      </section>
      {/* DEVELOPMENT SPREADSHEET UPLOAD */}
<section className="moderation-section">
  <div className="moderation-heading">
    <div>
      <h2>Development Updates</h2>
      <p>
        Upload the latest development spreadsheet for a module.
      </p>
    </div>
  </div>

  {uploadMessage && (
    <div className="admin-success">
      {uploadMessage}
    </div>
  )}

  {uploadError && (
    <div className="admin-error">
      {uploadError}
    </div>
  )}

  <div className="development-upload-form">

    <label htmlFor="development-module">
      Select Module
    </label>

    <select
      id="development-module"
      value={selectedModule}
      onChange={(e) => setSelectedModule(e.target.value)}
      disabled={uploadLoading}
    >
      <option value="">Choose a module</option>

      {modules.map((module) => {
        const id = module.ROWID || module.moduleId || module.id;

        return (
          <option key={id} value={id}>
            {module.name || module.moduleName}
          </option>
        );
      })}
    </select>

    <label htmlFor="development-spreadsheet">
      Choose Excel Spreadsheet (.xlsx)
    </label>

    <input
      id="development-spreadsheet"
      type="file"
      accept=".xlsx"
      disabled={uploadLoading}
      onChange={(e) =>
        setSpreadsheetFile(e.target.files[0] || null)
      }
    />

    {spreadsheetFile && (
      <p className="admin-message">
        Selected: {spreadsheetFile.name}
      </p>
    )}

    <button
      className="moderation-approve"
      onClick={handleSpreadsheetUpload}
      disabled={uploadLoading || !selectedModule || !spreadsheetFile}
    >
      {uploadLoading
        ? "Processing spreadsheet..."
        : "Upload & Generate Summary"}
    </button>

  </div>
</section>

      {/* MODERATION QUEUE */}
      <section className="moderation-section">
        <div className="moderation-heading">
          <div>
            <h2>Moderation Queue</h2>
            <p>Review ideas identified by the AI moderation agent.</p>
          </div>

          <span className="queue-count">
            {moderationQueue.length} to review
          </span>
        </div>

        <div className="admin-filters">
          {["All", "Flagged", "Pending Review"].map((item) => (
            <button
              key={item}
              className={filter === item ? "active" : ""}
              onClick={() => setFilter(item)}
            >
              {item}
            </button>
          ))}
        </div>

        {actionMessage && (
          <div className="admin-success">
            {actionMessage}
          </div>
        )}

        {actionError && (
          <div className="admin-error">
            {actionError}
          </div>
        )}

        {loading && (
          <p className="admin-message">Loading ideas...</p>
        )}

        {error && (
          <div className="admin-error">
            {error}
            <button onClick={fetchIdeas}>Try again</button>
          </div>
        )}

        {!loading && !error && filteredIdeas.length === 0 && (
          <div className="admin-empty">
            <h3>No ideas to review</h3>
            <p>There are no ideas in this moderation category.</p>
          </div>
        )}

        <div className="moderation-list">
          {filteredIdeas.map((idea) => {
            const ideaId = idea.ROWID || idea.id;
            const isProcessing = actionLoadingId === ideaId;

            return (
              <article
                className="moderation-card"
                key={ideaId}
              >
                <div className="moderation-card-top">
                  <span
                    className={`moderation-badge ${
                      (idea.moderationStatus || "").toLowerCase() === "flagged"
                        ? "flagged"
                        : "pending"
                    }`}
                  >
                    {idea.moderationStatus}
                  </span>

                  <span className="moderation-category">
                    {idea.moderationCategory || "Uncategorized"}
                  </span>
                </div>

                <h3>{idea.title}</h3>

                <p className="moderation-description">
                  {idea.description}
                </p>

                <div className="moderation-reason">
                  <strong>AI moderation reason</strong>
                  <p>
                    {idea.moderationReason || "No reason provided."}
                  </p>
                </div>

                <div className="moderation-card-footer">
                  <span>
                    Submitted by: {idea.username || "Unknown user"}
                  </span>

                  <span>
                    Confidence:{" "}
                    {idea.moderationConfidence != null
                      ? `${(
                          Number(idea.moderationConfidence) * 100
                        ).toFixed(0)}%`
                      : "N/A"}
                  </span>
                </div>

                <div className="moderation-actions">
                  <button
                    className="moderation-approve"
                    onClick={() =>
                      handleModerationAction(idea, "approve")
                    }
                    disabled={actionLoadingId !== null}
                  >
                    {isProcessing ? "Processing..." : "Approve"}
                  </button>

                  <button
                    className="moderation-decline"
                    onClick={() =>
                      handleModerationAction(idea, "decline")
                    }
                    disabled={actionLoadingId !== null}
                  >
                    Decline
                  </button>

                  <button
                    className="moderation-review"
                    onClick={() =>
                      handleModerationAction(idea, "keep_review")
                    }
                    disabled={actionLoadingId !== null}
                  >
                    Keep for Review
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      </section>

     
    </main>
  );
}

export default AdminPage;
