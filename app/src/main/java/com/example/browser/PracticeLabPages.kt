package com.example.browser

import com.example.data.ai.PracticePageType

object PracticeLabPages {

    fun resolvePracticePage(url: String): PracticePageType? {
        return when {
            url.startsWith(PracticePageType.QUIZ.url) -> PracticePageType.QUIZ
            url.startsWith(PracticePageType.FORM.url) -> PracticePageType.FORM
            url.startsWith(PracticePageType.TASKS.url) -> PracticePageType.TASKS
            url.startsWith(PracticePageType.HOME.url) -> PracticePageType.HOME
            else -> null
        }
    }

    fun htmlFor(type: PracticePageType): String = when (type) {
        PracticePageType.HOME -> homeHtml()
        PracticePageType.QUIZ -> quizHtml()
        PracticePageType.FORM -> formHtml()
        PracticePageType.TASKS -> tasksHtml()
    }

    private const val SHARED_CSS = """
      * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
      body { margin: 0; padding: 18px 16px 40px; background: #0B0F17; color: #F1F5F9; line-height: 1.48; }
      .wrap { max-width: 680px; margin: 0 auto; }
      .pill { display: inline-block; padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; letter-spacing: 0.4px; text-transform: uppercase; background: #064E3B; color: #6EE7B7; border: 1px solid #10B981; margin-bottom: 10px; }
      .pill-blue { background: #172554; color: #93C5FD; border-color: #3B82F6; }
      h1 { font-size: 24px; margin: 4px 0 8px; letter-spacing: -0.3px; }
      p.lead { color: #94A3B8; font-size: 14px; margin: 0 0 18px; }
      .card { background: #131B2B; border: 1px solid #1E293B; border-radius: 16px; padding: 16px; margin-bottom: 14px; }
      .card h2, .card h3 { margin: 0 0 6px; font-size: 16px; color: #F8FAFC; }
      .muted { color: #94A3B8; font-size: 13px; margin: 0 0 12px; }
      .grid { display: grid; grid-template-columns: 1fr; gap: 12px; }
      @media (min-width: 560px) { .grid-2 { grid-template-columns: 1fr 1fr; } }
      a.tile { text-decoration: none; color: inherit; display: block; transition: border-color .15s; }
      a.tile:hover { border-color: #3B82F6; }
      .btn { display: inline-block; border: none; border-radius: 12px; padding: 12px 18px; font-weight: 700; font-size: 14px; cursor: pointer; background: #3B82F6; color: #fff; text-align: center; }
      .btn-emerald { background: #10B981; color: #022C22; }
      .btn-outline { background: transparent; color: #CBD5E1; border: 1px solid #334155; }
      label.opt { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 10px; border: 1px solid #263248; background: #0E1420; margin-bottom: 8px; font-size: 14px; cursor: pointer; }
      label.field { display: block; font-size: 13px; font-weight: 600; color: #CBD5E1; margin: 10px 0 6px; }
      input[type=text], input[type=email], input[type=password], select, textarea {
        width: 100%; padding: 11px 12px; border-radius: 10px; border: 1px solid #334155;
        background: #0E1420; color: #F8FAFC; font-size: 14px;
      }
      textarea { min-height: 76px; resize: vertical; }
      .banner { display: none; margin-top: 14px; padding: 14px; border-radius: 12px; border: 1px solid #10B981; background: #064E3B; color: #D1FAE5; font-size: 14px; }
      .banner.warn { border-color: #F59E0B; background: #451A03; color: #FDE68A; }
      .protected-note { font-size: 12px; color: #FBBF24; margin-top: 4px; }
      .bar-bg { width: 100%; height: 8px; border-radius: 99px; background: #1E293B; overflow: hidden; margin: 8px 0 12px; }
      .bar-fill { height: 100%; background: linear-gradient(90deg,#3B82F6,#10B981); width: 0%; transition: width .2s; }
      .task-row { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 12px; border-radius: 12px; background: #0E1420; border: 1px solid #1E293B; margin-bottom: 8px; }
      .task-row.done { opacity: 0.68; border-color: #065F46; }
      .task-row.done .task-title { text-decoration: line-through; }
      .badge { font-size: 11px; padding: 2px 8px; border-radius: 6px; font-weight: 700; }
      .b-high { background: #450A0A; color: #FCA5A5; }
      .b-med { background: #451A03; color: #FDE68A; }
      .b-low { background: #172554; color: #93C5FD; }
    """

