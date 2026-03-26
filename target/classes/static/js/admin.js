/* =============================================
   ExamNova — Admin Dashboard Logic
   ============================================= */

let allUsers = [];

// ── Init ──────────────────────────────────────
window.addEventListener('DOMContentLoaded', () => {
  if (!requireAuth('ROLE_ADMIN')) return;
  const firstName = localStorage.getItem('firstName') || '';
const lastName  = localStorage.getItem('lastName')  || '';
document.getElementById('admin-name').textContent = `${firstName} ${lastName}`;
  loadStats();
  loadUsers();
  setupRegisterForm();
});

// ── Section switcher ──────────────────────────
function showSection(name) {
  ['users','register','exams'].forEach(s => {
    document.getElementById(`section-${s}`)
      .classList.toggle('d-none', s !== name);
  });
  if (name === 'exams') loadExams();
}

// ── Stats ─────────────────────────────────────
async function loadStats() {
  try {
    const [usersRes, studentsRes, lecturersRes, examsRes] = await Promise.all([
      authFetch(`${API}/admin/users`),
      authFetch(`${API}/admin/users/students`),
      authFetch(`${API}/admin/users/lecturers`),
      authFetch(`${API}/exams`)
    ]);
    const users     = await usersRes.json();
    const students  = await studentsRes.json();
    const lecturers = await lecturersRes.json();
    const exams     = await examsRes.json();

    document.getElementById('total-users').textContent     = users.length;
    document.getElementById('total-students').textContent  = students.length;
    document.getElementById('total-lecturers').textContent = lecturers.length;
    document.getElementById('total-exams').textContent     = exams.length || 0;
  } catch (e) {
    console.error('Stats error:', e);
  }
}

// ── Users Table ───────────────────────────────
async function loadUsers() {
  try {
    const res  = await authFetch(`${API}/admin/users`);
    allUsers   = await res.json();
    renderUsers(allUsers);
  } catch (e) {
    showToast('Failed to load users', 'danger');
  }
}

function renderUsers(users) {
  const tbody = document.getElementById('users-table-body');
  if (!users.length) {
    tbody.innerHTML = '<tr><td colspan="6" class="text-center py-3 text-muted">No users found</td></tr>';
    return;
  }
  tbody.innerHTML = users.map((u, i) => `
    <tr>
      <td>${i + 1}</td>
      <td>${u.firstName} ${u.lastName}</td>
      <td>${u.email}</td>
      <td>${u.roles?.map(r =>
        `<span class="badge bg-primary">${r.replace('ROLE_','')}</span>`
      ).join(' ')}</td>
      <td>
        <span class="badge ${u.enabled ? 'bg-success' : 'bg-secondary'}">
          ${u.enabled ? 'Active' : 'Disabled'}
        </span>
      </td>
      <td>
        <button class="btn btn-sm btn-outline-warning me-1"
                onclick="toggleUser(${u.id})">
          <i class="bi bi-toggle-on"></i>
        </button>
        <button class="btn btn-sm btn-outline-danger"
                onclick="deleteUser(${u.id}, '${u.firstName}')">
          <i class="bi bi-trash"></i>
        </button>
      </td>
    </tr>`).join('');
}

function searchUsers(query) {
  const filtered = allUsers.filter(u =>
    (u.firstName + ' ' + u.lastName + ' ' + u.email)
      .toLowerCase().includes(query.toLowerCase())
  );
  renderUsers(filtered);
}

function filterByRole(filter) {
  if (filter === 'all') { renderUsers(allUsers); return; }
  const role = filter === 'students' ? 'ROLE_STUDENT' : 'ROLE_LECTURER';
  renderUsers(allUsers.filter(u => u.roles?.includes(role)));
}

async function toggleUser(id) {
  try {
    await authFetch(`${API}/admin/users/${id}/toggle`, { method: 'PUT' });
    showToast('User status updated');
    loadUsers();
    loadStats();
  } catch (e) { showToast('Failed to toggle user', 'danger'); }
}

async function deleteUser(id, name) {
  if (!confirm(`Delete user "${name}"? This cannot be undone.`)) return;
  try {
    await authFetch(`${API}/admin/users/${id}`, { method: 'DELETE' });
    showToast(`User "${name}" deleted`);
    loadUsers();
    loadStats();
  } catch (e) { showToast('Failed to delete user', 'danger'); }
}

// ── Register Form ─────────────────────────────
function setupRegisterForm() {
  document.getElementById('register-form')
    .addEventListener('submit', async (e) => {
      e.preventDefault();
      const body = {
        firstName:   document.getElementById('reg-firstname').value,
        lastName:    document.getElementById('reg-lastname').value,
        email:       document.getElementById('reg-email').value,
        password:    document.getElementById('reg-password').value,
        role:        document.getElementById('reg-role').value,
        phoneNumber: document.getElementById('reg-phone').value
      };
      try {
        const res = await authFetch(`${API}/auth/register`, {
          method: 'POST',
          body:   JSON.stringify(body)
        });
        if (!res.ok) {
          const err = await res.json();
          showToast(err.message || 'Registration failed', 'danger');
          return;
        }
        showToast(`User created successfully!`);
        document.getElementById('register-form').reset();
        showSection('users');
        loadUsers();
        loadStats();
      } catch (e) { showToast('Error creating user', 'danger'); }
    });
}

// ── Exams Table ───────────────────────────────
async function loadExams() {
  try {
    const res   = await authFetch(`${API}/exams`);
    const exams = await res.json();
    const tbody = document.getElementById('exams-table-body');

    if (!exams.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center py-3 text-muted">No exams yet</td></tr>';
      return;
    }
    tbody.innerHTML = exams.map((ex, i) => `
      <tr>
        <td>${i + 1}</td>
        <td>${ex.title}</td>
        <td><span class="badge bg-secondary">${ex.courseCode}</span></td>
        <td><span class="badge badge-${ex.status?.toLowerCase()}">${ex.status}</span></td>
        <td>${new Date(ex.startTime).toLocaleString()}</td>
        <td>${ex.durationMinutes} min</td>
      </tr>`).join('');
  } catch (e) { showToast('Failed to load exams', 'danger'); }
}