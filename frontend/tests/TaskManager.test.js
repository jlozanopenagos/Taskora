const { describe, it } = require('node:test');
const assert = require('node:assert/strict');
const TaskManager = require('../js/TaskManager.js');

describe('TaskManager REST integration', () => {
    it('loads tasks with filters from api.getTasks', async () => {
        let receivedFilters = null;
        const mockApi = {
            async getTasks(filters) {
                receivedFilters = filters;
                return [
                    { id: 10, nombre: 'Configurar MySQL', estado: 'POR HACER' },
                    { id: 11, nombre: 'Conectar fetch', estado: 'HECHO' }
                ];
            }
        };

        const manager = new TaskManager(mockApi);
        await manager.load({ estado: 'POR HACER', search: 'MySQL' });

        assert.deepEqual(receivedFilters, { estado: 'POR HACER', search: 'MySQL' });
        assert.equal(manager.getAllTasks().length, 2);
        assert.equal(manager.getTasksWithStatus('HECHO').length, 1);
    });

    it('adds task only after api.createTask succeeds and leaves list unchanged on failure', async () => {
        const mockApi = {
            async createTask(data) {
                if (data.fail) {
                    throw new Error('Error de validación');
                }
                return { id: 5, ...data };
            }
        };

        const manager = new TaskManager(mockApi);
        const created = await manager.addTask({ nombre: 'Nueva tarea', estado: 'POR HACER' });
        assert.equal(created.id, 5);
        assert.equal(manager.getAllTasks().length, 1);

        await assert.rejects(() => manager.addTask({ fail: true }), /Error de validación/);
        assert.equal(manager.getAllTasks().length, 1);
    });

    it('edits task, updates status, deletes task, and clears state', async () => {
        const mockApi = {
            async getTasks() {
                return [{ id: 1, nombre: 'Original', estado: 'POR HACER' }];
            },
            async updateTask(id, data) {
                return { id, ...data };
            },
            async updateTaskStatus(id, estado) {
                return { id, nombre: 'Editada', estado };
            },
            async deleteTask() {
                return null;
            }
        };

        const manager = new TaskManager(mockApi);
        await manager.load();

        const edited = await manager.editTask(1, { nombre: 'Editada', estado: 'EN PROCESO' });
        assert.equal(edited.nombre, 'Editada');
        assert.equal(manager.getTaskById(1).estado, 'EN PROCESO');

        const completed = await manager.updateTask(1, 'HECHO');
        assert.equal(completed.estado, 'HECHO');
        assert.equal(manager.getTaskById(1).estado, 'HECHO');

        const deleted = await manager.deleteTask(1);
        assert.equal(deleted, true);
        assert.equal(manager.getAllTasks().length, 0);

        manager.tasks = [{ id: 2, nombre: 'Temporal' }];
        manager.clear();
        assert.equal(manager.getAllTasks().length, 0);
    });

    it('filters visible tasks by ownership scope and subtask visibility and builds parent map', () => {
        const manager = new TaskManager({});
        manager.tasks = [
            { id: 1, nombre: 'Padre propia', esPropietario: true, tareaPadreId: null },
            { id: 2, nombre: 'Hija propia', esPropietario: true, tareaPadreId: 1 },
            { id: 3, nombre: 'Compartida conmigo', esPropietario: false, tareaPadreId: null }
        ];

        assert.equal(manager.getVisibleTasks({ scope: 'all', showSubtasks: true }).length, 3);
        assert.equal(manager.getVisibleTasks({ scope: 'all', showSubtasks: false }).length, 2);
        assert.equal(manager.getVisibleTasks({ scope: 'owned', showSubtasks: true }).length, 2);
        assert.equal(manager.getVisibleTasks({ scope: 'owned', showSubtasks: false }).length, 1);
        assert.equal(manager.getVisibleTasks({ scope: 'shared', showSubtasks: true }).length, 1);
        assert.deepEqual(manager.getParentTitleMap(), {
            1: 'Padre propia',
            2: 'Hija propia',
            3: 'Compartida conmigo'
        });
    });
});
