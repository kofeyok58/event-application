// Конфигурация API
const API_CONFIG = {
    // Используем gateway
    gateway: '',

    // Получаем базовый URL из текущего location
    baseUrl: window.location.origin
};

function getApiUrl(service) {
    // Используем относительные пути через gateway
    return `/api/${service}`;
}

console.log('API Gateway URL:', getApiUrl('auth'));