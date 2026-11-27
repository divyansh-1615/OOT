const RollCall = (() => {
  const TOKEN_KEY = 'rollcall_token';
  const USER_KEY = 'rollcall_user';

  function getToken() {
    return localStorage.getItem(TOKEN_KEY) || '';
  }

  function getUser() {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY) || 'null');
    } catch {
      return null;
    }
  }

  function setSession(data) {
    localStorage.setItem(TOKEN_KEY, data.token);
    localStorage.setItem(USER_KEY, JSON.stringify({
      username: data.username,
      displayName: data.displayName,
      role: data.role,
      department: data.department
    }));
  }

  function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }

  async function api(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    const token = getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    const res = await fetch(path, Object.assign({}, options, { headers }));
    if (res.status === 401 && !path.startsWith('/api/auth/login')) {
      clearSession();
      window.location.href = '/index.html';
      throw new Error('Session expired');
    }
    const contentType = res.headers.get('content-type') || '';
    const data = contentType.includes('application/json') ? await res.json() : await res.text();
    if (!res.ok) {
      throw new Error((data && data.error) ? data.error : 'Request failed');
    }
    return data;
  }

  function toast(message) {
    let el = document.getElementById('rc-toast');
    if (!el) {
      el = document.createElement('div');
      el.id = 'rc-toast';
      el.className = 'toast';
      document.body.appendChild(el);
    }
    el.textContent = message;
    el.classList.add('show');
    clearTimeout(el._timer);
    el._timer = setTimeout(() => el.classList.remove('show'), 2800);
  }

  function requireAuth(activePage, pageTitle) {
    const token = getToken();
    const user = getUser();
    if (!token || !user) {
      window.location.href = '/index.html';
      return null;
    }
    mountShell(activePage, pageTitle, user);
    return user;
  }

  const ICONS = {
    logo: `<svg viewBox="0 0 32 32" fill="none"><rect width="32" height="32" rx="7" fill="#1D4ED8"/><path d="M9.5 16.5L13.8 20.8L22.5 11.5" stroke="#FFFFFF" stroke-width="2.75" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
    dashboard: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="9" rx="1"/><rect x="14" y="3" width="7" height="5" rx="1"/><rect x="14" y="12" width="7" height="9" rx="1"/><rect x="3" y="16" width="7" height="5" rx="1"/></svg>`,
    attendance: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>`,
    directory: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>`,
    reports: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M18 20V10"/><path d="M12 20V4"/><path d="M6 20v-6"/></svg>`,
    system: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="8" rx="2"/><rect x="2" y="13" width="20" height="8" rx="2"/><line x1="6" y1="7" x2="6.01" y2="7"/><line x1="6" y1="17" x2="6.01" y2="17"/></svg>`,
    menu: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>`
  };

  function mountShell(activePage, pageTitle, user) {
    const navItems = [
      { id: 'dashboard', href: '/dashboard.html', label: 'Dashboard' },
      { id: 'attendance', href: '/attendance.html', label: 'Mark Attendance' },
      { id: 'directory', href: '/directory.html', label: 'Students & Courses' },
      { id: 'reports', href: '/reports.html', label: 'Reports & Analytics' },
      { id: 'system', href: '/system.html', label: 'System Operations' }
    ];

    const sidebar = document.getElementById('app-sidebar');
    if (sidebar) {
      sidebar.innerHTML = `
        <div class="sidebar-header">
          <a href="/dashboard.html" class="brand-mark">
            ${ICONS.logo}
            <span>RollCall</span>
          </a>
        </div>
        <nav class="sidebar-nav" aria-label="Primary Navigation">
          ${navItems.map(item => `
            <a class="nav-link ${item.id === activePage ? 'active' : ''}" href="${item.href}">
              ${ICONS[item.id]}
              <span>${item.label}</span>
            </a>
          `).join('')}
        </nav>
        <div class="sidebar-footer">
          <div class="user-pill">
            <strong>${escapeHtml(user.displayName)}</strong>
            <span>${escapeHtml(user.role)} &middot; ${escapeHtml(user.department)}</span>
          </div>
          <button id="rc-logout-btn" class="btn btn-secondary btn-sm" style="width:100%">Sign Out</button>
        </div>
      `;
    }

    const topbar = document.getElementById('app-topbar');
    if (topbar) {
      topbar.innerHTML = `
        <div class="topbar-left">
          <button id="rc-menu-btn" class="menu-btn" aria-label="Toggle Menu">${ICONS.menu}</button>
          <h2 class="topbar-title">${escapeHtml(pageTitle)}</h2>
        </div>
        <div style="display:flex;align-items:center;gap:10px;">
          <a href="/attendance.html" class="btn btn-primary btn-sm">Take Attendance</a>
        </div>
      `;
    }

    const menuBtn = document.getElementById('rc-menu-btn');
    if (menuBtn && sidebar) {
      menuBtn.addEventListener('click', () => sidebar.classList.toggle('open'));
    }

    const logoutBtn = document.getElementById('rc-logout-btn');
    if (logoutBtn) {
      logoutBtn.addEventListener('click', async () => {
        try { await api('/api/auth/logout', { method: 'POST' }); } catch {}
        clearSession();
        window.location.href = '/index.html';
      });
    }
  }

  function escapeHtml(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  return { api, toast, requireAuth, setSession, getToken, escapeHtml };
})();
