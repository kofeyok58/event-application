// Загрузка информации о пользователе
async function loadUserInfo() {
    try {
        console.log('Загрузка профиля пользователя...');
        const response = await fetch(`${getApiUrl('profile')}/me`, {
            headers: { 'Authorization': `Bearer ${localStorage.getItem('token')}` }
        });

        if (response.ok) {
            const profile = await response.json();
            if (profile.role) {
                currentUserRole = profile.role;
                localStorage.setItem('userRole', currentUserRole);
            }
            if (profile.userId) {
                currentUserId = profile.userId;
                localStorage.setItem('userId', currentUserId);
            }
            updateUIRole();
        }
    } catch (error) {
        console.error('Error loading user info:', error);
    }
}

// Загрузка профиля для главной страницы
async function loadProfile() {
    const token = localStorage.getItem('token');
    const userId = localStorage.getItem('userId');

    if (!token || !userId) return;

    try {
        const cacheBuster = Date.now();
        const response = await fetch(`/api/profile/${userId}?_=${cacheBuster}`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Cache-Control': 'no-cache, no-store, must-revalidate'
            }
        });

        if (response.ok) {
            const profile = await response.json();

            let mainImageUrl = 'data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'150\' height=\'150\' viewBox=\'0 0 150 150\'%3E%3Crect width=\'150\' height=\'150\' fill=\'%236c757d\'/%3E%3Ctext x=\'50%25\' y=\'50%25\' text-anchor=\'middle\' dy=\'.3em\' fill=\'white\' font-size=\'14\'%3ENo Photo%3C/text%3E%3C/svg%3E';

            if (profile.images?.length > 0) {
                const mainImage = profile.images.find(img => img.main === true);
                if (mainImage) {
                    mainImageUrl = `/api/profile/${userId}/images/${mainImage.id}?t=${Date.now()}`;
                } else {
                    mainImageUrl = `/api/profile/${userId}/images/${profile.images[0].id}?t=${Date.now()}`;
                }
            }

            document.getElementById('profileContent').innerHTML = `
                <div class="row">
                    <div class="col-md-8">
                        <p><strong><i class="fas fa-envelope me-2"></i>Email:</strong> ${profile.email || 'Не указан'}</p>
                        <p><strong><i class="fas fa-user me-2"></i>Имя:</strong> ${profile.firstName || 'Не указано'}</p>
                        <p><strong><i class="fas fa-user me-2"></i>Фамилия:</strong> ${profile.lastName || 'Не указана'}</p>
                        <p><strong><i class="fas fa-phone me-2"></i>Телефон:</strong> ${profile.phone || 'Не указан'}</p>
                        <p><strong><i class="fas fa-info-circle me-2"></i>О себе:</strong> ${profile.bio || 'Не указано'}</p>
                        <p><strong><i class="fas fa-tag me-2"></i>Роль:</strong>
                            <span class="badge ${profile.role === 'ADMIN' ? 'bg-danger' : (profile.role === 'MODERATOR' ? 'bg-warning' : 'bg-secondary')}">
                                ${profile.role || 'USER'}
                            </span>
                        </p>
                    </div>
                    <div class="col-md-4 text-center">
                        <div class="mb-3">
                            <img src="${mainImageUrl}"
                                 class="img-fluid rounded-circle"
                                 style="width: 150px; height: 150px; object-fit: cover; border: 3px solid #007bff;">
                        </div>
                        <button class="btn btn-sm btn-outline-primary" onclick="window.location.href='profile.html?userId=${profile.userId}'">
                            <i class="fas fa-edit me-1"></i>Редактировать профиль
                        </button>
                        <button class="btn btn-sm btn-outline-info mt-2" onclick="refreshProfile()">
                            <i class="fas fa-sync me-1"></i>Обновить
                        </button>
                    </div>
                </div>
            `;
        }
    } catch (error) {
        console.error('Error loading profile:', error);
    }
}

async function refreshProfile() {
    console.log('Refreshing profile...');
    const profileContent = document.getElementById('profileContent');
    if (profileContent) {
        const images = profileContent.querySelectorAll('img');
        images.forEach(img => {
            if (img.src && !img.src.includes('data:image')) {
                img.src = img.src.split('?')[0] + '?t=' + Date.now();
            }
        });
    }
    await loadProfile();
    showToast('Успех', 'Профиль обновлён', 'success');
}

function showToast(title, message, type) {
    let toastContainer = document.querySelector('.toast-container');
    if (!toastContainer) {
        toastContainer = document.createElement('div');
        toastContainer.className = 'toast-container position-fixed bottom-0 end-0 p-3';
        document.body.appendChild(toastContainer);

        const toastEl = document.createElement('div');
        toastEl.id = 'dynamicToast';
        toastEl.className = 'toast';
        toastEl.setAttribute('role', 'alert');
        toastEl.innerHTML = `
            <div class="toast-header">
                <strong class="me-auto" id="dynamicToastTitle"></strong>
                <button type="button" class="btn-close" data-bs-dismiss="toast"></button>
            </div>
            <div class="toast-body" id="dynamicToastMessage"></div>
        `;
        toastContainer.appendChild(toastEl);
    }

    const toast = document.getElementById('dynamicToast');
    document.getElementById('dynamicToastTitle').textContent = title;
    document.getElementById('dynamicToastMessage').textContent = message;
    toast.className = `toast bg-${type} text-white`;
    new bootstrap.Toast(toast).show();
}

window.loadUserInfo = loadUserInfo;
window.loadProfile = loadProfile;
window.refreshProfile = refreshProfile;
window.showToast = showToast;