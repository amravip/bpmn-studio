import BpmnModeler from 'bpmn-js/lib/Modeler';
import 'bpmn-js/dist/assets/diagram-js.css';
import 'bpmn-js/dist/assets/bpmn-js.css';
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn.css';
import './styles.css';

const container = document.getElementById('canvas');
const readonlyBanner = document.getElementById('readonly-banner');

let readOnlyMode = false;
let suppressChangeEvents = false;
let changeDebounceTimer = null;
let activeOverlayIds = [];

const modeler = new BpmnModeler({
  container,
  keyboard: {
    bindTo: document
  }
});

function notifyHost(eventType, payload) {
  try {
    if (typeof window.bpmnStudioBridge === 'function') {
      window.bpmnStudioBridge(eventType, JSON.stringify(payload || {}));
    }
  } catch (err) {
    console.error('Bridge notification failed:', err);
  }
}

const eventBus = modeler.get('eventBus');

eventBus.on('selection.changed', (event) => {
  const selected = (event.newSelection || []).map((el) => ({
    id: el.id,
    type: el.type,
    name: el.businessObject && el.businessObject.name ? el.businessObject.name : ''
  }));
  notifyHost('selectionChanged', { elements: selected });
});

eventBus.on('commandStack.changed', () => {
  if (suppressChangeEvents || readOnlyMode) {
    return;
  }
  if (changeDebounceTimer) {
    clearTimeout(changeDebounceTimer);
  }
  changeDebounceTimer = setTimeout(async () => {
    try {
      const { xml } = await modeler.saveXML({ format: true });
      notifyHost('diagramChanged', { xml });
    } catch (err) {
      notifyHost('error', { message: 'Failed to export diagram XML: ' + err.message });
    }
  }, 150);
});

