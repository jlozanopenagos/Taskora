const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function validateLoginForm(values = {}) {
    const errors = {};
    const email = (values.email || '').trim();
    const password = values.password || '';

    if (!email) {
        errors.email = 'El email es obligatorio.';
    } else if (!EMAIL_REGEX.test(email)) {
        errors.email = 'El formato del email no es válido.';
    }

    if (!password || !password.trim()) {
        errors.password = 'La contraseña es obligatoria.';
    }

    return {
        isValid: Object.keys(errors).length === 0,
        errors
    };
}

function validateRegisterForm(values = {}) {
    const errors = {};
    const nombre = (values.nombre || '').trim();
    const email = (values.email || '').trim();
    const password = values.password || '';

    if (!nombre) {
        errors.nombre = 'El nombre es obligatorio.';
    } else if (nombre.length < 2 || nombre.length > 100) {
        errors.nombre = 'El nombre debe tener entre 2 y 100 caracteres.';
    }

    if (!email) {
        errors.email = 'El email es obligatorio.';
    } else if (email.length > 150) {
        errors.email = 'El email no puede superar los 150 caracteres.';
    } else if (!EMAIL_REGEX.test(email)) {
        errors.email = 'El formato del email no es válido.';
    }

    if (!password) {
        errors.password = 'La contraseña es obligatoria.';
    } else if (password.length < 6 || password.length > 100) {
        errors.password = 'La contraseña debe tener entre 6 y 100 caracteres.';
    }

    return {
        isValid: Object.keys(errors).length === 0,
        errors
    };
}

function setAuthFieldError(inputId, message) {
    if (typeof document === 'undefined') return;
    const input = document.getElementById(inputId);
    const errorEl = document.getElementById(`error-${inputId}`);
    if (message) {
        if (input) input.classList.add('input-error');
        if (errorEl) errorEl.textContent = message;
    } else {
        if (input) input.classList.remove('input-error');
        if (errorEl) errorEl.textContent = '';
    }
}

function applyFieldErrors(fieldMap, errors = {}) {
    Object.entries(fieldMap).forEach(([key, inputId]) => {
        setAuthFieldError(inputId, errors[key]);
    });
}

