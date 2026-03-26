/* =============================================
   ExamNova — Lecturer Dashboard Logic
   ============================================= */


window.addEventListener('DOMContentLoaded', () => {
  if (!requireAuth('ROLE_LECTURER')) return;
  document.getElementById('lecturer-name').textContent =
    localStorage.getItem('firstName') + ' ' +
    localStorage.getItem('lastName');
  loadMyExams();
  setupCreateExamForm();
  setupAddQuestionForm();
});

function showSection(name) {
  ['exams','create-exam','questions','add-question'].forEach(s =>
    document.getElementById(`section-${s}`)
      .classList.toggle('d-none', s !== name));
}

// ── Load Exams ────────────────────────────────
async function loadMyExams() {
  const tbody = document.getElementById('exams-body');
  try {
    const res   = await authFetch(`${API}/exams/my-exams`);
    const exams = await res.json();

    if (!exams.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center py-3 text-muted">No exams yet</td></tr>';
      return;
    }
    tbody.innerHTML = exams.map(ex => `
      <tr>
        <td>${ex.title}</td>
        <td><span class="badge bg-secondary">${ex.courseCode}</span></td>
        <td><span class="badge badge-${ex.status?.toLowerCase()}">${ex.status}</span></td>
        <td>${new Date(ex.startTime).toLocaleString()}</td>
        <td>${ex.durationMinutes} min</td>
        <td>
          ${ex.status === 'DRAFT'
            ? `<button class="btn btn-sm btn-success me-1"
                       onclick="publishExam(${ex.id})">
                 <i class="bi bi-send"></i> Publish
               </button>`
            : ''}
          ${ex.status !== 'CANCELLED' && ex.status !== 'COMPLETED'
            ? `<button class="btn btn-sm btn-danger"
                       onclick="cancelExam(${ex.id})">
                 <i class="bi bi-x-circle"></i>
               </button>`
            : ''}
          <button class="btn btn-sm btn-outline-primary ms-1"
                  onclick="viewResults(${ex.id})">
            <i class="bi bi-bar-chart"></i>
          </button>
        </td>
      </tr>`).join('');
  } catch (e) { showToast('Failed to load exams', 'danger'); }
}

async function publishExam(id) {
  if (!confirm('Publish this exam? Students will be notified.')) return;
  try {
    const res = await authFetch(`${API}/exams/${id}/publish`, { method: 'PUT' });
    if (res.ok) { showToast('Exam published!'); loadMyExams(); }
    else { const e = await res.json(); showToast(e.message, 'danger'); }
  } catch (e) { showToast('Failed to publish', 'danger'); }
}

async function cancelExam(id) {
  if (!confirm('Cancel this exam?')) return;
  try {
    await authFetch(`${API}/exams/${id}/cancel`, { method: 'PUT' });
    showToast('Exam cancelled');
    loadMyExams();
  } catch (e) { showToast('Failed to cancel', 'danger'); }
}

async function viewResults(examId) {
  try {
    const res     = await authFetch(`${API}/exams/${examId}/results`);
    const results = await res.json();
    if (!results.length) { showToast('No results yet', 'warning'); return; }

    const summary = results.map(r =>
      `${r.studentName}: ${r.totalMarksObtained}/${r.totalMarksAvailable} — ${r.grade}`
    ).join('\n');
    alert(`Results for Exam:\n\n${summary}`);
  } catch (e) { showToast('Failed to load results', 'danger'); }
}

