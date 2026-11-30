const { describe, it, afterEach } = require('node:test');
const assert = require('node:assert/strict');
const { createTaskCard } = require('../../js/components/task-card.js');

const originalDocument = global.document;

afterEach(() => {
    global.document = originalDocument;
});

function installFakeDocument() {
    global.document = {
        createElement(tagName) {
            return {
                tagName: tagName.toUpperCase(),
                className: '',
                textContent: '',
                type: '',
                disabled: false,
                title: '',
                attributes: {},
                children: [],
                setAttribute(name, value) {
                    this.attributes[name] = String(value);
                },
                append(...nodes) {
                    this.children.push(...nodes);
                },
                appendChild(node) {
                    this.children.push(node);
                    return node;
                }
            };
        }
    };
}

function collectNodes(node, predicate, acc = []) {
    if (!node) return acc;
    if (predicate(node)) acc.push(node);
    (node.children || []).forEach((child) => collectNodes(child, predicate, acc));
    return acc;
}

describe('task-card component', () => {
    it('renders ownership badge, parent task name, and clickable metadata pills', () => {
        installFakeDocument();

        const ownSubtask = {
            id: 12,
            nombre: 'Configurar migración',
            descripcion: 'Detalle suficientemente largo para la tarjeta',
            asignadoA: 'Julian Lozano',
            fechaDeEntrega: '2026-12-01',
            estado: 'EN PROCESO',
            esPropietario: true,
            creadorNombre: 'Julian Lozano',
            tareaPadreId: 5,
            subtareasCount: 2,
            colaboradoresCount: 3,
            fasesCount: 4
        };

        const card = createTaskCard(ownSubtask, { parentTitleMap: { 5: 'Backend Sprint 4' } });
        const ownership = collectNodes(card, (n) => n.className.includes('ownership-badge'))[0];
        assert.equal(ownership.textContent, 'Propia');

        const parentRef = collectNodes(card, (n) => n.className.includes('parent-ref-badge'))[0];
        assert.equal(parentRef.textContent, 'Subtarea de: Backend Sprint 4');

        const pills = collectNodes(card, (n) => n.className.includes('meta-pill-btn'));
        assert.deepEqual(
            pills.map((p) => p.attributes['data-modal-tab']),
            ['subtasks', 'collaborators', 'phases']
        );

        const deleteBtn = collectNodes(card, (n) => n.className.includes('btn-delete'))[0];
        assert.equal(deleteBtn.disabled, false);
    });

    it('renders shared creator label, parent fallback id, and disables delete for collaborators', () => {
        installFakeDocument();

        const sharedTask = {
            id: 20,
            nombre: 'Revisar PR de seguridad',
            descripcion: 'Revisar configuración JWT y filtros en backend',
            asignadoA: 'Laura Gomez',
            fechaDeEntrega: '2026-12-05',
            estado: 'POR HACER',
            esPropietario: false,
            creadorNombre: 'Laura Gomez',
            tareaPadreId: 99,
            subtareasCount: 0,
            colaboradoresCount: 2,
            fasesCount: 1
        };

        const card = createTaskCard(sharedTask);
        const ownership = collectNodes(card, (n) => n.className.includes('ownership-badge'))[0];
        assert.equal(ownership.textContent, 'Compartida por Laura Gomez');

        const parentRef = collectNodes(card, (n) => n.className.includes('parent-ref-badge'))[0];
        assert.equal(parentRef.textContent, 'Subtarea #99');

        const deleteBtn = collectNodes(card, (n) => n.className.includes('btn-delete'))[0];
        assert.equal(deleteBtn.disabled, true);
    });
});