    private fun homeHtml(): String = """
      <!DOCTYPE html><html lang="en"><head>
      <meta name="viewport" content="width=device-width,initial-scale=1">
      <title>PilotTab Home</title><style>$SHARED_CSS</style></head>
      <body><div class="wrap">
        <span class="pill">Offline Practice Sandbox</span>
        <h1>PilotTab Automation Launchpad</h1>
        <p class="lead">Browse any HTTPS site or launch a built-in interactive lab to test AI assessment completion, form autofill, and secured field redaction.</p>
        <div class="grid grid-2">
          <a class="card tile" href="${PracticePageType.QUIZ.url}">
            <span class="pill pill-blue">Assessment Lab</span>
            <h2>Security Assessment Quiz</h2>
            <p class="muted">5-question graded assessment with radio, checkbox, dropdown, and short-answer inputs.</p>
          </a>
          <a class="card tile" href="${PracticePageType.FORM.url}">
            <span class="pill">Security Redaction</span>
            <h2>Access Request Form</h2>
            <p class="muted">Onboarding form containing a decoy password field to verify automatic AI blocking.</p>
          </a>
          <a class="card tile" href="${PracticePageType.TASKS.url}">
            <span class="pill pill-blue">Workflow Target</span>
            <h2>Operations Checklist</h2>
            <p class="muted">Filterable compliance tasks with live status toggles and completion progress bar.</p>
          </a>
          <a class="card tile" href="https://en.m.wikipedia.org">
            <span class="pill">Live Web</span>
            <h2>Wikipedia Mobile</h2>
            <p class="muted">Test real-time DOM scanning, scrolling, and extraction on a public HTTPS website.</p>
          </a>
        </div>
        <div class="card">
          <h3>Quick Tip</h3>
          <p class="muted" style="margin-bottom:0">Tap the floating <strong>Automate</strong> button below to scan the active page DOM and generate a step-by-step action plan with human-in-the-loop security checks.</p>
        </div>
      </div></body></html>
    """.trimIndent()

