// Main JavaScript entry for CampusConnect landing interactions

const token = localStorage.getItem('campusconnect_token');
const heroNav = document.querySelector('.hero-nav');
if (heroNav && token) {
  const dash =
    typeof CC_AUTH !== 'undefined'
      ? CC_AUTH.dashboardHome().replace(/^\//, '')
      : 'pages/student/dashboard.html';
  heroNav.innerHTML =
    '<a href="' +
    dash +
    '">Dashboard</a><a href="pages/events.html">Events</a><a href="#" id="campusconnectLogout">Logout</a>';
  const logout = document.getElementById('campusconnectLogout');
  if (logout) {
    logout.addEventListener('click', (e) => {
      e.preventDefault();
      localStorage.removeItem('campusconnect_token');
      localStorage.removeItem('campusconnect_role');
      window.location.href = 'index.html';
    });
  }
}

const root = document.documentElement;
const heroCard = document.querySelector('.glass-card');

if (heroCard) {
  heroCard.addEventListener('mousemove', (event) => {
    const { left, top, width, height } = heroCard.getBoundingClientRect();
    const x = (event.clientX - left) / width - 0.5;
    const y = (event.clientY - top) / height - 0.5;
    root.style.setProperty('--mouse-x', `${x * 30}px`);
    root.style.setProperty('--mouse-y', `${y * 30}px`);
  });

  heroCard.addEventListener('mouseleave', () => {
    root.style.setProperty('--mouse-x', '0px');
    root.style.setProperty('--mouse-y', '0px');
  });
}