// ── Create Exam Form ──────────────────────────
function setupCreateExamForm() {
  document.getElementById('create-exam-form')
    .addEventListener('submit', async (e) => {
      e.preventDefault();
      const randomize = document.getElementById('ex-randomize').checked;
      const body = {
        title:             document.getElementById('ex-title').value,
        instructions:      document.getElementById('ex-instructions').value,
        courseId:          parseInt(document.getElementById('ex-course').value),
        durationMinutes:   parseInt(document.getElementById('ex-duration').value),
        startTime:         document.getElementById('ex-start').value,
        endTime:           document.getElementById('ex-end').value,
        totalQuestions:    parseInt(document.getElementById('ex-questions').value),
        totalMarks:        parseInt(document.getElementById('ex-marks').value),
        passingMarks:      parseInt(document.getElementById('ex-passing').value),
        randomizeQuestions: randomize,
        randomizeOptions:   randomize,
        maxAttempts:        1
      };
      try {
        const res = await authFetch(`${API}/exams`, {
          method: 'POST', body: JSON.stringify(body)
        });
        if (res.ok) {
          showToast('Exam created successfully!');
          document.getElementById('create-exam-form').reset();
          showSection('exams');
          loadMyExams();
        } else {
          const err = await res.json();
          showToast(err.message || 'Failed to create exam', 'danger');
        }
      } catch (e) { showToast('Error creating exam', 'danger'); }
    });
}

// ── Question Bank ─────────────────────────────
async function loadQuestions() {
  const courseId = document.getElementById('qbank-course-id').value;
  if (!courseId) { showToast('Enter a course ID', 'warning'); return; }
  const tbody = document.getElementById('questions-body');
  try {
    const res  = await authFetch(`${API}/questions/course/${courseId}`);
    const qs   = await res.json();
    if (!qs.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center py-3 text-muted">No questions found</td></tr>';
      return;
    }
    tbody.innerHTML = qs.map((q, i) => `
      <tr>
        <td>${i+1}</td>
        <td>${q.questionText.substring(0, 60)}...</td>
        <td><span class="badge bg-info text-dark">${q.questionType}</span></td>
        <td><span class="badge bg-secondary">${q.difficultyLevel}</span></td>
        <td>${q.marks}</td>
        <td>
          <button class="btn btn-sm btn-outline-danger"
                  onclick="deleteQuestion(${q.id})">
            <i class="bi bi-trash"></i>
          </button>
        </td>
      </tr>`).join('');
  } catch (e) { showToast('Failed to load questions', 'danger'); }
}

async function deleteQuestion(id) {
  if (!confirm('Delete this question?')) return;
  try {
    await authFetch(`${API}/questions/${id}`, { method: 'DELETE' });
    showToast('Question deleted');
    loadQuestions();
  } catch (e) { showToast('Failed to delete', 'danger'); }
}

// ── Add Question Form ─────────────────────────
function toggleOptions(type) {
  document.getElementById('mcq-options')
    .classList.toggle('d-none', type !== 'MULTIPLE_CHOICE');
  document.getElementById('answer-field')
    .classList.toggle('d-none', type === 'ESSAY');
}

function setupAddQuestionForm() {
  document.getElementById('add-question-form')
    .addEventListener('submit', async (e) => {
      e.preventDefault();
      const type = document.getElementById('q-type').value;
      const body = {
        questionText:    document.getElementById('q-text').value,
        questionType:    type,
        difficultyLevel: document.getElementById('q-difficulty').value,
        courseId:        parseInt(document.getElementById('q-course').value),
        topic:           document.getElementById('q-topic').value,
        marks:           parseInt(document.getElementById('q-marks').value),
        optionA:         document.getElementById('q-optA')?.value,
        optionB:         document.getElementById('q-optB')?.value,
        optionC:         document.getElementById('q-optC')?.value,
        optionD:         document.getElementById('q-optD')?.value,
        correctAnswer:   document.getElementById('q-answer')?.value
      };
      try {
        const res = await authFetch(`${API}/questions`, {
          method: 'POST', body: JSON.stringify(body)
        });
        if (res.ok) {
          showToast('Question added!');
          document.getElementById('add-question-form').reset();
          toggleOptions('');
        } else {
          const err = await res.json();
          showToast(err.message || 'Failed', 'danger');
        }
      } catch (e) { showToast('Error adding question', 'danger'); }
    });
}