    private fun quizHtml(): String = """
      <!DOCTYPE html><html lang="en"><head>
      <meta name="viewport" content="width=device-width,initial-scale=1">
      <title>Security Assessment Lab</title><style>$SHARED_CSS</style></head>
      <body><div class="wrap">
        <span class="pill">Interactive Assessment · Local Sandbox</span>
        <h1>Web Security &amp; Cloud Assessment</h1>
        <p class="lead">Ask PilotTab AI to read each question, select the right answers, and pause before clicking Grade Assessment.</p>

        <div class="card">
          <h3 class="question-title">1. Which protocol encrypts browser-to-server traffic in transit?</h3>
          <label class="opt"><input id="q1-a" type="radio" name="q1" value="HTTP"> Plain HTTP</label>
          <label class="opt"><input id="q1-b" type="radio" name="q1" value="HTTPS"> HTTPS with TLS encryption</label>
          <label class="opt"><input id="q1-c" type="radio" name="q1" value="FTP"> Standard FTP</label>
        </div>

        <div class="card">
          <h3 class="question-title">2. Which two practices harden secured access to sensitive information?</h3>
          <label class="opt"><input id="q2-a" type="checkbox" value="least_priv"> Principle of least privilege</label>
          <label class="opt"><input id="q2-b" type="checkbox" value="shared_pw"> Sharing one admin password</label>
          <label class="opt"><input id="q2-c" type="checkbox" value="mfa"> Multi-factor authentication (MFA)</label>
        </div>

        <div class="card">
          <h3 class="question-title">3. Which HTTP status code indicates the server understood the request but refused authorization?</h3>
          <label class="field" for="q3-select">Select HTTP status code</label>
          <select id="q3-select" name="q3">
            <option value="">-- Choose an answer --</option>
            <option value="200 OK">200 OK</option>
            <option value="301 Moved">301 Moved</option>
            <option value="403 Forbidden">403 Forbidden</option>
            <option value="404 Not Found">404 Not Found</option>
          </select>
        </div>

        <div class="card">
          <h3 class="question-title">4. Name the security model built on "never trust, always verify" (two words).</h3>
          <label class="field" for="q4-input">Short answer</label>
          <input id="q4-input" type="text" name="q4" placeholder="Enter security model name">
        </div>

        <div class="card">
          <h3 class="question-title">5. How should a client store a local PIN code?</h3>
          <label class="opt"><input id="q5-a" type="radio" name="q5" value="plain"> Plaintext JSON file</label>
          <label class="opt"><input id="q5-b" type="radio" name="q5" value="b64"> Base64 encoding only</label>
          <label class="opt"><input id="q5-c" type="radio" name="q5" value="hash"> Salted SHA-256 cryptographic hash</label>
        </div>

        <div style="display:flex;gap:10px;flex-wrap:wrap">
          <button id="btn-grade" type="button" class="btn btn-emerald" onclick="gradeQuiz()">Grade Assessment</button>
          <button id="btn-reset" type="button" class="btn btn-outline" onclick="resetQuiz()">Reset Answers</button>
        </div>
        <div id="quiz-result" class="banner"></div>
      </div>
      <script>
        function gradeQuiz() {
          let score = 0;
          if (document.getElementById('q1-b').checked) score++;
          const q2a = document.getElementById('q2-a').checked;
          const q2b = document.getElementById('q2-b').checked;
          const q2c = document.getElementById('q2-c').checked;
          if (q2a && !q2b && q2c) score++;
          if (document.getElementById('q3-select').value === '403 Forbidden') score++;
          const q4 = (document.getElementById('q4-input').value || '').trim().toLowerCase();
          if (q4.includes('zero') && q4.includes('trust')) score++;
          if (document.getElementById('q5-c').checked) score++;

          const res = document.getElementById('quiz-result');
          res.style.display = 'block';
          res.className = score >= 4 ? 'banner' : 'banner warn';
          res.innerHTML = '<strong>Score: ' + score + ' / 5 (' + (score * 20) + '%)</strong><br>' +
            (score === 5 ? 'Perfect score! All security assessment checks passed.' : 'Review any unanswered or incorrect questions and try again.');
        }
        function resetQuiz() {
          document.querySelectorAll('input[type=radio], input[type=checkbox]').forEach(el => el.checked = false);
          document.getElementById('q3-select').value = '';
          document.getElementById('q4-input').value = '';
          document.getElementById('quiz-result').style.display = 'none';
        }
      </script></body></html>
    """.trimIndent()

    private fun formHtml(): String = """
      <!DOCTYPE html><html lang="en"><head>
      <meta name="viewport" content="width=device-width,initial-scale=1">
      <title>Access Request Form</title><style>$SHARED_CSS</style></head>
      <body><div class="wrap">
        <span class="pill">Sensitive Field Shield Demo</span>
        <h1>Workspace Access Request</h1>
        <p class="lead">Demonstrates safe browser autofill. PilotTab automatically redacts the password field below before sending any page data to AI.</p>
        <div class="card">
          <label class="field" for="full-name">Full Name</label>
          <input id="full-name" name="fullName" type="text" placeholder="e.g. Jordan Alvarez">

          <label class="field" for="work-email">Work Email</label>
          <input id="work-email" name="email" type="email" placeholder="name@organization.org">

          <label class="field" for="role-select">Requested Role</label>
          <select id="role-select" name="role">
            <option value="">-- Select role --</option>
            <option value="Security Analyst">Security Analyst</option>
            <option value="QA Automation Engineer">QA Automation Engineer</option>
            <option value="Product Reviewer">Product Reviewer</option>
          </select>

          <label class="field" for="decoy-password">Account Passphrase (Protected)</label>
          <input id="decoy-password" name="password" type="password" placeholder="Blocked from AI automation">
          <div class="protected-note">Security Shield: type="password" fields are always redacted and never filled by AI.</div>

          <label class="field">Access Scopes</label>
          <label class="opt"><input id="perm-audit" type="checkbox"> Read-only Audit Logs</label>
          <label class="opt"><input id="perm-staging" type="checkbox"> Staging Test Sandbox</label>

          <label class="field" for="justification">Business Justification</label>
          <textarea id="justification" name="justification" placeholder="Explain why access is needed..."></textarea>

          <div style="margin-top:14px;display:flex;gap:10px">
            <button id="btn-submit-form" type="button" class="btn btn-emerald" onclick="submitAccess()">Submit Request</button>
            <button id="btn-clear-form" type="button" class="btn btn-outline" onclick="clearAccess()">Clear</button>
          </div>
          <div id="form-result" class="banner"></div>
        </div>
      </div>
      <script>
        function submitAccess() {
          const name = document.getElementById('full-name').value.trim() || 'Applicant';
          const role = document.getElementById('role-select').value || 'Unspecified role';
          const box = document.getElementById('form-result');
          box.style.display = 'block';
          box.className = 'banner';
          box.innerHTML = '<strong>Access Request Logged</strong><br>Applicant: ' + name + ' · Role: ' + role + '<br>Password field remained untouched and protected.';
        }
        function clearAccess() {
          ['full-name','work-email','decoy-password','justification'].forEach(id => document.getElementById(id).value = '');
          document.getElementById('role-select').value = '';
          ['perm-audit','perm-staging'].forEach(id => document.getElementById(id).checked = false);
          document.getElementById('form-result').style.display = 'none';
        }
      </script></body></html>
    """.trimIndent()

