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

    const pills = [
        `Subtareas: ${task.subtareasCount ?? 0}`,
        `Equipo: ${task.colaboradoresCount ?? 0}`,
        `Fases: ${task.fasesCount ?? 0}`
    ];

    if (task.tareaPadreId) {
        pills.unshift(`Subtarea #${task.tareaPadreId}`);
    }

    pills.forEach((text) => {
        const pill = document.createElement('span');
        pill.className = 'meta-pill';
        pill.textContent = text;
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

    if (isOwner === false) {
        deleteButton.disabled = true;
        deleteButton.title = 'Solo el propietario puede eliminar esta tarea';
    }

    actions.append(manageButton, doneButton, deleteButton);
    return actions;
}

function createTaskCard(task) {
    const card = document.createElement('article');
    card.className = 'task-card';
    card.setAttribute('data-task-id', task.id);

    const isDone = task.estado === 'HECHO';
    const isOwner = task.esPropietario !== false;

    const header = createCardHeader(task.nombre, task.estado);

    const description = document.createElement('p');
    description.className = 'task-card-description';
    description.textContent = task.descripcion || '';

    const meta = createCardMeta(task);
    const details = createCardDetails(task.asignadoA, task.fechaDeEntrega);
    const actions = createCardActions(task.id, isDone, isOwner);

    card.append(header, description, meta, details, actions);
    return card;
}

if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        createTaskCard,
        getStatusBadgeClass,
        createDetailItem,
        createCardHeader,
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
    window.createCardDetails = createCardDetails;
    window.createCardMeta = createCardMeta;
    window.createCardActions = createCardActions;
}
