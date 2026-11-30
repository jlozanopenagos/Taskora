const { describe, it } = require('node:test');
const assert = require('node:assert/strict');
const { getTodayString, validateTaskForm } = require('../../js/components/task-form.js');

describe('task-form validations', () => {
    it('rejects invalid fields and accepts a valid task payload', () => {
        const invalid = validateTaskForm({
            nombre: 'Corto',
            descripcion: 'Muy corta',
            asignadoA: 'Yo',
            fechaDeEntrega: '2000-01-01',
            estado: 'INVALIDO'
        });
        assert.equal(invalid, false);

        const valid = validateTaskForm({
            nombre: 'Implementar integración REST',
            descripcion: 'Conectar el frontend Vanilla con los endpoints de Spring Boot',
            asignadoA: 'Julian Lozano',
            fechaDeEntrega: getTodayString(),
            estado: 'POR HACER'
        });
        assert.equal(valid, true);
    });
});
