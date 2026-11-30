class ApiError extends Error {
    constructor(message, { status = 0, fieldErrors = {}, isNetworkError = false, payload = null } = {}) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.fieldErrors = fieldErrors;
        this.isNetworkError = isNetworkError;
        this.payload = payload;
    }
}

function defaultHttpMessage(status) {
    switch (status) {
        case 400:
            return 'Los datos enviados no son válidos.';
        case 401:
            return 'No autorizado. Inicia sesión para continuar.';
        case 403:
            return 'No tienes permisos para realizar esta acción.';
        case 404:
            return 'No se encontró el recurso solicitado.';
        case 409:
            return 'El registro entra en conflicto con un dato existente.';
        default:
            return 'Ocurrió un error inesperado al comunicarse con el servidor.';
    }
}

function resolveDefaultApiBaseUrl(win = (typeof window !== 'undefined' ? window : undefined)) {
    if (win && win.TASKORA_API_URL) {
        return win.TASKORA_API_URL;
    }
    // Iguala 127.0.0.1 vs localhost para que el navegador no bloquee la cookie SameSite=Lax
    if (win && win.location && win.location.hostname === '127.0.0.1') {
        return 'http://127.0.0.1:8080/api';
    }
    return 'http://localhost:8080/api';
}

function createApiClient(baseUrl) {
    const resolvedBaseUrl = baseUrl || resolveDefaultApiBaseUrl();

    async function request(path, options = {}) {
        const headers = {
            Accept: 'application/json',
            ...(options.headers || {})
        };

        let body;
        if (options.body !== undefined) {
            headers['Content-Type'] = 'application/json';
            body = typeof options.body === 'string' ? options.body : JSON.stringify(options.body);
        }

        let response;
        try {
            // credentials: 'include' envía la cookie HttpOnly del JWT en cada petición
            response = await fetch(`${resolvedBaseUrl}${path}`, {
                method: options.method || 'GET',
                credentials: 'include',
                headers,
                body
            });
        } catch (error) {
            throw new ApiError(
                'No se pudo conectar con el servidor. Verifica que el backend esté encendido.',
                { status: 0, isNetworkError: true }
            );
        }

        if (response.status === 204) {
            return null;
        }

        let payload = null;
        const contentType = response.headers && typeof response.headers.get === 'function'
            ? (response.headers.get('content-type') || '')
            : '';

        if (contentType.includes('application/json')) {
            const rawText = await response.text();
            if (rawText) {
                try {
                    payload = JSON.parse(rawText);
                } catch (parseError) {
                    payload = null;
                }
            }
        }

        if (!response.ok) {
            const message = (payload && payload.message) ? payload.message : defaultHttpMessage(response.status);
            const fieldErrors = (payload && payload.errors && typeof payload.errors === 'object')
                ? payload.errors
                : {};
            throw new ApiError(message, {
                status: response.status,
                fieldErrors,
                payload
            });
        }

        return payload;
    }

    return {
        // Autenticación y usuarios
        register(data) {
            return request('/auth/register', { method: 'POST', body: data });
        },
        login(data) {
            return request('/auth/login', { method: 'POST', body: data });
        },
        logout() {
            return request('/auth/logout', { method: 'POST' });
        },
        me() {
            return request('/auth/me');
        },
        searchUsers(query = '') {
            const q = String(query || '').trim();
            const params = new URLSearchParams();
            if (q) params.set('q', q);
            const suffix = params.toString();
            return request(suffix ? `/users/search?${suffix}` : '/users/search');
        },

        // Tareas
        getTasks({ estado, search } = {}) {
            const params = new URLSearchParams();
            if (estado && String(estado).trim()) {
                params.set('estado', String(estado).trim());
            }
            if (search && String(search).trim()) {
                params.set('search', String(search).trim());
            }
            const queryString = params.toString();
            return request(queryString ? `/tasks?${queryString}` : '/tasks');
        },
        getTaskById(id) {
            return request(`/tasks/${id}`);
        },
        createTask(data) {
            return request('/tasks', { method: 'POST', body: data });
        },
        updateTask(id, data) {
            return request(`/tasks/${id}`, { method: 'PUT', body: data });
        },
        updateTaskStatus(id, estado) {
            return request(`/tasks/${id}/status`, { method: 'PATCH', body: { estado } });
        },
        deleteTask(id) {
            return request(`/tasks/${id}`, { method: 'DELETE' });
        },

        // Subtareas, colaboradores y fases
        getSubtasks(taskId) {
            return request(`/tasks/${taskId}/subtasks`);
        },
        getCollaborators(taskId) {
            return request(`/tasks/${taskId}/collaborators`);
        },
        addCollaborator(taskId, data) {
            return request(`/tasks/${taskId}/collaborators`, { method: 'POST', body: data });
        },
        removeCollaborator(taskId, usuarioId) {
            return request(`/tasks/${taskId}/collaborators/${usuarioId}`, { method: 'DELETE' });
        },
        getPhases(taskId) {
            return request(`/tasks/${taskId}/phases`);
        },
        createPhase(taskId, data) {
            return request(`/tasks/${taskId}/phases`, { method: 'POST', body: data });
        },
        updatePhase(taskId, phaseId, data) {
            return request(`/tasks/${taskId}/phases/${phaseId}`, { method: 'PUT', body: data });
        },
        deletePhase(taskId, phaseId) {
            return request(`/tasks/${taskId}/phases/${phaseId}`, { method: 'DELETE' });
        },
        assignUserToPhase(taskId, phaseId, usuarioId) {
            return request(`/tasks/${taskId}/phases/${phaseId}/assignees`, {
                method: 'POST',
                body: { usuarioId }
            });
        },
        updatePhaseAssignment(taskId, phaseId, usuarioId, completadoPorUsuario) {
            return request(`/tasks/${taskId}/phases/${phaseId}/assignees/${usuarioId}`, {
                method: 'PATCH',
                body: { completadoPorUsuario }
            });
        },
        removeUserFromPhase(taskId, phaseId, usuarioId) {
            return request(`/tasks/${taskId}/phases/${phaseId}/assignees/${usuarioId}`, {
                method: 'DELETE'
            });
        }
    };
}

const taskoraApi = createApiClient();

if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        ApiError,
        resolveDefaultApiBaseUrl,
        createApiClient,
        taskoraApi
    };
}
if (typeof window !== 'undefined') {
    window.ApiError = ApiError;
    window.resolveDefaultApiBaseUrl = resolveDefaultApiBaseUrl;
    window.createApiClient = createApiClient;
    window.taskoraApi = taskoraApi;
}
