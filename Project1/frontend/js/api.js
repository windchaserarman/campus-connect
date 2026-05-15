(function (global) {
  const port = global.location.port;
  const host = global.location.hostname;
  const useRelativeApi =
    global.CC_API_BASE === '' ||
    (global.CC_API_BASE === undefined &&
      (host === 'localhost' || host === '127.0.0.1') &&
      (!port || port === '3000' || port === '80'));

  const API_BASE =
    global.CC_API_BASE !== undefined && global.CC_API_BASE !== null
      ? global.CC_API_BASE
      : useRelativeApi
        ? ''
        : 'http://localhost:8080';

  global.CC = {
    apiBase: API_BASE,
    tokenKey: 'campusconnect_token',
    roleKey: 'campusconnect_role',

    buildUrl(path) {
      if (!path.startsWith('/')) return API_BASE + '/' + path;
      return API_BASE + path;
    },

    authHeaders(extra) {
      const t = localStorage.getItem(this.tokenKey);
      return {
        'Content-Type': 'application/json',
        ...(t ? { Authorization: 'Bearer ' + t } : {}),
        ...(extra || {}),
      };
    },

    logout() {
      localStorage.removeItem(this.tokenKey);
      localStorage.removeItem(this.roleKey);
      global.location.href = '/index.html';
    },

    role() {
      return localStorage.getItem(this.roleKey) || '';
    },

    async fetchJson(path, options) {
      const res = await fetch(this.buildUrl(path), {
        ...options,
        headers: { ...this.authHeaders(), ...(options && options.headers ? options.headers : {}) },
      });
      const text = await res.text();
      let data = null;
      try {
        data = text ? JSON.parse(text) : null;
      } catch (_) {
        data = { raw: text };
      }
      if (res.status === 401) {
        global.location.href = '/pages/login.html';
        throw new Error('Session expired — please sign in again.');
      }
      if (!res.ok) {
        const msg =
          (data && (data.message || data.error)) ||
          (typeof data === 'string' ? data : null) ||
          res.statusText;
        throw new Error(msg || 'Request failed');
      }
      return data;
    },
  };
})(window);
