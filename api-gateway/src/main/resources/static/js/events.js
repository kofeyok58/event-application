// Загрузка мероприятий
async function loadEvents() {
    console.log('loadEvents вызвана');
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        const response = await fetch('/api/events', {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (!response.ok) throw new Error('Ошибка загрузки');

        const events = await response.json();
        const list = document.getElementById('eventsList');

        if (!events?.length) {
            list.innerHTML = '<div class="text-muted">Нет мероприятий</div>';
            return;
        }

        list.innerHTML = events.map(event => `
            <div class="event-card">
                <h6>${event.title || 'Без названия'}</h6>
                <p>${event.description || ''}</p>
                <small>${event.startDate ? new Date(event.startDate).toLocaleString() : 'Дата не указана'}</small>
                <button class="btn btn-sm btn-success ms-2" onclick="applyForEvent(${event.id})">Подать заявку</button>
            </div>
        `).join('');
    } catch (error) {
        document.getElementById('eventsList').innerHTML = '<div class="text-danger">Ошибка загрузки</div>';
    }
}

// Создание мероприятия
async function createNewEvent() {
    console.log('=== createNewEvent called ===');
    const token = localStorage.getItem('token');
    if (!token) { alert('Ошибка: не авторизованы'); return; }

    const eventData = {
        title: document.getElementById('eventTitle').value,
        type: document.getElementById('eventType').value,
        description: document.getElementById('eventDescription').value || '',
        startDate: document.getElementById('eventStartDate').value,
        location: document.getElementById('eventLocation').value || '',
        maxParticipants: 100
    };

    if (!eventData.title || !eventData.startDate) {
        alert('Заполните название и дату');
        return;
    }

    try {
        const response = await fetch('/api/events', {
            method: 'POST',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(eventData)
        });

        if (response.ok) {
            alert('Мероприятие успешно создано!');
            document.getElementById('createEventForm').reset();
            loadEvents();
            if (typeof loadAllEvents === 'function') loadAllEvents();
        } else {
            alert('Ошибка создания мероприятия');
        }
    } catch (error) {
        alert('Ошибка соединения');
    }
}

// Загрузка заявок пользователя
async function loadApplications() {
    console.log('loadApplications вызвана');
    const token = localStorage.getItem('token');
    const userId = localStorage.getItem('userId');

    if (!token || !userId) return;

    try {
        const response = await fetch(`/api/applications/my?userId=${userId}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (!response.ok) throw new Error();

        const apps = await response.json();
        const list = document.getElementById('applicationsList');

        if (!apps?.length) {
            list.innerHTML = '<div class="text-muted">Нет заявок</div>';
            return;
        }

        list.innerHTML = apps.map(app => `
            <div class="application-card">
                <div><strong>${app.eventTitle || 'Мероприятие'}</strong></div>
                <span class="status-badge status-${(app.status || 'PENDING').toLowerCase()}">${app.status || 'PENDING'}</span>
                <div class="mt-2"><small>Подано: ${app.appliedAt ? new Date(app.appliedAt).toLocaleString() : 'Неизвестно'}</small></div>
            </div>
        `).join('');
    } catch (error) {
        console.error('Ошибка:', error);
    }
}

// Подача заявки
async function applyForEvent(eventId) {
    const token = localStorage.getItem('token');
    const userId = localStorage.getItem('userId');

    if (!token || !userId) {
        alert('Ошибка: не авторизованы');
        return;
    }

    if (!confirm('Подать заявку на участие?')) return;

    try {
        const response = await fetch('/api/applications', {
            method: 'POST',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                eventId: eventId,
                comment: 'Хочу принять участие'
            })
        });

        if (response.ok) {
            alert('Заявка успешно подана!');
            loadApplications();
        } else {
            alert('Ошибка подачи заявки');
        }
    } catch (error) {
        alert('Ошибка соединения');
    }
}

window.loadEvents = loadEvents;
window.createNewEvent = createNewEvent;
window.loadApplications = loadApplications;
window.applyForEvent = applyForEvent;