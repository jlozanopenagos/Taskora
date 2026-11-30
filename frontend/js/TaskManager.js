class TaskManager {
    constructor(apiClient = (typeof taskoraApi !== 'undefined' ? taskoraApi : null)) {
        this.tasks = [];
        this.filters = { estado: '', search: '' };
        this.api = apiClient;
    }

    setApiClient(apiClient) {
        this.api = apiClient;
    }

    clear() {
        this.tasks = [];
    }

    async load(filters = this.filters) {
        this.filters = {
            estado: filters && filters.estado ? String(filters.estado) : '',
            search: filters && filters.search ? String(filters.search) : ''
        };

        const data = await this.api.getTasks(this.filters);
        this.tasks = Array.isArray(data) ? data : [];
        return this.tasks;
    }

    getAllTasks() {
        return this.tasks;
    }

    getVisibleTasks({ scope = 'all', showSubtasks = true } = {}) {
        // Filtra en cliente por propiedad/jerarquía sobre las tareas ya filtradas por el backend
        return this.tasks.filter((task) => {
            if (scope === 'owned' && task.esPropietario === false) {
                return false;
            }
            if (scope === 'shared' && task.esPropietario !== false) {
                return false;
            }
            if (showSubtasks === false && task.tareaPadreId) {
                return false;
            }
            return true;
        });
    }

    getParentTitleMap() {
        const map = {};
        this.tasks.forEach((task) => {
            if (task && task.id !== undefined && task.id !== null) {
                map[task.id] = task.nombre;
            }
        });
        return map;
    }

    getTasksWithStatus(status) {
        return this.tasks.filter((task) => task.estado === status);
    }

    getTaskById(taskId) {
        const numericId = Number(taskId);
        return this.tasks.find((task) => task.id === numericId) || null;
    }

    async addTask(taskData) {
        // Solo actualiza la lista en memoria cuando el servidor confirma la creación en MySQL
        const created = await this.api.createTask(taskData);
        this.tasks = [created, ...this.tasks];
        return created;
    }

    async editTask(taskId, taskData) {
        const numericId = Number(taskId);
        const updated = await this.api.updateTask(numericId, taskData);
        this.tasks = this.tasks.map((task) => (task.id === numericId ? updated : task));
        return updated;
    }

    async updateTask(taskId, status) {
        const numericId = Number(taskId);
        const updated = await this.api.updateTaskStatus(numericId, status);
        this.tasks = this.tasks.map((task) => (task.id === numericId ? updated : task));
        return updated;
    }

    async deleteTask(taskId) {
        const numericId = Number(taskId);
        await this.api.deleteTask(numericId);
        this.tasks = this.tasks.filter((task) => task.id !== numericId);
        return true;
    }

    render(
        container = (typeof document !== 'undefined' ? document.getElementById('tasks-container') : null),
        viewOptions = {}
    ) {
        if (!container || typeof document === 'undefined') return;
        if (typeof container.replaceChildren === 'function') {
            container.replaceChildren();
        } else {
            container.innerHTML = '';
        }
        const visibleTasks = this.getVisibleTasks(viewOptions);
        const parentTitleMap = this.getParentTitleMap();
        visibleTasks.forEach((task) => {
            if (typeof createTaskCard === 'function') {
                container.appendChild(createTaskCard(task, { parentTitleMap }));
            }
        });
    }
}

if (typeof module !== 'undefined' && module.exports) {
    module.exports = TaskManager;
}
if (typeof window !== 'undefined') {
    window.TaskManager = TaskManager;
}
