function getStatusBadgeClass(status) {
    switch (status) {
        case 'POR HACER':
            return 'status-todo';
        case 'EN PROCESO':
            return 'status-in-progress';
        case 'REVISIÓN':
            return 'status-review';
        case 'HECHO':
            return 'status-done';
        default:
            return 'status-todo';
    }
}

function createDetailItem(label, value) {
    const item = document.createElement('div');
    item.className = 'task-detail-item';

    const labelSpan = document.createElement('span');
    labelSpan.className = 'detail-label';
    labelSpan.textContent = label;

    const valueSpan = document.createElement('span');
    valueSpan.className = 'detail-value';
    valueSpan.textContent = value || '';

    item.append(labelSpan, valueSpan);
    return item;
}

function createCardHeader(title, status) {
    const header = document.createElement('div');
    header.className = 'task-card-header';

    const titleEl = document.createElement('h3');
    titleEl.className = 'task-card-title';
    titleEl.textContent = title || '';

    const badge = document.createElement('span');
    badge.className = `task-badge ${getStatusBadgeClass(status)}`;
    badge.textContent = status || '';

    header.append(titleEl, badge);
    return header;
}

function createOwnershipRow(task, parentTitleMap = {}) {
    const row = document.createElement('div');
    row.className = 'task-card-ownership';

    const ownershipBadge = document.createElement('span');
    if (task.esPropietario === false) {
        ownershipBadge.className = 'ownership-badge ownership-shared';
        ownershipBadge.textContent = `Compartida por ${task.creadorNombre || 'otro usuario'}`;
    } else {
        ownershipBadge.className = 'ownership-badge ownership-owner';
        ownershipBadge.textContent = 'Propia';
    }
    row.appendChild(ownershipBadge);

    if (task.tareaPadreId) {
        const parentName = parentTitleMap && parentTitleMap[task.tareaPadreId];
        const parentBadge = document.createElement('span');
        parentBadge.className = 'parent-ref-badge';
        parentBadge.textContent = parentName
            ? `Subtarea de: ${parentName}`
            : `Subtarea #${task.tareaPadreId}`;
        row.appendChild(parentBadge);
    }

    return row;
}

function createCardDetails(assignee, dueDate) {
    const details = document.createElement('div');
    details.className = 'task-card-details';

    details.append(
        createDetailItem('Asignado a:', assignee),
        createDetailItem('Fecha de Entrega:', dueDate)
    );
    return details;
}

function createCardMeta(task) {
    const meta = document.createElement('div');
    meta.className = 'task-card-meta';

    const items = [
        { tab: 'subtasks', label: `Subtareas: ${task.subtareasCount ?? 0}` },
        { tab: 'collaborators', label: `Equipo: ${task.colaboradoresCount ?? 0}` },
        { tab: 'phases', label: `Fases: ${task.fasesCount ?? 0}` }
    ];

    items.forEach((item) => {
        const pill = document.createElement('button');
        pill.type = 'button';
        pill.className = 'meta-pill meta-pill-btn';
        pill.setAttribute('data-task-id', task.id);
        pill.setAttribute('data-modal-tab', item.tab);
        pill.textContent = item.label;
        meta.appendChild(pill);
    });

    return meta;
}

function createCardActions(taskId, isDone, isOwner = true) {
    const actions = document.createElement('div');
    actions.className = 'task-card-actions';

    const manageButton = document.createElement('button');
    manageButton.type = 'button';
    manageButton.className = 'btn btn-manage';
    manageButton.setAttribute('data-task-id', taskId);
    manageButton.textContent = 'Gestionar';

    const doneButton = document.createElement('button');
    doneButton.type = 'button';
    doneButton.className = 'btn btn-done done-button';
    doneButton.setAttribute('data-task-id', taskId);

    if (isDone) {
        doneButton.disabled = true;
        doneButton.textContent = 'Completada';
    } else {
        doneButton.textContent = 'Marcar como hecha';
    }

    const deleteButton = document.createElement('button');
    deleteButton.type = 'button';
    deleteButton.className = 'btn btn-delete';
    deleteButton.setAttribute('data-task-id', taskId);
    deleteButton.textContent = 'Eliminar';

    // El backend restringe DELETE a propietarios; se refleja en UI para evitar 403 innecesarios
    if (isOwner === false) {
        deleteButton.disabled = true;
        deleteButton.title = 'Solo el propietario puede eliminar esta tarea';
    }

    actions.append(manageButton, doneButton, deleteButton);
    return actions;
}

function createTaskCard(task, options = {}) {
    const card = document.createElement('article');
    card.className = 'task-card';
    card.setAttribute('data-task-id', task.id);

    const isDone = task.estado === 'HECHO';
    const isOwner = task.esPropietario !== false;

    const header = createCardHeader(task.nombre, task.estado);
    const ownershipRow = createOwnershipRow(task, options.parentTitleMap || {});

    const description = document.createElement('p');
    description.className = 'task-card-description';
    description.textContent = task.descripcion || '';

    const meta = createCardMeta(task);
    const details = createCardDetails(task.asignadoA, task.fechaDeEntrega);
    const actions = createCardActions(task.id, isDone, isOwner);

    card.append(header, ownershipRow, description, meta, details, actions);
    return card;
}

if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        createTaskCard,
        getStatusBadgeClass,
        createDetailItem,
        createCardHeader,
        createOwnershipRow,
        createCardDetails,
        createCardMeta,
        createCardActions
    };
}
if (typeof window !== 'undefined') {
    window.createTaskCard = createTaskCard;
    window.getStatusBadgeClass = getStatusBadgeClass;
    window.createDetailItem = createDetailItem;
    window.createCardHeader = createCardHeader;
    window.createOwnershipRow = createOwnershipRow;
    window.createCardDetails = createCardDetails;
    window.createCardMeta = createCardMeta;
    window.createCardActions = createCardActions;
}
