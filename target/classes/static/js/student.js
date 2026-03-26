/* =============================================
   ExamNova — Student Dashboard + Exam Engine
   ============================================= */


// ── Exam engine state ─────────────────────────
let examState = {
  sessionId:       null,
  questions:       [],
  answers:         {},
  currentIndex:    0,
  timerInterval:   null,
  secondsLeft:     0,
  examId:          null
};

// ── Dashboard Init ────────────────────────────
window.addEventListener('DOMContentLoaded', () => {
  const page = window.location.pathname;

  if (page.includes('student-dashboard')) {
    if (!requireAuth('ROLE_STUDENT')) return;
    document.getElementById('student-name').textContent =
      localStorage.getItem('firstName') + ' ' +
      localStorage.getItem('lastName');
    loadAvailableExams();
    setupAntiCheat();
  }

  if (page.includes('take-exam')) {
    if (!requireAuth('ROLE_STUDENT')) return;
    const examId = new URLSearchParams(window.location.search).get('examId');
    if (!examId) { window.location.href = 'student-dashboard.html'; return; }
    examState.examId = examId;
    startExam(examId);
    setupAntiCheat();
  }
});

function showSection(name) {
  ['exams','results'].forEach(s =>
    document.getElementById(`section-${s}`)
      .classList.toggle('d-none', s !== name));
  if (name === 'results') loadMyResults();
}

// ── Load Available Exams ──────────────────────
async function loadAvailableExams() {
  const container = document.getElementById('exams-container');
  try {
    const res   = await authFetch(`${API}/student/exams`);
    const exams = await res.json();

    if (!exams.length) {
      container.innerHTML = `
        <div class="col-12 text-center py-5 text-muted">
          <i class="bi bi-journal-x fs-1"></i>
          <p class="mt-2">No exams available right now.</p>
        </div>`;
      return;
    }

    container.innerHTML = exams.map(ex => `
      <div class="col-md-4">
        <div class="card h-100">
          <div class="card-body">
            <div class="d-flex justify-content-between mb-2">
              <span class="badge bg-secondary">${ex.courseCode}</span>
              <span class="badge badge-${ex.status?.toLowerCase()}">${ex.status}</span>
            </div>
            <h6 class="fw-bold">${ex.title}</h6>
            <p class="text-muted small mb-2">
              <i class="bi bi-clock me-1"></i>${ex.durationMinutes} minutes<br/>
              <i class="bi bi-question-circle me-1"></i>${ex.totalQuestions} questions<br/>
              <i class="bi bi-calendar me-1"></i>${new Date(ex.startTime).toLocaleString()}
            </p>
          </div>
          <div class="card-footer">
            ${ex.status === 'ONGOING'
              ? `<a href="take-exam.html?examId=${ex.id}"
                    class="btn btn-primary btn-sm w-100">
                    <i class="bi bi-play-circle me-1"></i>Start Exam
                 </a>`
              : `<button class="btn btn-secondary btn-sm w-100" disabled>
                    ${ex.status === 'SCHEDULED' ? 'Not Started Yet' : ex.status}
                 </button>`
            }
          </div>
        </div>
      </div>`).join('');
  } catch (e) {
    container.innerHTML = '<div class="col-12 text-center text-danger">Failed to load exams</div>';
  }
}

// ── Start Exam ────────────────────────────────
async function startExam(examId) {
  try {
    const res  = await authFetch(`${API}/student/exams/${examId}/start`, {
      method: 'POST'
    });
    if (!res.ok) {
      const err = await res.json();
      alert(err.message || 'Cannot start exam');
      window.location.href = 'student-dashboard.html';
      return;
    }
    const data = await res.json();

    examState.sessionId    = data.sessionId;
    examState.questions    = data.questions;
    examState.secondsLeft  = data.durationMinutes * 60;
    examState.currentIndex = 0;

    document.getElementById('exam-title').textContent = data.examTitle;

    renderQuestion(0);
    buildQuestionNav();
    startTimer();
    requestFullscreen();

  } catch (e) {
    alert('Failed to start exam. Please try again.');
    window.location.href = 'student-dashboard.html';
  }
}

