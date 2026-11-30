const { describe, it, afterEach } = require('node:test');
const assert = require('node:assert/strict');
const { ApiError, resolveDefaultApiBaseUrl, createApiClient } = require('../../js/services/api.js');

const originalFetch = global.fetch;

afterEach(() => {
    global.fetch = originalFetch;
});

function mockJsonResponse(status, body) {
    return Promise.resolve({
        ok: status >= 200 && status < 300,
        status,
        headers: {
            get: (name) => (name.toLowerCase() === 'content-type' ? 'application/json' : null)
        },
        text: () => Promise.resolve(body === null ? '' : JSON.stringify(body))
    });
}

describe('api client service', () => {
    it('sends credentials include and JSON payload on login and register', async () => {
        const calls = [];
        global.fetch = (url, options) => {
            calls.push({ url, options });
            return mockJsonResponse(200, { token: 'jwt', user: { id: 1, nombre: 'Julian', email: 'j@taskora.com' } });
        };

        const api = createApiClient('http://localhost:8080/api');
        const loginRes = await api.login({ email: 'j@taskora.com', password: 'secret' });
        assert.equal(loginRes.user.email, 'j@taskora.com');
        assert.equal(calls[0].url, 'http://localhost:8080/api/auth/login');
        assert.equal(calls[0].options.method, 'POST');
        assert.equal(calls[0].options.credentials, 'include');
        assert.equal(calls[0].options.headers['Content-Type'], 'application/json');

        await api.register({ nombre: 'Julian', email: 'j@taskora.com', password: 'secret' });
        assert.equal(calls[1].url, 'http://localhost:8080/api/auth/register');
        assert.equal(calls[1].options.method, 'POST');
    });

    it('calls me and logout with credentials include', async () => {
        const calls = [];
        global.fetch = (url, options) => {
            calls.push({ url, options });
            return mockJsonResponse(200, { id: 1, nombre: 'Julian', email: 'j@taskora.com' });
        };

        const api = createApiClient('http://localhost:8080/api');
        const me = await api.me();
        assert.equal(me.id, 1);
        assert.equal(calls[0].url, 'http://localhost:8080/api/auth/me');
        assert.equal(calls[0].options.method, 'GET');
        assert.equal(calls[0].options.credentials, 'include');

        await api.logout();
        assert.equal(calls[1].url, 'http://localhost:8080/api/auth/logout');
        assert.equal(calls[1].options.method, 'POST');
    });

    it('builds query string for getTasks filters and handles 204 on deleteTask', async () => {
        const calls = [];
        global.fetch = (url, options) => {
            calls.push({ url, options });
            if (options.method === 'DELETE') {
                return Promise.resolve({
                    ok: true,
                    status: 204,
                    headers: { get: () => null },
                    text: () => Promise.resolve('')
                });
            }
            return mockJsonResponse(200, []);
        };

        const api = createApiClient('http://localhost:8080/api');
        await api.getTasks({ estado: 'POR HACER', search: 'sprint' });
        assert.equal(calls[0].url, 'http://localhost:8080/api/tasks?estado=POR+HACER&search=sprint');

        const delRes = await api.deleteTask(42);
        assert.equal(delRes, null);
        assert.equal(calls[1].url, 'http://localhost:8080/api/tasks/42');
        assert.equal(calls[1].options.method, 'DELETE');
    });

    it('throws ApiError with fieldErrors on 400 and status message on 401/409', async () => {
        global.fetch = () =>
            mockJsonResponse(400, {
                status: 400,
                message: 'Error de validación en los datos enviados.',
                errors: { email: 'El formato del email no es válido.' }
            });

        const api = createApiClient('http://localhost:8080/api');
        await assert.rejects(
            () => api.register({ nombre: 'Julian', email: 'bad', password: 'secret' }),
            (err) => {
                assert.ok(err instanceof ApiError);
                assert.equal(err.status, 400);
                assert.equal(err.fieldErrors.email, 'El formato del email no es válido.');
                return true;
            }
        );

        global.fetch = () =>
            mockJsonResponse(401, { status: 401, message: 'Credenciales inválidas.' });
        await assert.rejects(
            () => api.login({ email: 'j@taskora.com', password: 'wrong' }),
            (err) => err instanceof ApiError && err.status === 401 && err.message === 'Credenciales inválidas.'
        );

        global.fetch = () =>
            mockJsonResponse(409, { status: 409, message: 'Ya existe una cuenta registrada con ese correo electrónico.' });
        await assert.rejects(
            () => api.register({ nombre: 'Julian', email: 'j@taskora.com', password: 'secret' }),
            (err) => err instanceof ApiError && err.status === 409
        );
    });

    it('resolves default API base URL dynamically for 127.0.0.1, localhost, and custom override', () => {
        assert.equal(resolveDefaultApiBaseUrl(undefined), 'http://localhost:8080/api');
        assert.equal(
            resolveDefaultApiBaseUrl({ location: { hostname: '127.0.0.1' } }),
            'http://127.0.0.1:8080/api'
        );
        assert.equal(
            resolveDefaultApiBaseUrl({ location: { hostname: 'localhost' } }),
            'http://localhost:8080/api'
        );
        assert.equal(
            resolveDefaultApiBaseUrl({
                TASKORA_API_URL: 'https://api.taskora.app/api',
                location: { hostname: '127.0.0.1' }
            }),
            'https://api.taskora.app/api'
        );
    });

    it('throws ApiError with isNetworkError true when fetch rejects', async () => {
        global.fetch = () => Promise.reject(new TypeError('Failed to fetch'));

        const api = createApiClient('http://localhost:8080/api');
        await assert.rejects(
            () => api.me(),
            (err) => {
                assert.ok(err instanceof ApiError);
                assert.equal(err.status, 0);
                assert.equal(err.isNetworkError, true);
                return true;
            }
        );
    });
});
