/* =============================================
   ExamNova — Auth (Login / Logout)
   ============================================= */

var API = 'http://localhost:8080/api';

// ── Login Form Handler ────────────────────────
document.getElementById('login-form')
  ?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const email    = document.getElementById('email').value.trim();
    const password = document.getElementById('password').value;
    const btn      = document.getElementById('login-btn');
    const spinner  = document.getElementById('btn-spinner');
    const btnText  = document.getElementById('btn-text');

    // Show loading state
    btn.disabled   = true;
    spinner.classList.remove('d-none');
    btnText.textContent = 'Signing in...';

    try {
      const res = await fetch(`${API}/auth/login`, {
        method:  'POST',
        headers: { 'Content-Type': 'application/json' },
        body:    JSON.stringify({ email, password })
      });

      const data = await res.json();

      if (!res.ok) {
        showLoginAlert(data.message || 'Invalid email or password', 'danger');
        return;
      }

      // Store token and user info
      localStorage.setItem('token',     data.token);
      localStorage.setItem('userId',    data.userId);
      localStorage.setItem('firstName', data.firstName);
      localStorage.setItem('lastName',  data.lastName);
      localStorage.setItem('email',     data.email);
      localStorage.setItem('role',      data.role);

      // Redirect based on role
      const role = data.role;
      if (role === 'ROLE_ADMIN') {
        window.location.href = 'admin-dashboard.html';
      } else if (role === 'ROLE_LECTURER') {
        window.location.href = 'lecturer-dashboard.html';
      } else if (role === 'ROLE_STUDENT') {
        window.location.href = 'student-dashboard.html';
      }

    } catch (err) {
      showLoginAlert('Cannot connect to server. Is the app running?', 'danger');
    } finally {
      btn.disabled = false;
      spinner.classList.add('d-none');
      btnText.textContent = 'Sign In';
    }
});

// ── Helpers ───────────────────────────────────
function showLoginAlert(msg, type) {
  const el = document.getElementById('login-alert');
  el.className = `alert alert-${type}`;
  el.textContent = msg;
  el.classList.remove('d-none');
}

function togglePassword() {
  const pwd  = document.getElementById('password');
  const icon = document.getElementById('eye-icon');
  if (pwd.type === 'password') {
    pwd.type = 'text';
    icon.className = 'bi bi-eye-slash';
  } else {
    pwd.type = 'password';
    icon.className = 'bi bi-eye';
  }
}

// ── Auth Guard — call on every protected page ─
function requireAuth(expectedRole = null) {
  const token = localStorage.getItem('token');
  const role  = localStorage.getItem('role');

  if (!token) {
    window.location.href = 'login.html';
    return false;
  }
  if (expectedRole && role !== expectedRole) {
    window.location.href = 'login.html';
    return false;
  }
  return true;
}

// ── Logout ────────────────────────────────────
function logout() {
  localStorage.clear();
  window.location.href = 'login.html';
}

// ── Authenticated fetch wrapper ───────────────
async function authFetch(url, options = {}) {
  const token = localStorage.getItem('token');
  return fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
      ...options.headers
    }
  });
}

// ── Show toast notification ───────────────────
function showToast(message, type = 'success') {
  let box = document.getElementById('alert-box');
  if (!box) {
    box = document.createElement('div');
    box.id = 'alert-box';
    document.body.appendChild(box);
  }
  const id   = 'toast-' + Date.now();
  const html = `
    <div id="${id}" class="alert alert-${type} alert-dismissible shadow" role="alert">
      ${message}
      <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>`;
  box.insertAdjacentHTML('beforeend', html);
  setTimeout(() => document.getElementById(id)?.remove(), 4000);
}