// ── Render Current Question ───────────────────
function renderQuestion(index) {
  const q = examState.questions[index];
  if (!q) return;

  examState.currentIndex = index;
  document.getElementById('question-number').textContent =
    `Question ${index + 1} of ${examState.questions.length}`;
  document.getElementById('question-marks').textContent =
    `${q.marks} mark${q.marks > 1 ? 's' : ''}`;
  document.getElementById('question-text').textContent = q.questionText;

  const area = document.getElementById('answer-area');
  const saved = examState.answers[q.id] || '';

  if (q.questionType === 'MULTIPLE_CHOICE') {
    area.innerHTML = ['A','B','C','D'].map(opt => {
      const text = q[`option${opt}`];
      if (!text) return '';
      return `
        <div class="form-check mb-2">
          <input class="form-check-input" type="radio"
                 name="answer" id="opt${opt}" value="${opt}"
                 ${saved === opt ? 'checked' : ''}
                 onchange="saveCurrentAnswer('${opt}')"/>
          <label class="form-check-label" for="opt${opt}">
            <strong>${opt}.</strong> ${text}
          </label>
        </div>`;
    }).join('');
  } else if (q.questionType === 'TRUE_FALSE') {
    area.innerHTML = ['TRUE','FALSE'].map(val => `
      <div class="form-check mb-2">
        <input class="form-check-input" type="radio"
               name="answer" id="opt${val}" value="${val}"
               ${saved === val ? 'checked' : ''}
               onchange="saveCurrentAnswer('${val}')"/>
        <label class="form-check-label" for="opt${val}">${val}</label>
      </div>`).join('');
  } else {
    area.innerHTML = `
      <textarea class="form-control" rows="5"
                placeholder="Type your answer here..."
                onchange="saveCurrentAnswer(this.value)"
                oninput="saveCurrentAnswer(this.value)">${saved}</textarea>`;
  }

  // Update nav buttons
  document.getElementById('prev-btn').disabled = index === 0;
  document.getElementById('next-btn').disabled =
    index === examState.questions.length - 1;

  updateQuestionNav();
}

// ── Save Answer ───────────────────────────────
async function saveCurrentAnswer(value) {
  const q = examState.questions[examState.currentIndex];
  examState.answers[q.id] = value;
  updateQuestionNav();

  // Auto-save to server
  try {
    await authFetch(`${API}/student/answers/save`, {
      method: 'POST',
      body: JSON.stringify({
        sessionId:  examState.sessionId,
        questionId: q.id,
        answerText: value
      })
    });
  } catch (e) { console.warn('Auto-save failed:', e); }
}

function navigateQuestion(direction) {
  const next = examState.currentIndex + direction;
  if (next >= 0 && next < examState.questions.length) {
    renderQuestion(next);
  }
}

// ── Question Navigator ────────────────────────
function buildQuestionNav() {
  const nav = document.getElementById('question-nav');
  nav.innerHTML = examState.questions.map((q, i) => `
    <button class="btn q-btn unanswered" id="nav-btn-${i}"
            onclick="renderQuestion(${i})">${i + 1}</button>
  `).join('');
}

function updateQuestionNav() {
  examState.questions.forEach((q, i) => {
    const btn = document.getElementById(`nav-btn-${i}`);
    if (!btn) return;
    btn.className = 'btn q-btn ' + (
      i === examState.currentIndex ? 'current' :
      examState.answers[q.id]      ? 'answered' : 'unanswered'
    );
  });
}

// ── Timer ─────────────────────────────────────
function startTimer() {
  examState.timerInterval = setInterval(() => {
    examState.secondsLeft--;
    const m = Math.floor(examState.secondsLeft / 60);
    const s = examState.secondsLeft % 60;
    const display = `${String(m).padStart(2,'0')}:${String(s).padStart(2,'0')}`;
    const el = document.getElementById('exam-timer');
    el.textContent = display;

    if (examState.secondsLeft <= 300) el.className = 'warning';
    if (examState.secondsLeft <= 60)  el.className = 'danger';
    if (examState.secondsLeft <= 0) {
      clearInterval(examState.timerInterval);
      submitExam(true);
    }
  }, 1000);
}

