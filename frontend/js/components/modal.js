// Límites de dominio sincronizados con TareaService en el backend
const MAX_USUARIOS_POR_TAREA = 10;
const MAX_FASES_POR_TAREA = 25;
const VALID_TASK_STATES = ['POR HACER', 'EN PROCESO', 'REVISIÓN', 'HECHO'];

function getCurrentDateString() {
    if (typeof getTodayString === 'function') {
        return getTodayString();
    }
    const today = new Date();
    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, '0');
    const day = String(today.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

function validateSubtaskForm(values = {}) {
    const errors = {};
    const nombre = (values.nombre || '').trim();
    const descripcion = (values.descripcion || '').trim();
    const asignadoA = (values.asignadoA || '').trim();
    const fechaDeEntrega = (values.fechaDeEntrega || '').trim();
    const estado = (values.estado || '').trim();

    if (!nombre) {
        errors.nombre = 'El nombre no puede estar en blanco.';
    } else if (nombre.length <= 8 || nombre.length > 150) {
        errors.nombre = 'El nombre debe tener entre 9 y 150 caracteres.';
    }

    if (!descripcion) {
        errors.descripcion = 'La descripción no puede estar en blanco.';
    } else if (descripcion.length <= 15) {
        errors.descripcion = 'La descripción debe tener más de 15 caracteres.';
    }

    if (!asignadoA) {
        errors.asignadoA = 'El asignado a no puede estar en blanco.';
    } else if (asignadoA.length <= 8 || asignadoA.length > 100) {
        errors.asignadoA = 'El asignado a debe tener entre 9 y 100 caracteres.';
    }

    if (!fechaDeEntrega) {
        errors.fechaDeEntrega = 'Debes seleccionar una fecha de entrega.';
    } else if (fechaDeEntrega < getCurrentDateString()) {
        errors.fechaDeEntrega = 'La fecha de entrega no puede ser anterior a hoy.';
    }

    if (!estado || !VALID_TASK_STATES.includes(estado)) {
        errors.estado = 'Debes seleccionar un estado válido.';
    }

    return {
        isValid: Object.keys(errors).length === 0,
        errors
    };
}

function getCollaboratorTabState(collaborators = [], isOwner = true) {
    const count = Array.isArray(collaborators) ? collaborators.length : 0;
    const isFull = count >= MAX_USUARIOS_POR_TAREA;
    const canManage = isOwner !== false;
    return {
        count,
        max: MAX_USUARIOS_POR_TAREA,
        isFull,
        canManage,
        canAdd: canManage && !isFull
    };
}

function validatePhaseForm(values = {}) {
    const errors = {};
    const nombre = (values.nombre || '').trim();
    const estado = (values.estado || '').trim();
    const rawNumber = values.numeroFase;

    if (rawNumber !== null && rawNumber !== undefined && String(rawNumber).trim() !== '') {
        const num = Number(rawNumber);
        if (!Number.isInteger(num) || num < 1 || num > MAX_FASES_POR_TAREA) {
            errors.numeroFase = `El número de fase debe estar entre 1 y ${MAX_FASES_POR_TAREA}.`;
        }
    }

    if (!nombre) {
        errors.nombre = 'El nombre de la fase es obligatorio.';
    } else if (nombre.length > 150) {
        errors.nombre = 'El nombre de la fase no puede superar los 150 caracteres.';
    }

    if (!estado || !VALID_TASK_STATES.includes(estado)) {
        errors.estado = 'Debes seleccionar un estado válido.';
    }

    return {
        isValid: Object.keys(errors).length === 0,
        errors
    };
}

function getPhaseTabState(phases = []) {
    const count = Array.isArray(phases) ? phases.length : 0;
    return {
        count,
        max: MAX_FASES_POR_TAREA,
        isFull: count >= MAX_FASES_POR_TAREA
    };
}

function getPhaseProgressSummary(asignados = []) {
    const list = Array.isArray(asignados) ? asignados : [];
    const total = list.length;
    const completed = list.filter((a) => Boolean(a && a.completadoPorUsuario)).length;
    const label = total === 0 ? 'Sin asignados' : `${completed}/${total} completados`;
    return { total, completed, label };
}

function initTaskModal({ api, taskManager, onTaskChanged, onNotify, onUnauthorized } = {}) {
    const client = api || (typeof window !== 'undefined' ? window.taskoraApi : null);
    if (typeof document === 'undefined' || !client) {
        return null;
    }

    const modalOverlay = document.getElementById('task-modal');
    if (!modalOverlay) return null;

    const modalTitle = document.getElementById('modal-task-title');
    const closeBtn = document.getElementById('btn-close-modal');
    const modalAlert = document.getElementById('modal-alert');

    const tabs = {
        edit: document.getElementById('modal-tab-edit'),
        subtasks: document.getElementById('modal-tab-subtasks'),
        collaborators: document.getElementById('modal-tab-collaborators'),
        phases: document.getElementById('modal-tab-phases')
    };

    const panels = {
        edit: document.getElementById('modal-panel-edit'),
        subtasks: document.getElementById('modal-panel-subtasks'),
        collaborators: document.getElementById('modal-panel-collaborators'),
        phases: document.getElementById('modal-panel-phases')
    };

    const editForm = document.getElementById('modal-edit-form');
    const editFields = {
        nombre: 'modal-edit-name',
        descripcion: 'modal-edit-description',
        asignadoA: 'modal-edit-assignee',
        fechaDeEntrega: 'modal-edit-due-date',
        estado: 'modal-edit-status'
    };

    const subtasksList = document.getElementById('modal-subtasks-list');
    const subtaskForm = document.getElementById('modal-subtask-form');
    const subtaskFields = {
        nombre: 'subtask-name',
        descripcion: 'subtask-description',
        asignadoA: 'subtask-assignee',
        fechaDeEntrega: 'subtask-due-date',
        estado: 'subtask-status'
    };
    const collaboratorsList = document.getElementById('modal-collaborators-list');
    const collaboratorsQuotaBar = document.getElementById('collaborators-quota-bar');
    const collaboratorsReadonlyNotice = document.getElementById('collaborators-readonly-notice');
    const collaboratorForm = document.getElementById('modal-collaborator-form');
    const collaboratorEmailInput = document.getElementById('collaborator-email');
    const collaboratorAddBtn = document.getElementById('btn-collaborator-add');
    const collaboratorSuggestions = document.getElementById('collaborator-suggestions');
    const phasesList = document.getElementById('modal-phases-list');
    const phasesQuotaBar = document.getElementById('phases-quota-bar');
    const phaseForm = document.getElementById('modal-phase-form');
    const phaseFormTitle = document.getElementById('phase-form-title');
    const phaseAddBtn = document.getElementById('btn-phase-add');
    const phaseCancelBtn = document.getElementById('btn-phase-cancel');
    const phaseFields = {
        numeroFase: 'phase-number',
        nombre: 'phase-name',
        descripcion: 'phase-description',
        fechaDeEntrega: 'phase-due-date',
        estado: 'phase-status'
    };

    let currentTask = null;
    let currentCollaborators = [];
    let currentPhases = [];
    let editingPhaseId = null;
    let activeTab = 'edit';
    let userSearchTimer = null;

    function showModalAlert(message) {
        if (!modalAlert) return;
        modalAlert.textContent = message || '';
        modalAlert.classList.toggle('hidden', !message);
    }

    function setFieldError(inputId, message) {
        const input = document.getElementById(inputId);
        const errEl = document.getElementById(`error-${inputId}`);
        if (message) {
            if (input) input.classList.add('input-error');
            if (errEl) errEl.textContent = message;
        } else {
            if (input) input.classList.remove('input-error');
            if (errEl) errEl.textContent = '';
        }
    }

    function clearEditErrors() {
        Object.values(editFields).forEach((id) => setFieldError(id, undefined));
    }

    function clearSubtaskErrors() {
        Object.values(subtaskFields).forEach((id) => setFieldError(id, undefined));
    }

    function clearPhaseErrors() {
        Object.values(phaseFields).forEach((id) => setFieldError(id, undefined));
    }

    function renderPhasesQuota(state) {
        if (!phasesQuotaBar) return;
        phasesQuotaBar.replaceChildren();

        const label = document.createElement('span');
        label.textContent = `Fases de la tarea (máximo ${state.max})`;

        const pill = document.createElement('span');
        pill.className = state.isFull ? 'quota-pill quota-full' : 'quota-pill';
        pill.textContent = state.isFull
            ? `${state.count} / ${state.max} (Límite alcanzado)`
            : `${state.count} / ${state.max} fases`;

        phasesQuotaBar.append(label, pill);
    }

    function syncPhaseFormControls(state) {
        const disabled = state.isFull && editingPhaseId === null;
        if (phaseAddBtn) {
            phaseAddBtn.disabled = disabled;
            if (editingPhaseId === null) {
                phaseAddBtn.textContent = disabled ? 'Límite de 25 fases alcanzado' : 'Agregar fase';
            }
        }
    }

    function resetPhaseForm() {
        editingPhaseId = null;
        if (phaseForm) phaseForm.reset();
        if (phaseFormTitle) phaseFormTitle.textContent = 'Nueva fase';
        if (phaseAddBtn) phaseAddBtn.textContent = 'Agregar fase';
        if (phaseCancelBtn) phaseCancelBtn.classList.add('hidden');
        clearPhaseErrors();
        syncPhaseFormControls(getPhaseTabState(currentPhases));
    }

    function startPhaseEdit(phase) {
        if (!phase) return;
        editingPhaseId = phase.id;
        clearPhaseErrors();
        showModalAlert('');

        const setVal = (id, val) => {
            const el = document.getElementById(id);
            if (el) el.value = val ?? '';
        };
        setVal('phase-number', phase.numeroFase);
        setVal('phase-name', phase.nombre);
        setVal('phase-description', phase.descripcion || '');
        setVal('phase-due-date', phase.fechaDeEntrega || '');
        setVal('phase-status', phase.estado || 'POR HACER');

        if (phaseFormTitle) phaseFormTitle.textContent = `Editando fase #${phase.numeroFase}`;
        if (phaseAddBtn) {
            phaseAddBtn.disabled = false;
            phaseAddBtn.textContent = 'Guardar fase';
        }
        if (phaseCancelBtn) phaseCancelBtn.classList.remove('hidden');
        if (phaseForm && typeof phaseForm.scrollIntoView === 'function') {
            phaseForm.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        }
    }

    function handleApiError(error, fieldMap = null) {
        if (error && error.status === 401) {
            close();
            if (typeof onUnauthorized === 'function') onUnauthorized();
            return;
        }
        if (fieldMap && error && error.fieldErrors) {
            Object.entries(fieldMap).forEach(([key, inputId]) => {
                setFieldError(inputId, error.fieldErrors[key]);
            });
        }
        showModalAlert((error && error.message) || 'Ocurrió un error al procesar la solicitud.');
    }

    function notifySuccess(message) {
        if (typeof onNotify === 'function') onNotify(message, 'success');
    }

    function populateEditForm(task) {
        if (!task) return;
        if (modalTitle) modalTitle.textContent = `Gestionar: ${task.nombre}`;
        const setVal = (id, val) => {
            const el = document.getElementById(id);
            if (el) el.value = val || '';
        };
        setVal('modal-edit-name', task.nombre);
        setVal('modal-edit-description', task.descripcion);
        setVal('modal-edit-assignee', task.asignadoA);
        setVal('modal-edit-due-date', task.fechaDeEntrega);
        setVal('modal-edit-status', task.estado);
        clearEditErrors();
    }

    async function switchTab(tabName) {
        activeTab = tabName;
        showModalAlert('');

        Object.entries(tabs).forEach(([name, btn]) => {
            if (btn) {
                const isActive = name === tabName;
                btn.classList.toggle('active', isActive);
                btn.setAttribute('aria-selected', String(isActive));
            }
        });

        Object.entries(panels).forEach(([name, panel]) => {
            if (panel) {
                panel.classList.toggle('hidden', name !== tabName);
            }
        });

        if (!currentTask) return;
        if (tabName === 'subtasks') await loadSubtasks();
        if (tabName === 'collaborators') await loadCollaborators();
        if (tabName === 'phases') await loadPhases();
    }

    async function loadSubtasks() {
        if (!subtasksList || !currentTask) return;
        subtasksList.replaceChildren();
        try {
            const subtasks = await client.getSubtasks(currentTask.id);
            if (!subtasks || subtasks.length === 0) {
                const empty = document.createElement('p');
                empty.className = 'modal-empty';
                empty.textContent = 'Esta tarea no tiene subtareas aún.';
                subtasksList.appendChild(empty);
                return;
            }

            subtasks.forEach((sub) => {
                const card = document.createElement('div');
                card.className = 'modal-item-card';

                const row = document.createElement('div');
                row.className = 'modal-item-row';

                const info = document.createElement('div');
                const title = document.createElement('div');
                title.className = 'modal-item-title';
                title.textContent = sub.nombre;

                const meta = document.createElement('div');
                meta.className = 'modal-item-sub';
                meta.textContent = `${sub.asignadoA} · Entrega: ${sub.fechaDeEntrega} · Estado: ${sub.estado}`;
                info.append(title, meta);

                const actions = document.createElement('div');
                actions.className = 'modal-item-actions';

                const openBtn = document.createElement('button');
                openBtn.type = 'button';
                openBtn.className = 'btn btn-secondary btn-xs';
                openBtn.textContent = 'Abrir';
                openBtn.addEventListener('click', () => {
                    open(sub, 'edit');
                });
                actions.appendChild(openBtn);

                if (sub.estado !== 'HECHO') {
                    const doneBtn = document.createElement('button');
                    doneBtn.type = 'button';
                    doneBtn.className = 'btn btn-done btn-xs';
                    doneBtn.textContent = 'Completar';
                    doneBtn.addEventListener('click', async () => {
                        doneBtn.disabled = true;
                        try {
                            await client.updateTaskStatus(sub.id, 'HECHO');
                            notifySuccess('Subtarea completada.');
                            await loadSubtasks();
                            if (typeof onTaskChanged === 'function') await onTaskChanged();
                        } catch (err) {
                            handleApiError(err);
                            doneBtn.disabled = false;
                        }
                    });
                    actions.appendChild(doneBtn);
                }

                if (sub.esPropietario) {
                    const delBtn = document.createElement('button');
                    delBtn.type = 'button';
                    delBtn.className = 'btn btn-delete btn-xs';
                    delBtn.textContent = 'Eliminar';
                    delBtn.addEventListener('click', async () => {
                        delBtn.disabled = true;
                        try {
                            await client.deleteTask(sub.id);
                            notifySuccess('Subtarea eliminada.');
                            await loadSubtasks();
                            if (typeof onTaskChanged === 'function') await onTaskChanged();
                        } catch (err) {
                            handleApiError(err);
                            delBtn.disabled = false;
                        }
                    });
                    actions.appendChild(delBtn);
                }

                row.append(info, actions);
                card.appendChild(row);
                subtasksList.appendChild(card);
            });
        } catch (err) {
            handleApiError(err);
        }
    }

    function renderCollaboratorsQuota(state) {
        if (!collaboratorsQuotaBar) return;
        collaboratorsQuotaBar.replaceChildren();

        const label = document.createElement('span');
        label.textContent = `Equipo de la tarea (máximo ${state.max})`;

        const pill = document.createElement('span');
        pill.className = state.isFull ? 'quota-pill quota-full' : 'quota-pill';
        pill.textContent = state.isFull
            ? `${state.count} / ${state.max} (Límite alcanzado)`
            : `${state.count} / ${state.max} colaboradores`;

        collaboratorsQuotaBar.append(label, pill);
    }

    async function loadCollaboratorSuggestions(query = '') {
        if (!collaboratorSuggestions) return;
        try {
            const users = await client.searchUsers(query);
            collaboratorSuggestions.replaceChildren();
            (users || []).forEach((user) => {
                const opt = document.createElement('option');
                opt.value = user.email;
                opt.label = `${user.nombre} — ${user.email}`;
                opt.textContent = `${user.nombre} — ${user.email}`;
                collaboratorSuggestions.appendChild(opt);
            });
        } catch (ignored) {
            // Sugerencias opcionales
        }
    }

    async function loadCollaborators() {
        if (!collaboratorsList || !currentTask) return;
        collaboratorsList.replaceChildren();
        try {
            const collaborators = await client.getCollaborators(currentTask.id);
            currentCollaborators = Array.isArray(collaborators) ? collaborators : [];

            const state = getCollaboratorTabState(
                currentCollaborators,
                currentTask.esPropietario !== false
            );
            renderCollaboratorsQuota(state);

            if (collaboratorsReadonlyNotice) {
                collaboratorsReadonlyNotice.classList.toggle('hidden', state.canManage);
            }
            if (collaboratorForm) {
                collaboratorForm.classList.toggle('hidden', !state.canManage);
            }
            if (collaboratorEmailInput) {
                collaboratorEmailInput.disabled = !state.canAdd;
                collaboratorEmailInput.placeholder = state.isFull
                    ? 'Límite de 10 colaboradores alcanzado'
                    : 'colaborador@correo.com';
            }
            if (collaboratorAddBtn) {
                collaboratorAddBtn.disabled = !state.canAdd;
            }
            if (state.canAdd) {
                loadCollaboratorSuggestions('');
            }

            if (currentCollaborators.length === 0) {
                const empty = document.createElement('p');
                empty.className = 'modal-empty';
                empty.textContent = 'No hay colaboradores registrados.';
                collaboratorsList.appendChild(empty);
                return;
            }

            currentCollaborators.forEach((collab) => {
                const card = document.createElement('div');
                card.className = 'modal-item-card';

                const row = document.createElement('div');
                row.className = 'modal-item-row';

                const info = document.createElement('div');
                const title = document.createElement('div');
                title.className = 'modal-item-title';
                title.textContent = collab.nombre;
                const sub = document.createElement('div');
                sub.className = 'modal-item-sub';
                sub.textContent = `${collab.email} · Rol: ${collab.rol}`;
                info.append(title, sub);

                const actions = document.createElement('div');
                actions.className = 'modal-item-actions';

                if (currentTask.esPropietario && collab.rol !== 'PROPIETARIO') {
                    const removeBtn = document.createElement('button');
                    removeBtn.type = 'button';
                    removeBtn.className = 'btn btn-delete btn-xs';
                    removeBtn.textContent = 'Quitar';
                    removeBtn.addEventListener('click', async () => {
                        removeBtn.disabled = true;
                        try {
                            await client.removeCollaborator(currentTask.id, collab.usuarioId);
                            notifySuccess('Colaborador removido.');
                            await loadCollaborators();
                            if (typeof onTaskChanged === 'function') await onTaskChanged();
                        } catch (err) {
                            handleApiError(err);
                            removeBtn.disabled = false;
                        }
                    });
                    actions.appendChild(removeBtn);
                }

                row.append(info, actions);
                card.appendChild(row);
                collaboratorsList.appendChild(card);
            });
        } catch (err) {
            handleApiError(err);
        }
    }

    async function loadPhases() {
        if (!phasesList || !currentTask) return;
        phasesList.replaceChildren();
        try {
            const [phases, collaborators] = await Promise.all([
                client.getPhases(currentTask.id),
                client.getCollaborators(currentTask.id)
            ]);
            currentPhases = Array.isArray(phases) ? phases : [];
            currentCollaborators = Array.isArray(collaborators) ? collaborators : [];

            const phaseState = getPhaseTabState(currentPhases);
            renderPhasesQuota(phaseState);
            syncPhaseFormControls(phaseState);

            if (currentPhases.length === 0) {
                const empty = document.createElement('p');
                empty.className = 'modal-empty';
                empty.textContent = 'Esta tarea no tiene fases definidas.';
                phasesList.appendChild(empty);
                return;
            }

            const currentUserId = (typeof window !== 'undefined' && window.currentUser)
                ? window.currentUser.id
                : null;

            currentPhases.forEach((phase) => {
                const card = document.createElement('div');
                card.className = 'modal-item-card';

                const row = document.createElement('div');
                row.className = 'modal-item-row';

                const info = document.createElement('div');
                const title = document.createElement('div');
                title.className = 'modal-item-title';
                title.textContent = `Fase ${phase.numeroFase}: ${phase.nombre}`;

                const progress = getPhaseProgressSummary(phase.asignados);
                const progressPill = document.createElement('span');
                progressPill.className = 'phase-progress-pill';
                progressPill.textContent = progress.label;
                title.appendChild(progressPill);

                const sub = document.createElement('div');
                sub.className = 'modal-item-sub';
                const dueLabel = phase.fechaDeEntrega ? `Entrega: ${phase.fechaDeEntrega}` : 'Sin fecha límite';
                sub.textContent = `${dueLabel}${phase.descripcion ? ` · ${phase.descripcion}` : ''}`;
                info.append(title, sub);

                const actions = document.createElement('div');
                actions.className = 'modal-item-actions';

                const editPhaseBtn = document.createElement('button');
                editPhaseBtn.type = 'button';
                editPhaseBtn.className = 'btn btn-secondary btn-xs';
                editPhaseBtn.textContent = 'Editar';
                editPhaseBtn.addEventListener('click', () => startPhaseEdit(phase));

                const statusSelect = document.createElement('select');
                ['POR HACER', 'EN PROCESO', 'REVISIÓN', 'HECHO'].forEach((estadoOpt) => {
                    const opt = document.createElement('option');
                    opt.value = estadoOpt;
                    opt.textContent = estadoOpt;
                    opt.selected = phase.estado === estadoOpt;
                    statusSelect.appendChild(opt);
                });
                statusSelect.addEventListener('change', async () => {
                    statusSelect.disabled = true;
                    try {
                        await client.updatePhase(currentTask.id, phase.id, {
                            numeroFase: phase.numeroFase,
                            nombre: phase.nombre,
                            descripcion: phase.descripcion || '',
                            estado: statusSelect.value,
                            fechaDeEntrega: phase.fechaDeEntrega || null
                        });
                        notifySuccess('Estado de fase actualizado.');
                    } catch (err) {
                        handleApiError(err);
                        statusSelect.value = phase.estado;
                    } finally {
                        statusSelect.disabled = false;
                    }
                });

                const delBtn = document.createElement('button');
                delBtn.type = 'button';
                delBtn.className = 'btn btn-delete btn-xs';
                delBtn.textContent = 'Eliminar';
                delBtn.addEventListener('click', async () => {
                    delBtn.disabled = true;
                    try {
                        await client.deletePhase(currentTask.id, phase.id);
                        notifySuccess('Fase eliminada.');
                        await loadPhases();
                        if (typeof onTaskChanged === 'function') await onTaskChanged();
                    } catch (err) {
                        handleApiError(err);
                        delBtn.disabled = false;
                    }
                });

                actions.append(editPhaseBtn, statusSelect, delBtn);
                row.append(info, actions);
                card.appendChild(row);

                // Asignados de la fase
                const assigneesBox = document.createElement('div');
                assigneesBox.className = 'phase-assignees';

                const assignedIds = new Set();
                (phase.asignados || []).forEach((assignee) => {
                    assignedIds.add(assignee.usuarioId);
                    const isSelf = currentUserId !== null && assignee.usuarioId === currentUserId;
                    const chip = document.createElement('label');
                    chip.className = isSelf ? 'assignee-chip assignee-self' : 'assignee-chip';

                    const checkbox = document.createElement('input');
                    checkbox.type = 'checkbox';
                    checkbox.checked = Boolean(assignee.completadoPorUsuario);
                    checkbox.addEventListener('change', async () => {
                        checkbox.disabled = true;
                        try {
                            await client.updatePhaseAssignment(
                                currentTask.id,
                                phase.id,
                                assignee.usuarioId,
                                checkbox.checked
                            );
                            notifySuccess('Avance de fase actualizado.');
                            await loadPhases();
                        } catch (err) {
                            handleApiError(err);
                            checkbox.checked = !checkbox.checked;
                        } finally {
                            checkbox.disabled = false;
                        }
                    });

                    const nameSpan = document.createElement('span');
                    nameSpan.textContent = isSelf ? `${assignee.nombre} (Tú)` : assignee.nombre;

                    const removeAssigneeBtn = document.createElement('button');
                    removeAssigneeBtn.type = 'button';
                    removeAssigneeBtn.title = 'Quitar asignado';
                    removeAssigneeBtn.textContent = '×';
                    removeAssigneeBtn.addEventListener('click', async () => {
                        removeAssigneeBtn.disabled = true;
                        try {
                            await client.removeUserFromPhase(currentTask.id, phase.id, assignee.usuarioId);
                            await loadPhases();
                        } catch (err) {
                            handleApiError(err);
                            removeAssigneeBtn.disabled = false;
                        }
                    });

                    chip.append(checkbox, nameSpan, removeAssigneeBtn);
                    assigneesBox.appendChild(chip);
                });

                const availableCollaborators = currentCollaborators.filter((c) => !assignedIds.has(c.usuarioId));
                if (availableCollaborators.length > 0) {
                    const assignSelect = document.createElement('select');
                    const placeholder = document.createElement('option');
                    placeholder.value = '';
                    placeholder.textContent = 'Asignar colaborador...';
                    assignSelect.appendChild(placeholder);
                    availableCollaborators.forEach((c) => {
                        const opt = document.createElement('option');
                        opt.value = String(c.usuarioId);
                        opt.textContent = c.nombre;
                        assignSelect.appendChild(opt);
                    });

                    const assignBtn = document.createElement('button');
                    assignBtn.type = 'button';
                    assignBtn.className = 'btn btn-secondary btn-xs';
                    assignBtn.textContent = 'Asignar';
                    assignBtn.addEventListener('click', async () => {
                        if (!assignSelect.value) return;
                        assignBtn.disabled = true;
                        try {
                            await client.assignUserToPhase(
                                currentTask.id,
                                phase.id,
                                Number(assignSelect.value)
                            );
                            notifySuccess('Colaborador asignado a la fase.');
                            await loadPhases();
                        } catch (err) {
                            handleApiError(err);
                            assignBtn.disabled = false;
                        }
                    });

                    assigneesBox.append(assignSelect, assignBtn);
                }

                card.appendChild(assigneesBox);
                phasesList.appendChild(card);
            });
        } catch (err) {
            handleApiError(err);
        }
    }

    function open(task, initialTab = 'edit') {
        if (!task) return;
        currentTask = task;
        populateEditForm(task);
        modalOverlay.classList.remove('hidden');
        switchTab(initialTab);
    }

    function close() {
        modalOverlay.classList.add('hidden');
        showModalAlert('');
        currentTask = null;
    }

    Object.entries(tabs).forEach(([name, btn]) => {
        if (btn) {
            btn.addEventListener('click', () => switchTab(name));
        }
    });

    if (closeBtn) {
        closeBtn.addEventListener('click', close);
    }

    modalOverlay.addEventListener('click', (event) => {
        if (event.target === modalOverlay) close();
    });

    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && !modalOverlay.classList.contains('hidden')) {
            close();
        }
    });

    if (editForm) {
        Object.values(editFields).forEach((id) => {
            const el = document.getElementById(id);
            if (el) {
                el.addEventListener('input', () => setFieldError(id, undefined));
                el.addEventListener('change', () => setFieldError(id, undefined));
            }
        });

        editForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            if (!currentTask) return;
            showModalAlert('');
            clearEditErrors();

            const payload = {
                nombre: (document.getElementById('modal-edit-name')?.value || '').trim(),
                descripcion: (document.getElementById('modal-edit-description')?.value || '').trim(),
                asignadoA: (document.getElementById('modal-edit-assignee')?.value || '').trim(),
                fechaDeEntrega: document.getElementById('modal-edit-due-date')?.value || '',
                estado: document.getElementById('modal-edit-status')?.value || '',
                tareaPadreId: currentTask.tareaPadreId || null
            };

            const saveBtn = document.getElementById('btn-modal-edit-save');
            if (saveBtn) saveBtn.disabled = true;

            try {
                const updated = await taskManager.editTask(currentTask.id, payload);
                currentTask = updated;
                populateEditForm(updated);
                notifySuccess('Tarea actualizada correctamente.');
                if (typeof onTaskChanged === 'function') await onTaskChanged();
            } catch (err) {
                handleApiError(err, editFields);
            } finally {
                if (saveBtn) saveBtn.disabled = false;
            }
        });
    }

    if (subtaskForm) {
        Object.values(subtaskFields).forEach((id) => {
            const el = document.getElementById(id);
            if (el) {
                el.addEventListener('input', () => setFieldError(id, undefined));
                el.addEventListener('change', () => setFieldError(id, undefined));
            }
        });

        subtaskForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            if (!currentTask) return;
            showModalAlert('');
            clearSubtaskErrors();

            const payload = {
                nombre: (document.getElementById('subtask-name')?.value || '').trim(),
                descripcion: (document.getElementById('subtask-description')?.value || '').trim(),
                asignadoA: (document.getElementById('subtask-assignee')?.value || '').trim(),
                fechaDeEntrega: document.getElementById('subtask-due-date')?.value || '',
                estado: document.getElementById('subtask-status')?.value || 'POR HACER',
                tareaPadreId: currentTask.id
            };

            const validation = validateSubtaskForm(payload);
            Object.entries(subtaskFields).forEach(([key, inputId]) => {
                setFieldError(inputId, validation.errors[key]);
            });
            if (!validation.isValid) {
                return;
            }

            const addBtn = document.getElementById('btn-subtask-add');
            if (addBtn) addBtn.disabled = true;

            try {
                await client.createTask(payload);
                subtaskForm.reset();
                clearSubtaskErrors();
                notifySuccess('Subtarea creada.');
                await loadSubtasks();
                if (typeof onTaskChanged === 'function') await onTaskChanged();
            } catch (err) {
                handleApiError(err, subtaskFields);
            } finally {
                if (addBtn) addBtn.disabled = false;
            }
        });
    }

    if (collaboratorEmailInput && collaboratorSuggestions) {
        collaboratorEmailInput.addEventListener('input', () => {
            clearTimeout(userSearchTimer);
            const query = collaboratorEmailInput.value.trim();
            userSearchTimer = setTimeout(() => {
                loadCollaboratorSuggestions(query);
            }, 250);
        });
    }

    if (collaboratorForm) {
        collaboratorForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            if (!currentTask) return;
            showModalAlert('');

            const state = getCollaboratorTabState(
                currentCollaborators,
                currentTask.esPropietario !== false
            );
            if (!state.canManage) {
                showModalAlert('Solo el propietario de la tarea puede agregar colaboradores.');
                return;
            }
            if (state.isFull) {
                showModalAlert(`Una tarea no puede tener más de ${MAX_USUARIOS_POR_TAREA} usuarios asignados.`);
                return;
            }

            const email = (collaboratorEmailInput?.value || '').trim();
            if (!email) {
                showModalAlert('Ingresa el correo electrónico del colaborador.');
                return;
            }

            if (collaboratorAddBtn) collaboratorAddBtn.disabled = true;

            try {
                await client.addCollaborator(currentTask.id, { email });
                collaboratorForm.reset();
                notifySuccess('Colaborador agregado.');
                await loadCollaborators();
                if (typeof onTaskChanged === 'function') await onTaskChanged();
            } catch (err) {
                handleApiError(err);
            } finally {
                await loadCollaborators();
            }
        });
    }

    if (phaseCancelBtn) {
        phaseCancelBtn.addEventListener('click', resetPhaseForm);
    }

    if (phaseForm) {
        Object.values(phaseFields).forEach((id) => {
            const el = document.getElementById(id);
            if (el) {
                el.addEventListener('input', () => setFieldError(id, undefined));
                el.addEventListener('change', () => setFieldError(id, undefined));
            }
        });

        phaseForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            if (!currentTask) return;
            showModalAlert('');
            clearPhaseErrors();

            const rawNumber = document.getElementById('phase-number')?.value;
            const payload = {
                numeroFase: rawNumber ? Number(rawNumber) : null,
                nombre: (document.getElementById('phase-name')?.value || '').trim(),
                descripcion: (document.getElementById('phase-description')?.value || '').trim(),
                fechaDeEntrega: document.getElementById('phase-due-date')?.value || null,
                estado: document.getElementById('phase-status')?.value || 'POR HACER'
            };

            const validation = validatePhaseForm(payload);
            Object.entries(phaseFields).forEach(([key, inputId]) => {
                setFieldError(inputId, validation.errors[key]);
            });
            if (!validation.isValid) return;

            if (editingPhaseId === null && getPhaseTabState(currentPhases).isFull) {
                showModalAlert(`Una tarea no puede tener más de ${MAX_FASES_POR_TAREA} fases.`);
                return;
            }

            if (phaseAddBtn) phaseAddBtn.disabled = true;

            try {
                if (editingPhaseId !== null) {
                    // Reutiliza #modal-phase-form para guardar cambios vía PUT cuando hay fase en edición
                    await client.updatePhase(currentTask.id, editingPhaseId, payload);
                    notifySuccess('Fase actualizada.');
                } else {
                    await client.createPhase(currentTask.id, payload);
                    notifySuccess('Fase agregada.');
                }
                resetPhaseForm();
                await loadPhases();
                if (typeof onTaskChanged === 'function') await onTaskChanged();
            } catch (err) {
                if (err && err.status === 409) {
                    setFieldError('phase-number', err.message);
                }
                handleApiError(err, phaseFields);
            } finally {
                syncPhaseFormControls(getPhaseTabState(currentPhases));
            }
        });
    }

    return {
        open,
        close,
        switchTab
    };
}

if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        initTaskModal,
        validateSubtaskForm,
        getCollaboratorTabState,
        MAX_USUARIOS_POR_TAREA,
        validatePhaseForm,
        getPhaseTabState,
        getPhaseProgressSummary,
        MAX_FASES_POR_TAREA
    };
}
if (typeof window !== 'undefined') {
    window.initTaskModal = initTaskModal;
    window.validateSubtaskForm = validateSubtaskForm;
    window.getCollaboratorTabState = getCollaboratorTabState;
    window.MAX_USUARIOS_POR_TAREA = MAX_USUARIOS_POR_TAREA;
    window.validatePhaseForm = validatePhaseForm;
    window.getPhaseTabState = getPhaseTabState;
    window.getPhaseProgressSummary = getPhaseProgressSummary;
    window.MAX_FASES_POR_TAREA = MAX_FASES_POR_TAREA;
}