window.BpmnStudioHost = {
  async importXml(xml) {
    suppressChangeEvents = true;
    try {
      const result = await modeler.importXML(xml);
      const canvas = modeler.get('canvas');
      canvas.zoom('fit-viewport', 'auto');
      notifyHost('imported', { warnings: result.warnings || [] });
      return JSON.stringify({ ok: true, warnings: (result.warnings || []).length });
    } catch (err) {
      notifyHost('error', { message: err.message || String(err) });
      return JSON.stringify({ ok: false, error: err.message || String(err) });
    } finally {
      suppressChangeEvents = false;
    }
  },

  async exportXml() {
    const { xml } = await modeler.saveXML({ format: true });
    return xml;
  },

  async exportSvg() {
    const { svg } = await modeler.saveSVG();
    return svg;
  },

  async exportPng() {
    try {
      const { svg } = await modeler.saveSVG();
      const svgBlob = new Blob([svg], { type: 'image/svg+xml;charset=utf-8' });
      const url = URL.createObjectURL(svgBlob);
      const img = new Image();
      img.onload = () => {
        try {
          const canvas = document.createElement('canvas');
          const scale = 2;
          canvas.width = Math.max(1, img.width) * scale;
          canvas.height = Math.max(1, img.height) * scale;
          const ctx = canvas.getContext('2d');
          ctx.fillStyle = '#ffffff';
          ctx.fillRect(0, 0, canvas.width, canvas.height);
          ctx.scale(scale, scale);
          ctx.drawImage(img, 0, 0);
          const dataUrl = canvas.toDataURL('image/png');
          notifyHost('pngExported', { dataUrl });
        } finally {
          URL.revokeObjectURL(url);
        }
      };
      img.onerror = () => {
        URL.revokeObjectURL(url);
        notifyHost('error', { message: 'Failed to rasterize SVG to PNG.' });
      };
      img.src = url;
    } catch (err) {
      notifyHost('error', { message: 'PNG export failed: ' + err.message });
    }
  },

  addCustomTask(bpmnLocalName, label) {
    if (readOnlyMode) return null;
    try {
      const elementFactory = modeler.get('elementFactory');
      const modeling = modeler.get('modeling');
      const canvas = modeler.get('canvas');
      const root = canvas.getRootElement();
      const typeMap = {
        task: 'bpmn:Task',
        serviceTask: 'bpmn:ServiceTask',
        userTask: 'bpmn:UserTask',
        scriptTask: 'bpmn:ScriptTask',
        businessRuleTask: 'bpmn:BusinessRuleTask',
        sendTask: 'bpmn:SendTask',
        receiveTask: 'bpmn:ReceiveTask',
        manualTask: 'bpmn:ManualTask'
      };
      const bpmnType = typeMap[bpmnLocalName] || 'bpmn:Task';
      const shape = elementFactory.createShape({ type: bpmnType });
      const viewbox = canvas.viewbox();
      const pos = {
        x: Math.round(viewbox.x + viewbox.width / 2),
        y: Math.round(viewbox.y + viewbox.height / 2)
      };
      const created = modeling.createShape(shape, pos, root);
      if (label) {
        modeling.updateProperties(created, { name: label });
      }
      modeler.get('selection').select(created);
      notifyHost('customTaskCreated', { id: created.id, name: label || '' });
      return created.id;
    } catch (err) {
      notifyHost('error', { message: 'Failed to add custom task: ' + err.message });
      return null;
    }
  },

  zoom(action) {
    const canvas = modeler.get('canvas');
    if (action === 'fit') {
      canvas.zoom('fit-viewport', 'auto');
    } else if (action === 'in') {
      canvas.zoom(canvas.zoom() * 1.2);
    } else if (action === 'out') {
      canvas.zoom(canvas.zoom() / 1.2);
    } else if (action === 'reset') {
      canvas.zoom(1.0);
    }
  },

  selectElement(elementId) {
    if (!elementId) return false;
    const elementRegistry = modeler.get('elementRegistry');
    const selection = modeler.get('selection');
    const canvas = modeler.get('canvas');
    const el = elementRegistry.get(elementId);
    if (!el) return false;
    selection.select(el);
    canvas.scrollToElement(el);
    return true;
  },

  setMarkers(markers) {
    const overlays = modeler.get('overlays');
    const elementRegistry = modeler.get('elementRegistry');
    for (const id of activeOverlayIds) {
      try {
        overlays.remove(id);
      } catch (_) {
        // ignore stale overlays
      }
    }
    activeOverlayIds = [];
    if (!Array.isArray(markers)) return;

    const grouped = new Map();
    for (const m of markers) {
      if (!m || !m.elementId) continue;
      if (!grouped.has(m.elementId)) grouped.set(m.elementId, []);
      grouped.get(m.elementId).push(m);
    }

    for (const [elementId, list] of grouped.entries()) {
      const el = elementRegistry.get(elementId);
      if (!el) continue;
      const hasError = list.some((i) => i.severity === 'ERROR');
      const hasWarning = list.some((i) => i.severity === 'WARNING');
      const cssClass = hasError
        ? 'bpmn-studio-badge-error'
        : hasWarning
          ? 'bpmn-studio-badge-warning'
          : 'bpmn-studio-badge-info';
      const symbol = hasError ? '!' : hasWarning ? '?' : 'i';
      const tooltip = list.map((i) => `[${i.severity}] ${i.message}`).join('\n');

      const badge = document.createElement('div');
      badge.className = `bpmn-studio-badge ${cssClass}`;
      badge.textContent = `${symbol}${list.length > 1 ? list.length : ''}`;
      badge.title = tooltip;

      const overlayId = overlays.add(elementId, 'validation', {
        position: { top: -8, right: 8 },
        html: badge
      });
      activeOverlayIds.push(overlayId);
    }
  },

  setTheme(theme) {
    document.body.classList.remove('theme-light', 'theme-dark');
    document.body.classList.add(theme === 'dark' ? 'theme-dark' : 'theme-light');
  },

  setReadOnly(isReadOnly, reason) {
    readOnlyMode = Boolean(isReadOnly);
    if (readOnlyMode) {
      readonlyBanner.textContent = reason || 'Read-only mode: graphical save is disabled to protect BPMN XML integrity.';
      readonlyBanner.classList.remove('hidden');
      container.style.pointerEvents = 'none';
    } else {
      readonlyBanner.textContent = '';
      readonlyBanner.classList.add('hidden');
      container.style.pointerEvents = 'auto';
    }
  },

  undo() {
    if (!readOnlyMode) {
      modeler.get('commandStack').undo();
    }
  },

  redo() {
    if (!readOnlyMode) {
      modeler.get('commandStack').redo();
    }
  }
};

notifyHost('ready', { renderer: 'bpmn-js', version: '17.11.1' });