// ── Submit Exam ───────────────────────────────
function confirmSubmit() {
  const answered  = Object.keys(examState.answers).length;
  const total     = examState.questions.length;
  const unanswered = total - answered;
  document.getElementById('submit-summary').innerHTML = `
    <p>You have answered <strong>${answered}</strong> of
       <strong>${total}</strong> questions.</p>
    ${unanswered > 0
      ? `<div class="alert alert-warning">
           ${unanswered} question(s) unanswered.
         </div>`
      : '<div class="alert alert-success">All questions answered!</div>'}`;
  new bootstrap.Modal(document.getElementById('submitModal')).show();
}

async function submitExam(auto = false) {
  clearInterval(examState.timerInterval);
  bootstrap.Modal.getInstance(
    document.getElementById('submitModal'))?.hide();

  try {
    const res = await authFetch(`${API}/student/exams/submit`, {
      method: 'POST',
      body: JSON.stringify({
        sessionId: examState.sessionId,
        answers:   examState.answers
      })
    });

    if (res.ok) {
      alert(auto
        ? 'Time is up! Your exam has been submitted automatically.'
        : 'Exam submitted successfully!');
      window.location.href = 'student-dashboard.html';
    }
  } catch (e) {
    alert('Submission failed. Please try again.');
  }
}

// ── Anti-Cheat ────────────────────────────────
function setupAntiCheat() {
  // Tab switch detection
  document.addEventListener('visibilitychange', () => {
    if (document.hidden && examState.sessionId) {
      authFetch(`${API}/student/violations/tab`, {
        method: 'POST',
        body: JSON.stringify({ sessionId: examState.sessionId })
      });
      showToast('⚠️ Tab switch detected and logged!', 'warning');
    }
  });

  // Fullscreen exit detection
  document.addEventListener('fullscreenchange', () => {
    if (!document.fullscreenElement && examState.sessionId) {
      authFetch(`${API}/student/violations/screen`, {
        method: 'POST',
        body: JSON.stringify({ sessionId: examState.sessionId })
      });
      showToast('⚠️ Fullscreen exit detected!', 'warning');
    }
  });
}

function requestFullscreen() {
  document.documentElement.requestFullscreen?.()
    .catch(() => console.log('Fullscreen not available'));
}

// ── My Results ────────────────────────────────
async function loadMyResults() {
  const tbody = document.getElementById('results-table-body');
  try {
    const res     = await authFetch(`${API}/student/results`);
    const results = await res.json();

    if (!results.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center py-3 text-muted">No results yet</td></tr>';
      return;
    }
    tbody.innerHTML = results.map(r => `
      <tr>
        <td>${r.examTitle}</td>
        <td><span class="badge bg-secondary">${r.courseCode}</span></td>
        <td>${r.totalMarksObtained}/${r.totalMarksAvailable}
            <span class="text-muted">(${r.percentage?.toFixed(1)}%)</span></td>
        <td><span class="badge ${gradeColor(r.grade)}">${r.grade}</span></td>
        <td><span class="badge ${r.passed ? 'bg-success' : 'bg-danger'}">
          ${r.passed ? 'PASSED' : 'FAILED'}
        </span></td>
        <td>${new Date(r.calculatedAt).toLocaleDateString()}</td>
      </tr>`).join('');
  } catch (e) {
    tbody.innerHTML = '<tr><td colspan="6" class="text-center text-danger">Failed to load results</td></tr>';
  }
}

function gradeColor(grade) {
  return { A:'bg-success', B:'bg-primary', C:'bg-info',
           D:'bg-warning', F:'bg-danger' }[grade] || 'bg-secondary';
}