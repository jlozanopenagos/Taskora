const { describe, it } = require('node:test');
const assert = require('node:assert/strict');
const {
    validateSubtaskForm,
    getCollaboratorTabState,
    MAX_USUARIOS_POR_TAREA
} = require('../../js/components/modal.js');

function getTodayIso() {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, '0');
    const d = String(now.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
}

describe('modal subtask and collaborator helpers', () => {
    it('validateSubtaskForm rejects invalid fields and accepts a valid subtask payload', () => {
        const invalid = validateSubtaskForm({
            nombre: 'Corta',
            descripcion: 'Muy corta',
            asignadoA: 'Yo',
            fechaDeEntrega: '2000-01-01',
            estado: 'DESCONOCIDO'
        });

        assert.equal(invalid.isValid, false);
        assert.ok(invalid.errors.nombre);
        assert.ok(invalid.errors.descripcion);
        assert.ok(invalid.errors.asignadoA);
        assert.ok(invalid.errors.fechaDeEntrega);
        assert.ok(invalid.errors.estado);

        const valid = validateSubtaskForm({
            nombre: 'Subtarea de validacion',
            descripcion: 'Descripcion de subtarea con mas de quince caracteres',
            asignadoA: 'Julian Lozano',
            fechaDeEntrega: getTodayIso(),
            estado: 'POR HACER'
        });

        assert.equal(valid.isValid, true);
        assert.deepEqual(valid.errors, {});
    });

    it('getCollaboratorTabState computes quota, max limit, and read-only collaborator permissions', () => {
        const ownerWithSpace = getCollaboratorTabState([{ usuarioId: 1 }, { usuarioId: 2 }], true);
        assert.equal(ownerWithSpace.count, 2);
        assert.equal(ownerWithSpace.max, MAX_USUARIOS_POR_TAREA);
        assert.equal(ownerWithSpace.isFull, false);
        assert.equal(ownerWithSpace.canManage, true);
        assert.equal(ownerWithSpace.canAdd, true);

        const tenUsers = Array.from({ length: MAX_USUARIOS_POR_TAREA }, (_, idx) => ({ usuarioId: idx + 1 }));
        const ownerAtLimit = getCollaboratorTabState(tenUsers, true);
        assert.equal(ownerAtLimit.isFull, true);
        assert.equal(ownerAtLimit.canManage, true);
        assert.equal(ownerAtLimit.canAdd, false);

        const nonOwner = getCollaboratorTabState([{ usuarioId: 1 }], false);
        assert.equal(nonOwner.canManage, false);
        assert.equal(nonOwner.canAdd, false);
    });
});
