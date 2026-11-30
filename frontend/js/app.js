const taskManager = new TaskManager(typeof taskoraApi !== 'undefined' ? taskoraApi : null);

if (typeof window !== 'undefined') {
    window.taskManager = taskManager;
}

document.addEventListener('DOMContentLoaded', () => {
    const taskForm = document.getElementById('task-form');
    const tasksContainer = document.getElementById('tasks-container');
    const emptyState = document.getElementById('empty-state');
    const tasksCount = document.getElementById('tasks-count');
    const submitButton = document.getElementById('btn-submit-task');

    const nameInput = document.getElementById('task-name');
    const descInput = document.getElementById('task-description');
    const assigneeInput = document.getElementById('task-assignee');
    const dueDateInput = document.getElementById('task-due-date');
    const statusInput = document.getElementById('task-status');

    const filterSearchInput = document.getElementById('filter-search');
    const filterStatusSelect = document.getElementById('filter-status');
    const filterScopeSelect = document.getElementById('filter-scope');
    const filterShowSubtasksCheckbox = document.getElementById('filter-show-subtasks');
    const clearFiltersBtn = document.getElementById('btn-clear-filters');
    const assigneeSuggestions = document.getElementById('assignee-suggestions');
    const modalEditAssigneeInput = document.getElementById('modal-edit-assignee');
    const boardAlert = document.getElementById('board-alert');
    const boardAlertMessage = document.getElementById('board-alert-message');
    const retryTasksBtn = document.getElementById('btn-retry-tasks');
    const toastContainer = document.getElementById('toast-container');

    let authController = null;
    let taskModal = null;
    let searchDebounceTimer = null;
    let assigneeSearchTimer = null;

    function setMinDueDate() {
        if (dueDateInput && typeof getTodayString === 'function') {
            dueDateInput.min = getTodayString();
        }
        const subtaskDueInput = document.getElementById('subtask-due-date');
        if (subtaskDueInput && typeof getTodayString === 'function') {
            subtaskDueInput.min = getTodayString();
        }
    }

    function showToast(message, type = 'info') {
        if (!toastContainer || !message) return;
        const toast = document.createElement('div');
        toast.className = `toast toast-${type}`;
        toast.textContent = message;
        toastContainer.appendChild(toast);

        setTimeout(() => {
            if (toast.parentNode) {
                toast.parentNode.removeChild(toast);
            }
        }, 4000);
    }

    function showBoardError(message) {
        if (!boardAlert || !boardAlertMessage) return;
        boardAlertMessage.textContent = message || 'No se pudieron cargar las tareas.';
        boardAlert.classList.remove('hidden');
    }

    function clearBoardError() {
        if (!boardAlert || !boardAlertMessage) return;
        boardAlertMessage.textContent = '';
        boardAlert.classList.add('hidden');
    }

    function handleUnauthorized() {
        // Si la cookie expiró en medio de una acción, cierra el modal y vuelve a validar sesión
        if (taskModal) taskModal.close();
        if (authController && typeof authController.checkSession === 'function') {
            authController.checkSession();
        }
    }

    function getViewOptions() {
        return {
            scope: filterScopeSelect ? filterScopeSelect.value : 'all',
            showSubtasks: filterShowSubtasksCheckbox ? filterShowSubtasksCheckbox.checked : true
        };
    }

    function updateTasksView() {
        const visibleTasks = taskManager.getVisibleTasks(getViewOptions());
        const count = visibleTasks.length;

        if (tasksCount) {
            tasksCount.textContent = count === 1 ? '1 tarea' : `${count} tareas`;
        }

        if (emptyState) {
            emptyState.style.display = count === 0 ? 'block' : 'none';
        }
    }

    function renderTasks() {
        if (typeof taskManager.render === 'function' && tasksContainer) {
            taskManager.render(tasksContainer, getViewOptions());
        }
        updateTasksView();
    }

    async function loadAssigneeSuggestions(query = '') {
        if (!assigneeSuggestions || typeof taskoraApi === 'undefined' || !taskoraApi) return;
        try {
            const users = await taskoraApi.searchUsers(query);
            assigneeSuggestions.replaceChildren();
            (users || []).forEach((user) => {
                const option = document.createElement('option');
                option.value = user.nombre;
                option.label = `${user.nombre} (${user.email})`;
                assigneeSuggestions.appendChild(option);
            });
        } catch (ignored) {
            // Sugerencias opcionales
        }
    }

    async function refreshTasks() {
        const filters = {
            estado: filterStatusSelect ? filterStatusSelect.value : '',
            search: filterSearchInput ? filterSearchInput.value.trim() : ''
        };

        try {
            await taskManager.load(filters);
            clearBoardError();
            renderTasks();
        } catch (error) {
            if (error && error.status === 401) {
                handleUnauthorized();
                return;
            }
            const msg = (error && error.message) || 'No se pudieron cargar las tareas.';
            showBoardError(msg);
            showToast(msg, 'error');
        }
    }

    setMinDueDate();

    if (typeof initTaskModal === 'function') {
        taskModal = initTaskModal({
            api: typeof window !== 'undefined' ? window.taskoraApi : undefined,
            taskManager,
            onTaskChanged: refreshTasks,
            onNotify: showToast,
            onUnauthorized: handleUnauthorized
        });
    }

    if (taskForm) {
        taskForm.addEventListener('submit', async (event) => {
            event.preventDefault();

            if (!validateTaskForm()) {
                return;
            }

            const taskData = {
                nombre: nameInput.value.trim(),
                descripcion: descInput.value.trim(),
                asignadoA: assigneeInput.value.trim(),
                fechaDeEntrega: dueDateInput.value,
                estado: statusInput.value
            };

            if (submitButton) submitButton.disabled = true;

            try {
                await taskManager.addTask(taskData);
                renderTasks();
                taskForm.reset();
                clearTaskFormErrors();
                clearBoardError();
                showToast('Tarea creada correctamente.', 'success');
            } catch (error) {
                if (error && error.status === 401) {
                    handleUnauthorized();
                    return;
                }
                if (error && error.fieldErrors && typeof renderFieldValidation === 'function') {
                    const fieldMap = {
                        nombre: 'task-name',
                        descripcion: 'task-description',
                        asignadoA: 'task-assignee',
                        fechaDeEntrega: 'task-due-date',
                        estado: 'task-status'
                    };
                    Object.entries(error.fieldErrors).forEach(([field, msg]) => {
                        if (fieldMap[field]) {
                            renderFieldValidation(fieldMap[field], msg);
                        }
                    });
                }
                showToast((error && error.message) || 'No se pudo crear la tarea.', 'error');
            } finally {
                if (submitButton) submitButton.disabled = false;
            }
        });

        taskForm.addEventListener('reset', () => {
            setTimeout(() => {
                clearTaskFormErrors();
                setMinDueDate();
            }, 0);
        });

        [nameInput, descInput, assigneeInput, dueDateInput, statusInput].forEach((input) => {
            if (input) {
                const clearError = () => {
                    input.classList.remove('input-error');
                    const errorSpan = document.getElementById(`error-${input.id}`);
                    if (errorSpan) errorSpan.textContent = '';
                };

                input.addEventListener('input', clearError);
                input.addEventListener('change', clearError);
            }
        });
    }

    // Delegación única para píldoras del modal, botón Gestionar, completar y eliminar
    if (tasksContainer) {
        tasksContainer.addEventListener('click', async (event) => {
            const pillButton = event.target.closest('.meta-pill-btn');
            if (pillButton) {
                const taskElement = pillButton.closest('.task-card') || pillButton.parentElement;
                if (!taskElement) return;
                const task = taskManager.getTaskById(taskElement.dataset.taskId);
                if (task && taskModal) {
                    taskModal.open(task, pillButton.dataset.modalTab || 'edit');
                }
                return;
            }

            const manageButton = event.target.closest('.btn-manage');
            if (manageButton) {
                const taskElement = manageButton.closest('.task-card') || manageButton.parentElement;
                if (!taskElement) return;
                const task = taskManager.getTaskById(taskElement.dataset.taskId);
                if (task && taskModal) {
                    taskModal.open(task);
                }
                return;
            }

            const doneButton = event.target.closest('.done-button');
            if (doneButton && !doneButton.disabled) {
                const taskElement = doneButton.closest('.task-card') || doneButton.parentElement;
                if (!taskElement) return;
                const taskId = Number(taskElement.dataset.taskId);

                doneButton.disabled = true;
                try {
                    const updated = await taskManager.updateTask(taskId, 'HECHO');
                    if (updated) {
                        renderTasks();
                        showToast('Tarea marcada como hecha.', 'success');
                    }
                } catch (error) {
                    if (error && error.status === 401) {
                        handleUnauthorized();
                        return;
                    }
                    doneButton.disabled = false;
                    showToast((error && error.message) || 'No se pudo actualizar el estado.', 'error');
                }
                return;
            }

            const deleteButton = event.target.closest('.btn-delete');
            if (deleteButton && !deleteButton.disabled) {
                const taskElement = deleteButton.closest('.task-card') || deleteButton.parentElement;
                if (!taskElement) return;
                const taskId = Number(taskElement.dataset.taskId);

                deleteButton.disabled = true;
                try {
                    await taskManager.deleteTask(taskId);
                    renderTasks();
                    showToast('Tarea eliminada.', 'success');
                } catch (error) {
                    if (error && error.status === 401) {
                        handleUnauthorized();
                        return;
                    }
                    deleteButton.disabled = false;
                    showToast((error && error.message) || 'No se pudo eliminar la tarea.', 'error');
                }
            }
        });
    }

    if (filterStatusSelect) {
        filterStatusSelect.addEventListener('change', refreshTasks);
    }

    if (filterScopeSelect) {
        filterScopeSelect.addEventListener('change', renderTasks);
    }

    if (filterShowSubtasksCheckbox) {
        filterShowSubtasksCheckbox.addEventListener('change', renderTasks);
    }

    if (filterSearchInput) {
        filterSearchInput.addEventListener('input', () => {
            clearTimeout(searchDebounceTimer);
            searchDebounceTimer = setTimeout(refreshTasks, 300);
        });
    }

    if (clearFiltersBtn) {
        clearFiltersBtn.addEventListener('click', () => {
            if (filterSearchInput) filterSearchInput.value = '';
            if (filterStatusSelect) filterStatusSelect.value = '';
            if (filterScopeSelect) filterScopeSelect.value = 'all';
            if (filterShowSubtasksCheckbox) filterShowSubtasksCheckbox.checked = true;
            refreshTasks();
        });
    }

    [assigneeInput, modalEditAssigneeInput].forEach((input) => {
        if (input) {
            input.addEventListener('input', () => {
                clearTimeout(assigneeSearchTimer);
                assigneeSearchTimer = setTimeout(() => {
                    loadAssigneeSuggestions(input.value.trim());
                }, 250);
            });
        }
    });

    if (retryTasksBtn) {
        retryTasksBtn.addEventListener('click', refreshTasks);
    }

    if (typeof initAuth === 'function') {
        authController = initAuth({
            api: typeof window !== 'undefined' ? window.taskoraApi : undefined,
            onAuthenticated: (user) => {
                if (typeof window !== 'undefined') {
                    window.currentUser = user;
                }
                loadAssigneeSuggestions('');
                refreshTasks();
            },
            onLoggedOut: () => {
                if (typeof window !== 'undefined') {
                    window.currentUser = null;
                }
                taskManager.clear();
                renderTasks();
                clearBoardError();
                if (taskModal) taskModal.close();
            }
        });
    } else {
        refreshTasks();
    }
});
