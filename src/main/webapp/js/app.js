/* Attendance & IA Marks Portal - front end (plain JavaScript, no framework) */
(function () {
    'use strict';

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    const $ = (sel, root = document) => root.querySelector(sel);
    const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
    const view = $('#view');

    const state = {
        me: null,
        subjects: [],
        subject: localStorage.getItem('subject') || null,
        keyHandler: null
    };

    function esc(v) {
        return String(v == null ? '' : v)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }
    const fmt = (n, d = 1) => (n == null ? '—' : Number(n).toFixed(d));
    const today = () => {
        const d = new Date();
        return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
    };
    const statusLabel = { ELIGIBLE: 'Eligible', NOT_ELIGIBLE: 'Not eligible', PENDING_MARKS: 'Marks pending' };
    const badge = (s, text) => `<span class="badge ${esc(s)}">${esc(text || statusLabel[s] || s)}</span>`;

    async function api(path, { method = 'GET', data = null } = {}) {
        let url = 'api/' + path;
        const opts = { method, credentials: 'same-origin', headers: {} };
        if (data) {
            const body = new URLSearchParams();
            Object.entries(data).forEach(([k, v]) => { if (v !== undefined && v !== null) body.append(k, v); });
            if (method === 'GET') url += '?' + body.toString();
            else { opts.body = body; }
        }
        const res = await fetch(url, opts);
        let json = null;
        try { json = await res.json(); } catch (e) { /* not JSON */ }
        if (res.status === 401 && path !== 'auth') {
            showLogin();
            throw new Error('Please log in');
        }
        if (!res.ok) throw new Error((json && json.error) || ('Request failed (' + res.status + ')'));
        return json;
    }

    function toast(msg, type = '') {
        const t = document.createElement('div');
        t.className = 'toast ' + type;
        t.textContent = msg;
        $('#toasts').appendChild(t);
        setTimeout(() => t.remove(), type === 'error' ? 6000 : 3500);
    }

    async function run(fn) {
        try { return await fn(); } catch (e) { toast(e.message, 'error'); }
    }

    function openModal(title, html) {
        $('#modalTitle').textContent = title;
        $('#modalBody').innerHTML = html;
        $('#modal').classList.remove('hidden');
        const first = $('#modalBody input:not([readonly]), #modalBody select');
        if (first) first.focus();
    }
    function closeModal() { $('#modal').classList.add('hidden'); }
    $('#modalClose').onclick = closeModal;
    $('#modal').addEventListener('click', e => { if (e.target.id === 'modal') closeModal(); });
    document.addEventListener('keydown', e => { if (e.key === 'Escape') closeModal(); });

    function formData(form) {
        const o = {};
        new FormData(form).forEach((v, k) => { o[k] = v; });
        return o;
    }

    function pctCell(pct, low) {
        const w = Math.max(0, Math.min(100, pct || 0));
        return `<div class="pct-cell"><div class="bar ${low ? 'low' : ''}"><span style="width:${w}%"></span></div>
                <b class="${low ? 'text-red' : ''}">${fmt(pct)}%</b></div>`;
    }

    function needSubject() {
        if (state.subject) return false;
        view.innerHTML = `<div class="card"><div class="empty">No subject yet. <a href="#/subjects">Add a subject</a> to get started.</div></div>`;
        return true;
    }

    // ------------------------------------------------------------------
    // Login / shell
    // ------------------------------------------------------------------
    function showLogin() {
        $('#app').classList.add('hidden');
        $('#login').classList.remove('hidden');
        $('#loginForm [name=username]').focus();
    }

    $('#loginForm').addEventListener('submit', async e => {
        e.preventDefault();
        $('#loginError').textContent = '';
        try {
            await api('auth', { method: 'POST', data: { action: 'login', ...formData(e.target) } });
            e.target.reset();
            await boot();
        } catch (err) {
            $('#loginError').textContent = err.message;
        }
    });

    $('#logoutBtn').onclick = () => run(async () => {
        await api('auth', { method: 'POST', data: { action: 'logout' } });
        state.me = null;
        showLogin();
    });

    $('#pwdBtn').onclick = () => {
        openModal('Change password', `
            <form id="pwdForm">
              <div class="form-grid">
                <label>Current password<input type="password" name="current" required></label>
                <label>New password<input type="password" name="newPassword" minlength="6" required></label>
              </div>
              <div class="form-actions"><button class="btn primary">Change password</button></div>
            </form>`);
        $('#pwdForm').onsubmit = e => {
            e.preventDefault();
            run(async () => {
                const r = await api('auth', { method: 'POST', data: { action: 'password', ...formData(e.target) } });
                closeModal();
                toast(r.message, 'success');
            });
        };
    };

    $('#menuBtn').onclick = () => $('#sidebar').classList.toggle('open');

    $('#subjectSelect').onchange = e => {
        state.subject = e.target.value;
        localStorage.setItem('subject', state.subject);
        route();
    };

    async function loadSubjects() {
        state.subjects = await api('subjects');
        if (!state.subjects.some(s => s.code === state.subject)) {
            state.subject = state.subjects.length ? state.subjects[0].code : null;
        }
        if (state.subject) localStorage.setItem('subject', state.subject);
        $('#subjectSelect').innerHTML = state.subjects.length
            ? state.subjects.map(s => `<option value="${esc(s.code)}" ${s.code === state.subject ? 'selected' : ''}>${esc(s.code)} — ${esc(s.name)}</option>`).join('')
            : '<option value="">No subjects</option>';
    }

    const currentSubject = () => state.subjects.find(s => s.code === state.subject) || null;

    async function boot() {
        const me = await api('auth');
        $('#loginCollege').textContent = me.college || '';
        if (!me.loggedIn) { showLogin(); return; }
        state.me = me;
        $('#collegeName').textContent = me.college || '';
        $('#userName').textContent = me.name || me.user;
        $('#userId').textContent = '@' + me.user;
        $('#login').classList.add('hidden');
        $('#app').classList.remove('hidden');
        await loadSubjects();
        if (!location.hash) location.hash = '#/dashboard';
        else route();
    }

    // ------------------------------------------------------------------
    // Router
    // ------------------------------------------------------------------
    const routes = {
        dashboard: ['Dashboard', renderDashboard],
        attendance: ['Take Attendance', renderAttendance],
        history: ['Class History', renderHistory],
        marks: ['IA Marks', renderMarks],
        eligibility: ['SEE Eligibility', renderEligibility],
        sms: ['SMS Alerts', renderSms],
        students: ['Students', renderStudents],
        subjects: ['Subjects', renderSubjects]
    };

    function route() {
        if (!state.me) return;
        const name = (location.hash.replace('#/', '') || 'dashboard').split('?')[0];
        const [title, fn] = routes[name] || routes.dashboard;
        $('#pageTitle').textContent = title;
        $$('#nav a').forEach(a => a.classList.toggle('active', a.dataset.route === name));
        $('#sidebar').classList.remove('open');
        if (state.keyHandler) { document.removeEventListener('keydown', state.keyHandler); state.keyHandler = null; }
        view.innerHTML = '<div class="muted">Loading…</div>';
        run(fn);
    }
    window.addEventListener('hashchange', route);

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------
    async function renderDashboard() {
        if (needSubject()) return;
        const d = await api('eligibility', { data: { subject: state.subject } });
        const s = d.summary;
        const sub = currentSubject();
        view.innerHTML = `
        <div class="stats">
          ${stat('Students', s.students, 'in the class')}
          ${stat('Classes held', s.classesHeld, sub ? sub.code : '')}
          ${stat('Avg attendance', s.averageAttendance == null ? '—' : fmt(s.averageAttendance) + '%', 'min ' + fmt(d.rules.minAttendance, 0) + '% needed', s.averageAttendance != null && s.averageAttendance < d.rules.minAttendance ? 'red' : 'green')}
          ${stat('Defaulters', s.defaulters, 'attendance below ' + fmt(d.rules.minAttendance, 0) + '%', s.defaulters ? 'red' : 'green')}
          ${stat('Not eligible for SEE', s.notEligible, 'attendance or IA short', s.notEligible ? 'red' : 'green')}
          ${stat('IA marks pending', s.pendingMarks, 'IA1 or IA2 missing', s.pendingMarks ? 'amber' : '')}
        </div>

        <div class="grid-2">
          <div class="card">
            <header><h2>Attendance by student</h2><a class="btn small" href="#/attendance">Take attendance →</a></header>
            <div class="body flush table-wrap">
              <table><thead><tr><th>Roll</th><th>Name</th><th class="num">Classes</th><th style="width:40%">Attendance</th></tr></thead>
              <tbody>${d.reports.map(r => `
                <tr><td>${esc(r.rollNo)}</td><td>${esc(r.name)}</td>
                <td class="num">${r.attended}/${r.total}</td>
                <td>${pctCell(r.attendancePercent, r.attendanceShort)}</td></tr>`).join('') || '<tr><td colspan="4" class="empty">No students</td></tr>'}
              </tbody></table>
            </div>
          </div>

          <div class="card">
            <header><h2>Not eligible for SEE</h2><a class="btn small" href="#/sms">Send SMS alerts →</a></header>
            <div class="body flush">
              ${d.notEligible.length ? `<table><tbody>${d.notEligible.map(r => `
                <tr><td><b>${esc(r.rollNo)}</b> ${esc(r.name)}<div class="small text-red">${r.reasons.map(esc).join('<br>')}</div></td></tr>`).join('')}
              </tbody></table>` : '<div class="empty">Everyone is currently eligible 🎉</div>'}
            </div>
          </div>
        </div>`;
    }

    function stat(label, value, hint, tone = '') {
        return `<div class="card stat ${tone}"><div class="label">${esc(label)}</div><div class="value">${esc(value)}</div><div class="hint">${esc(hint)}</div></div>`;
    }

    // ------------------------------------------------------------------
    // Take attendance (Queue + Stack roll call)
    // ------------------------------------------------------------------
    async function renderAttendance() {
        if (needSubject()) return;
        const s = await api('session');
        if (!s.active) return renderStartForm();
        renderRollCall(s);
    }

    function renderStartForm() {
        const sub = currentSubject();
        view.innerHTML = `
        <div class="card">
          <header><h2>Start a roll-call</h2></header>
          <div class="body">
            <form id="startForm">
              <div class="form-grid">
                <label>Subject<select name="subject">${state.subjects.map(x => `<option value="${esc(x.code)}" ${x.code === state.subject ? 'selected' : ''}>${esc(x.code)} — ${esc(x.name)}</option>`).join('')}</select></label>
                <label>Date<input type="date" name="date" value="${today()}" max="${today()}" required></label>
                <label>Period / hour<input type="number" name="period" value="1" min="1" max="12" required></label>
              </div>
              <div class="form-actions"><button class="btn primary">Start roll-call</button></div>
            </form>
            <p class="muted small">Students are called one by one from a <b>queue</b> in roll-number order. Every mark goes on a
            <b>stack</b>, so <b>Undo</b> takes back the latest mark and puts that student at the front of the queue again.
            Nothing is saved to the database until you press <b>Save attendance</b>.</p>
          </div>
        </div>`;
        $('#startForm').onsubmit = e => {
            e.preventDefault();
            run(async () => {
                const data = formData(e.target);
                const s = await api('session', { method: 'POST', data: { action: 'start', ...data } });
                if (data.subject !== state.subject) { state.subject = data.subject; localStorage.setItem('subject', data.subject); $('#subjectSelect').value = data.subject; }
                renderRollCall(s);
            });
        };
        void sub;
    }

    function renderRollCall(s) {
        const pct = s.classSize ? Math.round(s.markedCount * 100 / s.classSize) : 0;
        const nextRoll = s.next ? s.next.rollNo : null;
        view.innerHTML = `
        <div class="rollcall">
          <div class="card">
            <header><h2>${esc(s.subjectCode)} · ${esc(s.date)} · Period ${s.period}</h2>
              <button class="btn small" data-act="cancel">Cancel roll-call</button></header>
            <div class="body now-calling">
              ${s.next ? `
                <div class="muted small">Now calling (${s.markedCount + 1} of ${s.classSize})</div>
                <div style="margin-top:10px"><span class="roll">${esc(s.next.rollNo)}</span></div>
                <div class="name">${esc(s.next.name)}</div>
                <div class="actions">
                  <button class="btn green huge" data-act="present">Present <kbd>P</kbd></button>
                  <button class="btn red huge" data-act="absent">Absent <kbd>A</kbd></button>
                </div>
                <div class="actions" style="margin-top:12px">
                  <button class="btn" data-act="undo" ${s.canUndo ? '' : 'disabled'}>↶ Undo last <kbd>U</kbd></button>
                  <button class="btn" data-act="allPresent">Mark everyone left present</button>
                </div>` : `
                <div class="name" style="color:var(--green)">All ${s.classSize} students marked</div>
                <div class="muted">${s.present} present · ${s.absent} absent</div>
                <div class="actions">
                  <button class="btn primary huge" data-act="save">Save attendance <kbd>S</kbd></button>
                  <button class="btn huge" data-act="undo" ${s.canUndo ? '' : 'disabled'}>↶ Undo <kbd>U</kbd></button>
                </div>`}
              <div class="progress"><span style="width:${pct}%"></span></div>
              <div class="muted small">${s.markedCount}/${s.classSize} marked · ${s.present} present · ${s.absent} absent · ${s.queue.length} in queue</div>
            </div>
          </div>
          <div class="card">
            <header><h2>Class roster</h2></header>
            <div class="body"><div class="chips">
              ${s.roster.map(r => `<div class="chip ${r.status || ''} ${r.rollNo === nextRoll ? 'next' : ''}">
                  <div><b>${esc(r.rollNo)}</b><span class="muted small">${esc(r.name)}</span></div>
                  ${r.status ? badge(r.status, r.status === 'P' ? 'P' : 'A') : (r.rollNo === nextRoll ? '<span class="badge neutral">next</span>' : '')}
                </div>`).join('')}
            </div></div>
          </div>
        </div>`;

        const act = action => run(async () => {
            if (action === 'cancel' && !confirm('Cancel this roll-call? Nothing will be saved.')) return;
            const r = await api('session', { method: 'POST', data: { action } });
            if (!r.active) {
                toast(r.message, 'success');
                renderStartForm();
                return;
            }
            renderRollCall(r);
        });
        $$('[data-act]', view).forEach(b => { b.onclick = () => act(b.dataset.act); });

        if (state.keyHandler) document.removeEventListener('keydown', state.keyHandler);
        state.keyHandler = e => {
            if ((e.target.matches && e.target.matches('input, select, textarea')) || e.ctrlKey || e.metaKey || e.altKey) return;
            const k = e.key.toLowerCase();
            if (k === 'p' && s.next) act('present');
            else if (k === 'a' && s.next) act('absent');
            else if (k === 'u' && s.canUndo) act('undo');
            else if (k === 's' && !s.next) act('save');
        };
        document.addEventListener('keydown', state.keyHandler);
    }

    // ------------------------------------------------------------------
    // History
    // ------------------------------------------------------------------
    async function renderHistory() {
        if (needSubject()) return;
        const list = await api('history', { data: { subject: state.subject } });
        view.innerHTML = `
        <div class="card">
          <header><h2>Classes held — ${esc(state.subject)}</h2><span class="muted">${list.length} classes</span></header>
          <div class="body flush table-wrap">
            <table><thead><tr><th>Date</th><th>Period</th><th>Taken by</th><th class="num">Present</th><th class="num">Absent</th><th></th></tr></thead>
            <tbody>${list.map(c => `
              <tr><td>${esc(c.date)}</td><td>${c.period}</td><td>${esc(c.takenBy || '')}</td>
              <td class="num">${c.present}</td><td class="num">${c.absent}</td>
              <td style="text-align:right"><button class="btn small" data-view="${c.id}" data-label="${esc(c.date)} · P${c.period}">View / edit</button>
                <button class="btn small ghost" data-del="${c.id}" title="Delete">🗑</button></td></tr>`).join('') || '<tr><td colspan="6" class="empty">No classes recorded yet</td></tr>'}
            </tbody></table>
          </div>
        </div>`;
        $$('[data-view]', view).forEach(b => { b.onclick = () => run(() => showClass(+b.dataset.view, b.dataset.label)); });
        $$('[data-del]', view).forEach(b => {
            b.onclick = () => run(async () => {
                if (!confirm('Delete this class and all its attendance marks? This cannot be undone.')) return;
                await api('history', { method: 'POST', data: { action: 'delete', id: b.dataset.del } });
                toast('Class deleted', 'success');
                renderHistory();
            });
        });
    }

    async function showClass(id, label) {
        const rows = await api('history', { data: { id } });
        openModal('Class ' + label, `
          <p class="muted small" style="margin-top:0">Click a mark to correct it.</p>
          <table><tbody>${rows.map(r => `
            <tr><td>${esc(r.rollNo)}</td><td>${esc(r.name)}</td>
            <td style="text-align:right"><button class="btn small" data-roll="${esc(r.rollNo)}" data-status="${r.status}">${badge(r.status, r.status === 'P' ? 'Present' : 'Absent')}</button></td></tr>`).join('')}
          </tbody></table>`);
        $$('[data-roll]', $('#modalBody')).forEach(b => {
            b.onclick = () => run(async () => {
                const next = b.dataset.status === 'P' ? 'A' : 'P';
                await api('history', { method: 'POST', data: { action: 'set', id, rollNo: b.dataset.roll, status: next } });
                b.dataset.status = next;
                b.innerHTML = badge(next, next === 'P' ? 'Present' : 'Absent');
                renderHistory();
            });
        });
    }

    // ------------------------------------------------------------------
    // IA marks
    // ------------------------------------------------------------------
    async function renderMarks() {
        if (needSubject()) return;
        const sub = currentSubject();
        const rows = await api('marks', { data: { subject: state.subject } });
        const minPct = state.me.minIaPercent;
        view.innerHTML = `
        <div class="notice info">IA1 and IA2 are out of <b>${sub.iaMax}</b>. A student needs an IA average of at least
          <b>${fmt(sub.iaMax * minPct / 100)}</b> (${fmt(minPct, 0)}%) <i>and</i> ${fmt(state.me.minAttendance, 0)}% attendance to be eligible for SEE.
          Leave a box empty if that IA has not been held yet.</div>
        <div class="card">
          <header><h2>IA marks — ${esc(sub.code)} ${esc(sub.name)}</h2>
            <div class="toolbar"><button class="btn primary" id="saveMarks">Save marks</button></div></header>
          <div class="body flush table-wrap">
            <form id="marksForm">
            <table><thead><tr><th>Roll</th><th>Name</th><th class="num">IA1 / ${sub.iaMax}</th><th class="num">IA2 / ${sub.iaMax}</th><th class="num">Average</th><th class="num">Attendance</th><th>Status</th></tr></thead>
            <tbody>${rows.map(r => `
              <tr data-roll="${esc(r.rollNo)}" data-att="${r.attendancePercent}">
                <td>${esc(r.rollNo)}</td><td>${esc(r.name)}</td>
                <td class="num"><input class="mark" type="number" step="0.5" min="0" max="${sub.iaMax}" name="ia1_${esc(r.rollNo)}" value="${r.ia1 == null ? '' : r.ia1}"></td>
                <td class="num"><input class="mark" type="number" step="0.5" min="0" max="${sub.iaMax}" name="ia2_${esc(r.rollNo)}" value="${r.ia2 == null ? '' : r.ia2}"></td>
                <td class="num avg">${fmt(r.iaAverage)}</td>
                <td class="num ${r.attendanceShort ? 'text-red' : ''}">${fmt(r.attendancePercent)}%</td>
                <td class="status">${badge(r.status)}</td></tr>`).join('') || '<tr><td colspan="7" class="empty">No students</td></tr>'}
            </tbody></table>
            </form>
          </div>
        </div>`;

        const minMarks = sub.iaMax * minPct / 100;
        // Live preview of average and status while typing
        $$('#marksForm tr[data-roll]').forEach(tr => {
            const inputs = $$('input', tr);
            const update = () => {
                const vals = inputs.map(i => i.value === '' ? null : Number(i.value));
                inputs.forEach((i, k) => i.classList.toggle('bad', vals[k] != null && (vals[k] < 0 || vals[k] > sub.iaMax)));
                const given = vals.filter(v => v != null);
                const avg = given.length ? given.reduce((a, b) => a + b, 0) / given.length : null;
                $('.avg', tr).textContent = fmt(avg);
                const attShort = Number(tr.dataset.att) < state.me.minAttendance;
                const pending = given.length < 2;
                const iaShort = !pending && avg < minMarks;
                $('.status', tr).innerHTML = badge(attShort || iaShort ? 'NOT_ELIGIBLE' : pending ? 'PENDING_MARKS' : 'ELIGIBLE');
            };
            inputs.forEach(i => { i.oninput = update; });
        });

        $('#saveMarks').onclick = () => run(async () => {
            const data = { subject: state.subject };
            $$('#marksForm input').forEach(i => { data[i.name] = i.value; });
            const r = await api('marks', { method: 'POST', data });
            toast(r.message, 'success');
            renderMarks();
        });
    }

    // ------------------------------------------------------------------
    // Eligibility
    // ------------------------------------------------------------------
    let eligFilter = 'all';
    async function renderEligibility() {
        if (needSubject()) return;
        const d = await api('eligibility', { data: { subject: state.subject } });
        const filters = {
            all: ['All', d.reports],
            NOT_ELIGIBLE: ['Not eligible', d.notEligible],
            defaulters: ['Attendance defaulters', d.defaulters],
            PENDING_MARKS: ['Marks pending', d.reports.filter(r => r.status === 'PENDING_MARKS')],
            ELIGIBLE: ['Eligible', d.reports.filter(r => r.status === 'ELIGIBLE')]
        };
        const rows = filters[eligFilter][1];
        view.innerHTML = `
        <div class="stats">
          ${stat('Eligible', d.summary.eligible, 'can write SEE', 'green')}
          ${stat('Not eligible', d.summary.notEligible, 'detained from SEE', d.summary.notEligible ? 'red' : '')}
          ${stat('Defaulters', d.summary.defaulters, 'attendance < ' + fmt(d.rules.minAttendance, 0) + '%', d.summary.defaulters ? 'red' : '')}
          ${stat('Marks pending', d.summary.pendingMarks, 'IA1 / IA2 not entered', d.summary.pendingMarks ? 'amber' : '')}
        </div>
        <div class="card">
          <header>
            <div class="tabs">${Object.entries(filters).map(([k, [label, list]]) =>
                `<button data-f="${k}" class="${k === eligFilter ? 'active' : ''}">${label} (${list.length})</button>`).join('')}</div>
            <div class="toolbar">
              <a class="btn" href="api/reports?subject=${encodeURIComponent(state.subject)}">⬇ Download Excel (CSV)</a>
              <button class="btn" id="backupBtn">Save backup on server</button>
              <button class="btn" onclick="window.print()">Print</button>
            </div>
          </header>
          <div class="body flush table-wrap">
            <table><thead><tr><th>Roll</th><th>Name</th><th class="num">Attended</th><th style="width:22%">Attendance</th><th class="num">IA1</th><th class="num">IA2</th><th class="num">IA avg</th><th>Status</th><th>Reason</th></tr></thead>
            <tbody>${rows.map(r => `
              <tr><td>${esc(r.rollNo)}</td><td>${esc(r.name)}</td><td class="num">${r.attended}/${r.total}</td>
              <td>${pctCell(r.attendancePercent, r.attendanceShort)}</td>
              <td class="num">${fmt(r.ia1)}</td><td class="num">${fmt(r.ia2)}</td>
              <td class="num ${r.iaShort ? 'text-red' : ''}">${fmt(r.iaAverage)}</td>
              <td>${badge(r.status)}</td><td class="small">${r.reasons.map(esc).join('<br>')}</td></tr>`).join('') || '<tr><td colspan="9" class="empty">Nobody in this list</td></tr>'}
            </tbody></table>
          </div>
        </div>
        <p class="muted small">Rule: attendance ≥ ${fmt(d.rules.minAttendance, 0)}% and IA average ≥ ${fmt(d.rules.minIaPercent, 0)}% of the IA maximum.
          Change the limits in <code>config.properties</code>.</p>`;
        $$('[data-f]', view).forEach(b => { b.onclick = () => { eligFilter = b.dataset.f; run(renderEligibility); }; });
        $('#backupBtn').onclick = () => run(async () => {
            const r = await api('reports', { method: 'POST', data: { subject: state.subject } });
            toast(r.message, 'success');
        });
    }

    // ------------------------------------------------------------------
    // SMS alerts
    // ------------------------------------------------------------------
    async function renderSms() {
        if (needSubject()) return;
        const d = await api('notifications', { data: { subject: state.subject } });
        view.innerHTML = `
        ${d.provider === 'mock' ? `<div class="notice"><b>Demo mode:</b> SMS provider is <code>mock</code>, so no real messages leave this computer —
          they are only logged below. To send real SMS, set <code>sms.provider</code> to <code>fast2sms</code> or <code>twilio</code>
          and add your API key (see README). Replace the sample phone numbers first.</div>`
          : `<div class="notice info">Messages will be sent through <b>${esc(d.provider)}</b> to the numbers saved for each student${state.me ? '' : ''}.</div>`}
        <div class="card">
          <header><h2>Students not eligible for SEE — ${esc(state.subject)}</h2>
            <div class="toolbar">
              <label class="check small"><input type="checkbox" id="force"> Resend even if alerted in the last 24h</label>
              <button class="btn primary" id="sendSel" ${d.preview.length ? '' : 'disabled'}>Send to selected</button>
            </div></header>
          <div class="body flush">
            ${d.preview.length ? `
              <div class="sms-preview" style="background:#fafbfd"><label class="check"><input type="checkbox" id="selAll" checked> Select all (${d.preview.length})</label></div>
              ${d.preview.map(p => `
              <div class="sms-preview">
                <input type="checkbox" class="sel" value="${esc(p.rollNo)}" checked>
                <div style="flex:1">
                  <b>${esc(p.rollNo)} · ${esc(p.name)}</b>
                  <span class="muted small">→ ${esc(p.phone || 'no phone')}${p.parentPhone ? ' &amp; parent ' + esc(p.parentPhone) : ''}</span>
                  <div class="bubble">${esc(p.message)}</div>
                </div>
              </div>`).join('')}` : '<div class="empty">No student is currently ineligible — no alerts needed.</div>'}
          </div>
        </div>

        <div class="card">
          <header><h2>Message log</h2><button class="btn small" id="refreshLog">↻ Refresh</button></header>
          <div class="body flush table-wrap">
            <table><thead><tr><th>Time</th><th>Student</th><th>Phone</th><th>Subject</th><th>Status</th><th>Message</th></tr></thead>
            <tbody>${d.log.map(n => `
              <tr><td class="small">${esc(n.createdAt)}</td><td>${esc(n.rollNo)} ${esc(n.name || '')}</td><td>${esc(n.phone)}</td>
              <td>${esc(n.subjectCode)}</td><td>${badge(n.status)}</td>
              <td class="small" title="${esc(n.response || '')}">${esc(n.message)}</td></tr>`).join('') || '<tr><td colspan="6" class="empty">No messages yet</td></tr>'}
            </tbody></table>
          </div>
        </div>`;

        const selAll = $('#selAll');
        if (selAll) selAll.onchange = () => $$('.sel', view).forEach(c => { c.checked = selAll.checked; });
        $('#refreshLog').onclick = () => run(renderSms);
        $('#sendSel').onclick = () => run(async () => {
            const rolls = $$('.sel', view).filter(c => c.checked).map(c => c.value);
            if (!rolls.length) { toast('Select at least one student', 'error'); return; }
            if (!confirm(`Send alerts to ${rolls.length} student(s)${d.provider === 'mock' ? ' (demo mode, nothing really sent)' : ' via ' + d.provider}?`)) return;
            const r = await api('notifications', { method: 'POST', data: { subject: state.subject, rollNos: rolls.join(','), force: $('#force').checked } });
            toast(`Queued for ${r.queued.length} student(s)` + (r.skipped.length ? ` · skipped: ${r.skipped.join(', ')}` : ''), r.queued.length ? 'success' : '');
            setTimeout(() => run(renderSms), 1200);
        });
    }

    // ------------------------------------------------------------------
    // Students
    // ------------------------------------------------------------------
    async function renderStudents() {
        const list = await api('students');
        view.innerHTML = `
        <div class="card">
          <header><h2>Students (${list.length})</h2>
            <div class="toolbar"><input id="search" placeholder="Search name or roll no…" style="width:220px">
            <button class="btn primary" id="addStudent">+ Add student</button></div></header>
          <div class="body flush table-wrap">
            <table><thead><tr><th>Roll</th><th>Name</th><th>Phone</th><th>Parent phone</th><th>Email</th><th>Sem</th><th>Sec</th><th></th></tr></thead>
            <tbody id="studentRows">${list.map(s => `
              <tr data-q="${esc((s.rollNo + ' ' + s.name).toLowerCase())}">
                <td><b>${esc(s.rollNo)}</b></td><td>${esc(s.name)}</td><td>${esc(s.phone || '—')}</td><td>${esc(s.parentPhone || '—')}</td>
                <td>${esc(s.email || '—')}</td><td>${s.semester}</td><td>${esc(s.section)}</td>
                <td style="text-align:right;white-space:nowrap"><button class="btn small" data-edit="${esc(s.rollNo)}">Edit</button>
                  <button class="btn small ghost" data-del="${esc(s.rollNo)}" title="Delete">🗑</button></td></tr>`).join('') || '<tr><td colspan="8" class="empty">No students yet</td></tr>'}
            </tbody></table>
          </div>
        </div>`;
        $('#search').oninput = e => {
            const q = e.target.value.toLowerCase();
            $$('#studentRows tr[data-q]').forEach(tr => { tr.style.display = tr.dataset.q.includes(q) ? '' : 'none'; });
        };
        $('#addStudent').onclick = () => studentForm(null);
        $$('[data-edit]', view).forEach(b => { b.onclick = () => studentForm(list.find(s => s.rollNo === b.dataset.edit)); });
        $$('[data-del]', view).forEach(b => {
            b.onclick = () => run(async () => {
                if (!confirm(`Delete ${b.dataset.del}? Their attendance and marks will be deleted too. This cannot be undone.`)) return;
                await api('students', { method: 'POST', data: { action: 'delete', rollNo: b.dataset.del } });
                toast('Student deleted', 'success');
                renderStudents();
            });
        });
    }

    function studentForm(s) {
        const v = s || { semester: 5, section: 'A' };
        openModal(s ? 'Edit ' + s.rollNo : 'Add student', `
          <form id="studentForm">
            <div class="form-grid">
              <label>Roll number<input name="rollNo" value="${esc(v.rollNo || '')}" ${s ? 'readonly' : ''} required maxlength="20"></label>
              <label>Full name<input name="name" value="${esc(v.name || '')}" required maxlength="100"></label>
              <label>Student phone<input name="phone" value="${esc(v.phone || '')}" placeholder="10-digit mobile" inputmode="tel"></label>
              <label>Parent phone<input name="parentPhone" value="${esc(v.parentPhone || '')}" placeholder="10-digit mobile" inputmode="tel"></label>
              <label>Email<input name="email" type="email" value="${esc(v.email || '')}"></label>
              <label>Semester<input name="semester" type="number" min="1" max="8" value="${v.semester}"></label>
              <label>Section<input name="section" value="${esc(v.section || 'A')}" maxlength="5"></label>
            </div>
            <p class="form-error" id="studentErr"></p>
            <div class="form-actions"><button type="button" class="btn" id="cancelStudent">Cancel</button><button class="btn primary">Save</button></div>
          </form>`);
        $('#cancelStudent').onclick = closeModal;
        $('#studentForm').onsubmit = async e => {
            e.preventDefault();
            try {
                const r = await api('students', { method: 'POST', data: { action: 'save', ...formData(e.target) } });
                closeModal();
                toast(r.message, 'success');
                renderStudents();
            } catch (err) { $('#studentErr').textContent = err.message; }
        };
    }

    // ------------------------------------------------------------------
    // Subjects
    // ------------------------------------------------------------------
    async function renderSubjects() {
        await loadSubjects();
        view.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <header><h2>Subjects</h2></header>
            <div class="body flush table-wrap">
              <table><thead><tr><th>Code</th><th>Name</th><th class="num">IA max</th><th></th></tr></thead>
              <tbody>${state.subjects.map(s => `
                <tr><td><b>${esc(s.code)}</b></td><td>${esc(s.name)}</td><td class="num">${s.iaMax}</td>
                <td style="text-align:right;white-space:nowrap"><button class="btn small" data-edit="${esc(s.code)}">Edit</button>
                  <button class="btn small ghost" data-del="${esc(s.code)}" title="Delete">🗑</button></td></tr>`).join('') || '<tr><td colspan="4" class="empty">No subjects yet</td></tr>'}
              </tbody></table>
            </div>
          </div>
          <div class="card">
            <header><h2 id="subFormTitle">Add subject</h2></header>
            <div class="body">
              <form id="subjectForm">
                <div class="form-grid">
                  <label>Subject code<input name="code" placeholder="22CS543" required maxlength="20"></label>
                  <label>Subject name<input name="name" placeholder="Advanced Java" required></label>
                  <label>IA maximum marks<input name="iaMax" type="number" min="1" max="100" value="50" required></label>
                </div>
                <div class="form-actions"><button class="btn primary">Save subject</button></div>
              </form>
            </div>
          </div>
        </div>`;
        const form = $('#subjectForm');
        $$('[data-edit]', view).forEach(b => {
            b.onclick = () => {
                const s = state.subjects.find(x => x.code === b.dataset.edit);
                form.code.value = s.code; form.code.readOnly = true;
                form.name.value = s.name; form.iaMax.value = s.iaMax;
                $('#subFormTitle').textContent = 'Edit ' + s.code;
            };
        });
        $$('[data-del]', view).forEach(b => {
            b.onclick = () => run(async () => {
                if (!confirm(`Delete subject ${b.dataset.del}? All its classes, attendance and IA marks will be deleted. This cannot be undone.`)) return;
                await api('subjects', { method: 'POST', data: { action: 'delete', code: b.dataset.del } });
                toast('Subject deleted', 'success');
                renderSubjects();
            });
        });
        form.onsubmit = e => {
            e.preventDefault();
            run(async () => {
                const r = await api('subjects', { method: 'POST', data: { action: 'save', ...formData(form) } });
                toast(r.message, 'success');
                if (!state.subject) { state.subject = form.code.value.toUpperCase(); }
                renderSubjects();
            });
        };
    }

    // ------------------------------------------------------------------
    run(boot);
})();