function initAuth({ api, onAuthenticated, onLoggedOut } = {}) {
    const client = api || (typeof window !== 'undefined' ? window.taskoraApi : null);
    if (typeof document === 'undefined' || !client) {
        return null;
    }

    const authLoading = document.getElementById('auth-loading');
    const authSection = document.getElementById('auth-section');
    const authHeading = document.getElementById('auth-heading');
    const authAlert = document.getElementById('auth-alert');
    const boardLayout = document.getElementById('board-layout');
    const sessionBar = document.getElementById('user-session-bar');
    const sessionUserName = document.getElementById('session-user-name');
    const sessionUserEmail = document.getElementById('session-user-email');
    const logoutBtn = document.getElementById('btn-logout');

    const tabLogin = document.getElementById('tab-login');
    const tabRegister = document.getElementById('tab-register');
    const loginForm = document.getElementById('login-form');
    const registerForm = document.getElementById('register-form');

    const loginFields = {
        email: 'login-email',
        password: 'login-password'
    };
    const registerFields = {
        nombre: 'register-name',
        email: 'register-email',
        password: 'register-password'
    };

    function showAlert(message) {
        if (!authAlert) return;
        authAlert.textContent = message || '';
        authAlert.classList.toggle('hidden', !message);
    }

    function clearAllErrors() {
        applyFieldErrors(loginFields, {});
        applyFieldErrors(registerFields, {});
        showAlert('');
    }

    function switchTab(mode) {
        const isRegister = mode === 'register';
        clearAllErrors();

        if (tabLogin) {
            tabLogin.classList.toggle('active', !isRegister);
            tabLogin.setAttribute('aria-selected', String(!isRegister));
        }
        if (tabRegister) {
            tabRegister.classList.toggle('active', isRegister);
            tabRegister.setAttribute('aria-selected', String(isRegister));
        }
        if (loginForm) loginForm.classList.toggle('hidden', isRegister);
        if (registerForm) registerForm.classList.toggle('hidden', !isRegister);
        if (authHeading) authHeading.textContent = isRegister ? 'Crear cuenta' : 'Iniciar sesión';
    }

    function showAuthenticated(user) {
        if (authLoading) authLoading.classList.add('hidden');
        if (authSection) authSection.classList.add('hidden');
        if (boardLayout) boardLayout.classList.remove('hidden');
        if (sessionBar) sessionBar.classList.remove('hidden');

        if (sessionUserName) sessionUserName.textContent = (user && user.nombre) ? user.nombre : '';
        if (sessionUserEmail) sessionUserEmail.textContent = (user && user.email) ? user.email : '';

        if (loginForm) loginForm.reset();
        if (registerForm) registerForm.reset();
        clearAllErrors();

        if (typeof onAuthenticated === 'function') {
            onAuthenticated(user);
        }
    }

    function showUnauthenticated(alertMessage = '') {
        if (authLoading) authLoading.classList.add('hidden');
        if (boardLayout) boardLayout.classList.add('hidden');
        if (sessionBar) sessionBar.classList.add('hidden');
        if (sessionUserName) sessionUserName.textContent = '';
        if (sessionUserEmail) sessionUserEmail.textContent = '';
        if (authSection) authSection.classList.remove('hidden');

        switchTab('login');
        if (alertMessage) {
            showAlert(alertMessage);
        }

        if (typeof onLoggedOut === 'function') {
            onLoggedOut();
        }
    }

    // Limpiar error individual al escribir
    [...Object.values(loginFields), ...Object.values(registerFields)].forEach((inputId) => {
        const input = document.getElementById(inputId);
        if (input) {
            input.addEventListener('input', () => {
                setAuthFieldError(inputId, undefined);
                showAlert('');
            });
        }
    });

    if (tabLogin) {
        tabLogin.addEventListener('click', () => switchTab('login'));
    }
    if (tabRegister) {
        tabRegister.addEventListener('click', () => switchTab('register'));
    }

    if (loginForm) {
        loginForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            showAlert('');

            const payload = {
                email: (document.getElementById('login-email')?.value || '').trim(),
                password: document.getElementById('login-password')?.value || ''
            };

            const validation = validateLoginForm(payload);
            applyFieldErrors(loginFields, validation.errors);
            if (!validation.isValid) return;

            const submitBtn = document.getElementById('btn-login-submit');
            if (submitBtn) submitBtn.disabled = true;

            try {
                const response = await client.login(payload);
                showAuthenticated(response && response.user ? response.user : response);
            } catch (error) {
                if (error && error.fieldErrors && Object.keys(error.fieldErrors).length > 0) {
                    applyFieldErrors(loginFields, error.fieldErrors);
                }
                showAlert((error && error.message) || 'No se pudo iniciar sesión.');
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });
    }

    if (registerForm) {
        registerForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            showAlert('');

            const payload = {
                nombre: (document.getElementById('register-name')?.value || '').trim(),
                email: (document.getElementById('register-email')?.value || '').trim(),
                password: document.getElementById('register-password')?.value || ''
            };

            const validation = validateRegisterForm(payload);
            applyFieldErrors(registerFields, validation.errors);
            if (!validation.isValid) return;

            const submitBtn = document.getElementById('btn-register-submit');
            if (submitBtn) submitBtn.disabled = true;

            try {
                const response = await client.register(payload);
                showAuthenticated(response && response.user ? response.user : response);
            } catch (error) {
                if (error && error.fieldErrors && Object.keys(error.fieldErrors).length > 0) {
                    applyFieldErrors(registerFields, error.fieldErrors);
                }
                showAlert((error && error.message) || 'No se pudo completar el registro.');
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });
    }

    if (logoutBtn) {
        logoutBtn.addEventListener('click', async () => {
            logoutBtn.disabled = true;
            try {
                await client.logout();
                showUnauthenticated();
            } catch (error) {
                showUnauthenticated((error && error.message) ? error.message : '');
            } finally {
                logoutBtn.disabled = false;
            }
        });
    }

    async function checkSession() {
        // Valida la cookie HttpOnly al cargar la página para decidir entre login o tablero
        try {
            const user = await client.me();
            showAuthenticated(user);
        } catch (error) {
            if (error && error.status === 401) {
                showUnauthenticated();
            } else {
                showUnauthenticated((error && error.message) || 'No se pudo verificar la sesión.');
            }
        }
    }

    checkSession();

    return {
        checkSession,
        switchTab
    };
}

if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        validateLoginForm,
        validateRegisterForm,
        initAuth
    };
}
if (typeof window !== 'undefined') {
    window.validateLoginForm = validateLoginForm;
    window.validateRegisterForm = validateRegisterForm;
    window.initAuth = initAuth;
}
