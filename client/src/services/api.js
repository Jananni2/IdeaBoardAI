 const API_BASE = '/server/IdeaBoard';

async function getJson(endpoint) {
  const response = await fetch(`${API_BASE}${endpoint}`);

  if (!response.ok) {
    throw new Error(`Request failed: ${response.status}`);
  }

  return response.json();
}

async function postJson(endpoint, data) {
  const response = await fetch(`${API_BASE}${endpoint}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.error || `Request failed: ${response.status}`);
  }

  return result;
}
async function deleteJson(endpoint) {
  const response = await fetch(`${API_BASE}${endpoint}`, {
    method: 'DELETE'
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.error || `Request failed: ${response.status}`);
  }

  return result;
}
export function getModules() {
  return getJson('/modules');
}

export function getIdeas() {
  return getJson('/ideas');
}

export function submitIdea(idea) {
  return postJson('/ideas', idea);
}
export function voteIdea(userId, ideaId) {
  return postJson('/votes', { userId, ideaId });
}

export function getVotes(ideaId, userId) {
  const params = new URLSearchParams({ ideaId, userId });
  return getJson(`/votes?${params.toString()}`);
}

export function removeVote(userId, ideaId) {
  const params = new URLSearchParams({ userId, ideaId });
  return deleteJson(`/votes?${params.toString()}`);
}
export function getComments(ideaId) {
  const params = new URLSearchParams({ ideaId });
  return getJson(`/comments?${params.toString()}`);
}

export function addComment(userId, ideaId, text) {
  return postJson('/comments', { userId, ideaId, text });
}
export function deleteModule(moduleId) {
  return postJson('/admin/delete-module', { moduleId });
}

export function deleteIdea(ideaId) {
  return postJson('/admin/delete-idea', { ideaId });
}
export async function checkDuplicates(title, description) {
    return postJson('/check-duplicates', {
        title,
        description
    });
}
export function getDevelopmentSummary(ideaId) {
  const params = new URLSearchParams({ ideaId });
  return getJson(`/development-summary?${params.toString()}`);
}