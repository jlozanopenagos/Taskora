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

    getTasksWithStatus(status) {
        return this.tasks.filter((task) => task.estado === status);
    }

    getTaskById(taskId) {
        const numericId = Number(taskId);
        return this.tasks.find((task) => task.id === numericId) || null;
    }

    async addTask(taskData) {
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

    render(container = (typeof document !== 'undefined' ? document.getElementById('tasks-container') : null)) {
        if (!container || typeof document === 'undefined') return;
        if (typeof container.replaceChildren === 'function') {
            container.replaceChildren();
        } else {
            container.innerHTML = '';
        }
        this.tasks.forEach((task) => {
            if (typeof createTaskCard === 'function') {
                container.appendChild(createTaskCard(task));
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
