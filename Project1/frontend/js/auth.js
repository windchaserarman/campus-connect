(function (global) {
  global.CC_AUTH = {
    requireLogin() {
      if (!localStorage.getItem('campusconnect_token')) {
        global.location.href = '/pages/login.html?return=' + encodeURIComponent(global.location.pathname + global.location.search);
        return false;
      }
      return true;
    },

    dashboardHome() {
      const r = (localStorage.getItem('campusconnect_role') || '').toUpperCase();
      if (r === 'ADMIN') return '/pages/admin/dashboard.html';
      if (r === 'CLUB') return '/pages/club/dashboard.html';
      return '/pages/student/dashboard.html';
    },

    afterLoginRedirect() {
      const params = new URLSearchParams(global.location.search);
      const next = params.get('return');
        if (next && !next.includes('://')) {
            const path = next.startsWith('/') ? next : '/' + next.replace(/^\/+/, '');
            global.location.href = path;
            return;
        }
      global.location.href = this.dashboardHome();
    },
  };
})(window);
