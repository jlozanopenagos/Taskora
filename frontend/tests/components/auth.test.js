const { describe, it } = require('node:test');
const assert = require('node:assert/strict');
const { validateLoginForm, validateRegisterForm } = require('../../js/components/auth.js');

describe('auth form validations', () => {
    it('validateLoginForm rejects blank and malformed credentials', () => {
        const empty = validateLoginForm({ email: '', password: '' });
        assert.equal(empty.isValid, false);
        assert.ok(empty.errors.email);
        assert.ok(empty.errors.password);

        const badEmail = validateLoginForm({ email: 'no-es-correo', password: 'secret' });
        assert.equal(badEmail.isValid, false);
        assert.ok(badEmail.errors.email);
        assert.equal(badEmail.errors.password, undefined);

        const valid = validateLoginForm({ email: 'julian@taskora.com', password: 'secret' });
        assert.equal(valid.isValid, true);
        assert.deepEqual(valid.errors, {});
    });

    it('validateRegisterForm enforces name, email, and password length rules', () => {
        const invalid = validateRegisterForm({ nombre: 'A', email: 'invalido', password: '123' });
        assert.equal(invalid.isValid, false);
        assert.ok(invalid.errors.nombre);
        assert.ok(invalid.errors.email);
        assert.ok(invalid.errors.password);

        const valid = validateRegisterForm({
            nombre: 'Julian Lozano',
            email: 'julian@taskora.com',
            password: 'password123'
        });
        assert.equal(valid.isValid, true);
        assert.deepEqual(valid.errors, {});
    });
});
