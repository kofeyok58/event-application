// Состояние приложения
let token = null;
let currentUserRole = 'USER';
let currentUserEmail = '';
let currentUserId = null;

// Инициализация
document.addEventListener('DOMContentLoaded', function() {
    console.log('DOM загружен, инициализация...');

    const savedToken = localStorage.getItem('token');
    const savedEmail = localStorage.getItem('userEmail');

    if (savedToken && savedEmail) {
        token = savedToken;
        currentUserEmail = savedEmail;
        currentUserId = localStorage.getItem('userId');
        currentUserRole = localStorage.getItem('userRole') || 'USER';

        showApp();
        loadUserInfo();
        loadEvents();
    } else {
        document.getElementById('authBlock').classList.remove('hidden');
        document.getElementById('appBlock').classList.add('hidden');
    }
});

function showApp() {
    console.log('Показ приложения');
    document.getElementById('authBlock').classList.add('hidden');
    document.getElementById('appBlock').classList.remove('hidden');
    document.getElementById('userEmailDisplay').innerText = currentUserEmail;
    updateUIRole();
}

function switchAuthTab(mode) {
    document.querySelectorAll('.nav-pills .nav-link').forEach(el => el.classList.remove('active'));
    event.target.classList.add('active');
    const isLogin = mode === 'login';
    document.getElementById('submitBtn').innerHTML = isLogin ?
        '<i class="fas fa-sign-in-alt me-2"></i>Войти' :
        '<i class="fas fa-user-plus me-2"></i>Зарегистрироваться';
    document.getElementById('totpGroup').classList.add('hidden');
}

function switchMainTab(tab) {
    console.log('Переключение на вкладку:', tab);

    const eventsTab = document.getElementById('eventsTab');
    const applicationsTab = document.getElementById('applicationsTab');
    const profileTab = document.getElementById('profileTab');
    const adminTab = document.getElementById('adminTab');

    if (eventsTab) eventsTab.classList.add('hidden');
    if (applicationsTab) applicationsTab.classList.add('hidden');
    if (profileTab) profileTab.classList.add('hidden');
    if (adminTab) adminTab.classList.add('hidden');

    document.getElementById(tab + 'Tab').classList.remove('hidden');

    const token = localStorage.getItem('token');
    if (!token) return;

    if (tab === 'applications') loadApplications();
    if (tab === 'profile') loadProfile();
    if (tab === 'admin') {
        if (typeof loadAllApplications === 'function') loadAllApplications();
        if (typeof loadAllEvents === 'function') loadAllEvents();
    }
}

// Авторизация
document.getElementById('authForm').addEventListener('submit', async (e) => {
    e.preventDefault();

    const email = document.getElementById('email').value;
    const password = document.getElementById('password').value;
    const totpCode = document.getElementById('totpCode').value;

    const isLogin = document.querySelector('.nav-pills .active').innerText === 'Вход';
    const url = isLogin ? `${getApiUrl('auth')}/login` : `${getApiUrl('auth')}/register`;
    const payload = isLogin ? { email, password, totpCode } : { email, password };

    try {
        const response = await fetch(url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        const data = await response.json();

        if (!response.ok) {
            alert(data.message || 'Ошибка');
            return;
        }

        if (!isLogin) {
            alert('Регистрация успешна! Проверьте email для подтверждения.');
            switchAuthTab('login');
        } else if (data.twoFactorRequired) {
            document.getElementById('totpGroup').classList.remove('hidden');
            alert('Введите код двухфакторной аутентификации');
        } else if (data.accessToken) {
            token = data.accessToken;
            currentUserEmail = email;
            localStorage.setItem('token', token);
            localStorage.setItem('userEmail', email);

            try {
                const payload = JSON.parse(atob(token.split('.')[1]));
                currentUserId = payload.userId;
                currentUserRole = payload.role || 'USER';
                localStorage.setItem('userId', currentUserId);
                localStorage.setItem('userRole', currentUserRole);
            } catch (e) {}

            showApp();
            await loadUserInfo();
            loadEvents();
        }
    } catch (err) {
        alert('Ошибка соединения с сервером');
    }
});

function updateUIRole() {
    const roleDisplay = document.getElementById('userRoleDisplay');
    if (!roleDisplay) return;

    roleDisplay.innerText = currentUserRole;
    let bgColor = currentUserRole === 'ADMIN' ? 'danger' : (currentUserRole === 'MODERATOR' ? 'warning' : 'secondary');
    roleDisplay.className = `badge bg-${bgColor}`;

    const adminTabItem = document.getElementById('adminTabItem');
    if (adminTabItem) {
        adminTabItem.classList.toggle('hidden', currentUserRole !== 'ADMIN' && currentUserRole !== 'MODERATOR');
    }
}

function logout() {
    console.log('Выход из системы');
    localStorage.clear();
    location.reload();
}

window.switchAuthTab = switchAuthTab;
window.switchMainTab = switchMainTab;
window.logout = logout;