// Загрузка всех заявок для админ-панели
async function loadAllApplications() {
    if (currentUserRole !== 'ADMIN' && currentUserRole !== 'MODERATOR') {
        alert('Доступ запрещен');
        return;
    }

    const list = document.getElementById('allApplicationsList');
    list.innerHTML = '<div class="loading">Загрузка заявок...</div>';

    try {
        const response = await fetch(`${getApiUrl('applications')}/active`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (!response.ok) throw new Error();

        const apps = await response.json();

        if (!apps?.length) {
            list.innerHTML = '<div class="text-muted">Нет активных заявок</div>';
            return;
        }

        const userIds = [...new Set(apps.map(app => app.userId))];
        const usersMap = new Map();

        for (const userId of userIds) {
            try {
                const userResponse = await fetch(`/api/profile/${userId}`, {
                    headers: { 'Authorization': `Bearer ${token}` }
                });
                if (userResponse.ok) {
                    usersMap.set(userId, await userResponse.json());
                }
            } catch (e) {}
        }

        list.innerHTML = apps.map(app => {
            const userProfile = usersMap.get(app.userId);
            const userName = userProfile
                ? `${userProfile.firstName || ''} ${userProfile.lastName || ''}`.trim() || userProfile.email || 'Пользователь'
                : `Пользователь ID: ${app.userId}`;

            let avatarUrl = 'data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'50\' height=\'50\' viewBox=\'0 0 50 50\'%3E%3Crect width=\'50\' height=\'50\' fill=\'%236c757d\'/%3E%3Ctext x=\'50%25\' y=\'50%25\' text-anchor=\'middle\' dy=\'.3em\' fill=\'white\' font-size=\'20\'%3E?%3C/text%3E%3C/svg%3E';

            if (userProfile?.images?.length > 0) {
                const mainImage = userProfile.images.find(img => img.main) || userProfile.images[0];
                if (mainImage) avatarUrl = `/api/profile/${app.userId}/images/${mainImage.id}`;
            }

            return `
                <div class="application-card">
                    <div class="d-flex align-items-start">
                        <a href="profile.html?userId=${app.userId}" target="_blank" class="me-3">
                            <img src="${avatarUrl}" class="rounded-circle" style="width: 50px; height: 50px; object-fit: cover; border: 2px solid #007bff;">
                        </a>
                        <div class="flex-grow-1">
                            <div>
                                <a href="profile.html?userId=${app.userId}" target="_blank" class="fw-bold">${userName}</a>
                                <span class="status-badge status-pending ms-2">PENDING</span>
                            </div>
                            <div class="text-muted small">${app.appliedAt ? new Date(app.appliedAt).toLocaleString() : ''}</div>
                            <div><strong>Мероприятие:</strong> ${app.eventTitle || 'Неизвестно'}</div>
                        </div>
                    </div>
                    <div class="mt-3">
                        <button class="btn btn-sm btn-success" onclick="updateApplicationStatus(${app.id}, 'APPROVED')">Одобрить</button>
                        <button class="btn btn-sm btn-danger" onclick="updateApplicationStatus(${app.id}, 'REJECTED')">Отклонить</button>
                    </div>
                </div>
            `;
        }).join('');
    } catch (error) {
        list.innerHTML = '<div class="text-danger">Ошибка загрузки</div>';
    }
}

// Загрузка всех мероприятий для админ-панели
async function loadAllEvents() {
    if (currentUserRole !== 'ADMIN' && currentUserRole !== 'MODERATOR') {
        alert('Доступ запрещен');
        return;
    }

    try {
        const response = await fetch('/api/events', {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        const events = await response.json();
        const list = document.getElementById('allEventsList');

        if (!events?.length) {
            list.innerHTML = '<div class="text-muted">Нет мероприятий</div>';
            return;
        }

        const canEdit = currentUserRole === 'ADMIN' || currentUserRole === 'MODERATOR';

        list.innerHTML = events.map(event => `
            <div class="event-card mb-2">
                <div><strong>${event.title}</strong></div>
                <div class="small">${event.startDate ? new Date(event.startDate).toLocaleString() : 'Дата не указана'}</div>
                <div><small>Место: ${event.location || 'Не указано'}</small></div>
                <div class="mt-2">
                    <span class="badge bg-primary">Записалось: ${event.currentParticipants || 0}</span>
                    <span class="badge bg-secondary">Максимум: ${event.maxParticipants || '∞'}</span>
                    <span class="badge ${event.isActive ? 'bg-success' : 'bg-danger'}">${event.isActive ? 'Активно' : 'Неактивно'}</span>
                </div>
                ${canEdit ? `
                    <div class="mt-2">
                        <button class="btn btn-sm btn-warning" onclick="editEvent(${event.id})"><i class="fas fa-edit"></i></button>
                        <button class="btn btn-sm btn-danger" onclick="deleteEvent(${event.id})"><i class="fas fa-trash"></i></button>
                    </div>
                ` : ''}
            </div>
        `).join('');
    } catch (error) {
        console.error('Ошибка:', error);
    }
}

// Обновление статуса заявки
async function updateApplicationStatus(applicationId, status) {
    if (!confirm(`Подтвердите ${status === 'APPROVED' ? 'одобрение' : 'отклонение'} заявки`)) return;

    try {
        const response = await fetch(`${getApiUrl('applications')}/${applicationId}?moderatorId=${currentUserId}`, {
            method: 'PUT',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ status: status })
        });

        if (response.ok) {
            alert(`Заявка ${status === 'APPROVED' ? 'одобрена' : 'отклонена'}!`);
            loadAllApplications();
            loadApplications();
        } else {
            alert('Ошибка обновления статуса');
        }
    } catch (error) {
        console.error('Ошибка:', error);
        alert('Ошибка соединения');
    }
}

// Редактирование мероприятия
async function editEvent(eventId) {
    try {
        const response = await fetch(`/api/events/${eventId}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        const event = await response.json();

        document.getElementById('editEventId').value = event.id;
        document.getElementById('editEventTitle').value = event.title || '';
        document.getElementById('editEventType').value = event.type || 'конференция';
        document.getElementById('editEventStartDate').value = event.startDate ? event.startDate.slice(0, 16) : '';
        document.getElementById('editEventLocation').value = event.location || '';
        document.getElementById('editEventDescription').value = event.description || '';
        document.getElementById('editEventMaxParticipants').value = event.maxParticipants || '';
        document.getElementById('editEventIsActive').checked = event.isActive !== false;

        new bootstrap.Modal(document.getElementById('editEventModal')).show();
    } catch (error) {
        alert('Ошибка загрузки мероприятия');
    }
}

// Сохранение изменений мероприятия
async function saveEventChanges() {
    const eventId = document.getElementById('editEventId').value;

    const eventData = {
        title: document.getElementById('editEventTitle').value,
        type: document.getElementById('editEventType').value,
        startDate: document.getElementById('editEventStartDate').value,
        location: document.getElementById('editEventLocation').value,
        description: document.getElementById('editEventDescription').value,
        maxParticipants: parseInt(document.getElementById('editEventMaxParticipants').value) || null,
        isActive: document.getElementById('editEventIsActive').checked
    };

    if (!eventData.title || !eventData.startDate) {
        alert('Заполните название и дату');
        return;
    }

    try {
        const response = await fetch(`/api/events/${eventId}`, {
            method: 'PUT',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(eventData)
        });

        if (response.ok) {
            alert('Мероприятие обновлено!');
            bootstrap.Modal.getInstance(document.getElementById('editEventModal')).hide();
            loadEvents();
            loadAllEvents();
        } else {
            alert('Ошибка обновления');
        }
    } catch (error) {
        alert('Ошибка соединения');
    }
}

// Удаление мероприятия
async function deleteEvent(eventId) {
    if (!confirm('Удалить мероприятие?')) return;

    try {
        const response = await fetch(`/api/events/${eventId}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (response.ok) {
            alert('Мероприятие удалено');
            loadEvents();
            loadAllEvents();
            loadAllApplications();
        } else {
            alert('Ошибка удаления');
        }
    } catch (error) {
        alert('Ошибка соединения');
    }
}

// 2FA функции
async function setup2FA() {
    try {
        const res = await fetch(`${getApiUrl('auth')}/2fa/setup?email=${currentUserEmail}`, {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const data = await res.json();
        if (data.qrCodeUrl) {
            document.getElementById('qrImage').src = data.qrCodeUrl;
            document.getElementById('qrBlock').classList.remove('hidden');
        }
    } catch (error) {
        alert('Ошибка настройки 2FA');
    }
}

async function confirm2FA() {
    const code = document.getElementById('qrConfirmCode').value;
    if (!code) { alert('Введите код'); return; }

    try {
        const res = await fetch(`${getApiUrl('auth')}/2fa/confirm?email=${currentUserEmail}`, {
            method: 'POST',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ code: code })
        });

        if (res.ok) {
            alert('2FA успешно включена!');
            close2FA();
        } else {
            alert('Неверный код');
        }
    } catch (error) {
        alert('Ошибка');
    }
}

function close2FA() {
    document.getElementById('qrBlock').classList.add('hidden');
    document.getElementById('qrConfirmCode').value = '';
}

window.loadAllApplications = loadAllApplications;
window.loadAllEvents = loadAllEvents;
window.updateApplicationStatus = updateApplicationStatus;
window.editEvent = editEvent;
window.saveEventChanges = saveEventChanges;
window.deleteEvent = deleteEvent;
window.setup2FA = setup2FA;
window.confirm2FA = confirm2FA;
window.close2FA = close2FA;