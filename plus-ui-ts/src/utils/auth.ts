const LegacyTokenKey = 'Admin-Token';

let authenticated = false;

const clearLegacyToken = () => {
  if (typeof window === 'undefined') return;
  localStorage.removeItem(LegacyTokenKey);
  sessionStorage.removeItem(LegacyTokenKey);
};

// Web 端改用 HttpOnly Cookie 会话；启动时主动清理旧版本遗留的可读 Token。
clearLegacyToken();

export const hasSession = () => authenticated;

export const markSessionAuthenticated = () => {
  authenticated = true;
  clearLegacyToken();
};

export const clearSessionState = () => {
  authenticated = false;
  clearLegacyToken();
};