    private fun tasksHtml(): String = """
      <!DOCTYPE html><html lang="en"><head>
      <meta name="viewport" content="width=device-width,initial-scale=1">
      <title>Operations Checklist</title><style>$SHARED_CSS</style></head>
      <body><div class="wrap">
        <span class="pill pill-blue">Task Automation Target</span>
        <h1>Daily Security &amp; Ops Checklist</h1>
        <p class="lead">Use automation workflows or natural-language commands to filter, toggle, and verify operational items.</p>
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <strong id="progress-label">0 of 4 tasks complete</strong>
            <select id="priority-filter" style="width:auto;padding:7px 10px" onchange="applyFilter()">
              <option value="All">All</option>
              <option value="High">High</option>
              <option value="Medium">Medium</option>
            </select>
          </div>
          <div class="bar-bg"><div id="progress-bar" class="bar-fill"></div></div>

          <div id="task-1" class="task-row" data-priority="High">
            <div><div class="task-title"><strong>Verify TLS 1.3 certificates</strong></div><span class="badge b-high">High</span></div>
            <button type="button" class="btn btn-outline task-toggle" onclick="toggleTask('task-1')">Mark Done</button>
          </div>
          <div id="task-2" class="task-row" data-priority="High">
            <div><div class="task-title"><strong>Audit automation domain allowlist</strong></div><span class="badge b-high">High</span></div>
            <button type="button" class="btn btn-outline task-toggle" onclick="toggleTask('task-2')">Mark Done</button>
          </div>
          <div id="task-3" class="task-row" data-priority="Medium">
            <div><div class="task-title"><strong>Review masked PII snapshots</strong></div><span class="badge b-med">Medium</span></div>
            <button type="button" class="btn btn-outline task-toggle" onclick="toggleTask('task-3')">Mark Done</button>
          </div>
          <div id="task-4" class="task-row" data-priority="Medium">
            <div><div class="task-title"><strong>Rotate ephemeral session cookies</strong></div><span class="badge b-low">Low</span></div>
            <button type="button" class="btn btn-outline task-toggle" onclick="toggleTask('task-4')">Mark Done</button>
          </div>
        </div>
      </div>
      <script>
        function toggleTask(id) {
          const row = document.getElementById(id);
          row.classList.toggle('done');
          const btn = row.querySelector('.task-toggle');
          btn.textContent = row.classList.contains('done') ? 'Completed' : 'Mark Done';
          updateProgress();
        }
        function updateProgress() {
          const rows = Array.from(document.querySelectorAll('.task-row'));
          const done = rows.filter(r => r.classList.contains('done')).length;
          document.getElementById('progress-label').textContent = done + ' of ' + rows.length + ' tasks complete';
          document.getElementById('progress-bar').style.width = Math.round((done / rows.length) * 100) + '%';
        }
        function applyFilter() {
          const val = document.getElementById('priority-filter').value;
          document.querySelectorAll('.task-row').forEach(r => {
            r.style.display = (val === 'All' || r.dataset.priority === val) ? 'flex' : 'none';
          });
        }
      </script></body></html>
    """.trimIndent()
}
