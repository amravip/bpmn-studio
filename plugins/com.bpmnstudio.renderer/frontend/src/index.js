import BpmnModeler from 'bpmn-js/lib/Modeler';
import gridModule from 'diagram-js-grid';
import 'bpmn-js/dist/assets/diagram-js.css';
import 'bpmn-js/dist/assets/bpmn-js.css';
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn.css';
import './styles.css';

const container = document.getElementById('canvas');
const readonlyBanner = document.getElementById('readonly-banner');

let readOnlyMode = false;
let suppressChangeEvents = false;
let suppressSelectionEvents = false;
let changeDebounceTimer = null;
let activeOverlayIds = [];
let lastMarkers = null;
let hasImported = false;
// Background grid. The module shows it by default; the host decides (see setGridVisible).
let gridVisible = true;
let darkTheme = false;
let themeChain = Promise.resolve();
// Custom task palette entries sent by the host (see setPaletteEntries). They must be initialised before the first
// createModeler() call below: registering the palette provider reads them at once.
let paletteEntries = [];
// The palette entry whose create tool is running; set after create.start so a plain palette tool clears it.
let pendingPaletteCreate = null;
let customMenuElement = null;

// bpmn-js reads these colours once, when a Modeler is constructed, so a theme change creates a new Modeler
// (see switchTheme). Explicit per-element colours (bioc / color:* attributes) still take precedence.
// Light mode passes no renderer config, which keeps the bpmn-js defaults unchanged.
const DARK_RENDERER_COLORS = {
  defaultFillColor: '#2b2b2b',
  defaultStrokeColor: '#d4d4d4',
  defaultLabelColor: '#e6e6e6'
};

function rendererConfig(dark) {
  return dark ? { bpmnRenderer: { ...DARK_RENDERER_COLORS } } : {};
}

function applyGridVisibility(instance) {
  (instance || modeler).get('grid').toggle(gridVisible);
}

function notifyHost(eventType, payload) {
  try {
    if (typeof window.bpmnStudioBridge === 'function') {
      window.bpmnStudioBridge(eventType, JSON.stringify(payload || {}));
    }
  } catch (err) {
    console.error('Bridge notification failed:', err);
  }
}

// The grid pattern is appended to the root <defs>, which bpmn-js copies into SVG exports. It is decoration,
// not diagram content, so exports strip it. The result is the same SVG as without a grid.
const GRID_PATTERN = /<pattern id="djs-grid-pattern-[^"]*"[\s\S]*?<\/pattern>/g;

function createModeler(dark) {
  const instance = new BpmnModeler({
    container,
    additionalModules: [gridModule],
    keyboard: {
      bindTo: document
    },
    ...rendererConfig(dark)
  });

  const eventBus = instance.get('eventBus');
  registerCustomPalette(instance);

  // Undo/redo belong to the host's CommandStack (it also holds property edits). Consume the shortcuts before
  // bpmn-js's own keyboard bindings, which would undo only the canvas stack and report the result as a new edit.
  // Returning anything but undefined stops propagation in diagram-js, so unhandled keys must return nothing.
  instance.get('keyboard').addListener(2000, ({ keyEvent }) => {
    if (instance !== modeler || !(keyEvent.ctrlKey || keyEvent.metaKey)) {
      return;
    }
    const key = String(keyEvent.key || '').toLowerCase();
    if (key === 'z' && !keyEvent.shiftKey) {
      notifyHost('undoRequested', {});
      return true;
    }
    if (key === 'y' || (key === 'z' && keyEvent.shiftKey)) {
      notifyHost('redoRequested', {});
      return true;
    }
  });

  // The grid module re-shows the grid on diagram.init; re-apply the host's choice after every import.
  eventBus.on('import.done', () => applyGridVisibility(instance));
  applyGridVisibility(instance);

  const baseSaveSVG = instance.saveSVG.bind(instance);
  instance.saveSVG = async () => {
    const result = await baseSaveSVG();
    const svg = result.svg.replace(GRID_PATTERN, '').replace(/<defs><\/defs>/g, '');
    return { ...result, svg };
  };

  eventBus.on('selection.changed', (event) => {
    if (instance !== modeler || suppressSelectionEvents) {
      return;
    }
    // An external label (e.g. a flow's or an event's name) is its own canvas element with an id such as
    // 'Flow_1_label'. The host knows only the BPMN element, so report the label's owner instead. The label
    // itself stays selected on the canvas, so it can still be moved.
    const seen = new Set();
    const selected = [];
    for (const shown of event.newSelection || []) {
      const el = shown.labelTarget || shown;
      if (seen.has(el.id)) {
        continue;
      }
      seen.add(el.id);
      selected.push({
        id: el.id,
        type: el.type,
        name: el.businessObject && el.businessObject.name ? el.businessObject.name : ''
      });
    }
    notifyHost('selectionChanged', { elements: selected });
  });

  eventBus.on('commandStack.changed', () => {
    if (instance !== modeler || suppressChangeEvents || readOnlyMode) {
      return;
    }
    if (changeDebounceTimer) {
      clearTimeout(changeDebounceTimer);
    }
    changeDebounceTimer = setTimeout(async () => {
      try {
        const { xml } = await instance.saveXML({ format: true });
        notifyHost('diagramChanged', { xml });
      } catch (err) {
        notifyHost('error', { message: 'Failed to export diagram XML: ' + err.message });
      }
    }, 150);
  });

  return instance;
}

let modeler = createModeler(false);

// New custom tasks are placed in free space near the middle of the view. Candidate boxes form a grid (130 px across,
// 110 px down) searched outward from the centre. A box must keep a 10 px margin from every shape, and a box inside
// the visible viewbox is preferred over one outside it.
const NEW_SHAPE_WIDTH = 100;
const NEW_SHAPE_HEIGHT = 80;
const SPOT_MARGIN = 10;
const SPOT_STEP_X = 130;
const SPOT_STEP_Y = 110;
const SPOT_RING = 12;

function freeSpotCentre(canvas) {
  const viewbox = canvas.viewbox();
  const left = viewbox.x + viewbox.width / 2 - NEW_SHAPE_WIDTH / 2;
  const top = viewbox.y + viewbox.height / 2 - NEW_SHAPE_HEIGHT / 2;
  // Shapes have sizes; the root element and connections, labels included, do not count as obstacles.
  const occupied = modeler.get('elementRegistry').filter((el) =>
    el.parent && el.width !== undefined && el.height !== undefined && !el.waypoints && !el.labelTarget);
  const offsets = [];
  for (let i = -SPOT_RING; i <= SPOT_RING; i++) {
    for (let j = -SPOT_RING; j <= SPOT_RING; j++) {
      offsets.push({ i, j });
    }
  }
  const distance = (o) => (o.i * SPOT_STEP_X) ** 2 + (o.j * SPOT_STEP_Y) ** 2;
  offsets.sort((a, b) => distance(a) - distance(b));
  const free = (box) => !occupied.some((s) =>
    box.x < s.x + s.width + SPOT_MARGIN && box.x + NEW_SHAPE_WIDTH + SPOT_MARGIN > s.x &&
    box.y < s.y + s.height + SPOT_MARGIN && box.y + NEW_SHAPE_HEIGHT + SPOT_MARGIN > s.y);
  const inside = (box) => box.x >= viewbox.x && box.y >= viewbox.y &&
    box.x + NEW_SHAPE_WIDTH <= viewbox.x + viewbox.width && box.y + NEW_SHAPE_HEIGHT <= viewbox.y + viewbox.height;
  const boxes = offsets.map((o) => ({ x: left + o.i * SPOT_STEP_X, y: top + o.j * SPOT_STEP_Y }));
  const candidates = boxes.filter(free);
  const best = candidates.find(inside) || candidates[0] || boxes[0];
  // modeling.createShape takes the centre of the new shape.
  return { x: Math.round(best.x + NEW_SHAPE_WIDTH / 2), y: Math.round(best.y + NEW_SHAPE_HEIGHT / 2) };
}

// Fits the diagram into the part of the canvas the floating palette does not cover. Plain 'fit-viewport' centres
// on the whole canvas, which hides shapes near the left edge (often the start event) under the palette.
const FIT_PADDING = 20;

function fitToView(canvas) {
  canvas.zoom('fit-viewport', 'auto');
  const container = canvas.getContainer();
  const palette = container && container.querySelector('.djs-palette');
  if (!palette || palette.offsetParent === null) {
    return;
  }
  const reserved = Math.max(0, palette.getBoundingClientRect().right - container.getBoundingClientRect().left)
    + FIT_PADDING;
  const { inner, outer } = canvas.viewbox();
  if (!inner || !outer || !inner.width || !inner.height) {
    return;
  }
  const availW = outer.width - reserved - FIT_PADDING;
  const availH = outer.height - 2 * FIT_PADDING;
  if (availW <= 0 || availH <= 0) {
    return;
  }
  // Like 'auto': shrink to fit, but never enlarge beyond 100 %.
  const scale = Math.min(1, availW / inner.width, availH / inner.height);
  canvas.viewbox({
    x: inner.x - (reserved + (availW - inner.width * scale) / 2) / scale,
    y: inner.y - ((outer.height - inner.height * scale) / 2) / scale,
    width: outer.width / scale,
    height: outer.height / scale
  });
}

function applyMarkers(markers) {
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
}

// Recreates the Modeler with the other colour set and re-imports the current diagram. The viewport, the
// selection and the markers are restored. No diagramChanged event is sent, no command is created and the
// host's dirty state is untouched, because the diagram content has not changed.
async function switchTheme(dark) {
  if (dark === darkTheme) return;

  const previous = modeler;
  let xml = null;
  let viewbox = null;
  let selectedIds = [];

  if (hasImported) {
    try {
      ({ xml } = await previous.saveXML({ format: true }));
    } catch (err) {
      notifyHost('error', { message: 'Theme switch failed: ' + (err.message || String(err)) });
      return;
    }
    const box = previous.get('canvas').viewbox();
    viewbox = { x: box.x, y: box.y, width: box.width, height: box.height };
    selectedIds = previous.get('selection').get().map((el) => el.id);
    if (changeDebounceTimer) {
      // A user edit is still waiting for its debounced event. Send it now, since the old Modeler goes away.
      clearTimeout(changeDebounceTimer);
      changeDebounceTimer = null;
      notifyHost('diagramChanged', { xml });
    }
  }

  darkTheme = dark;
  previous.destroy();
  activeOverlayIds = [];
  modeler = createModeler(dark);

  if (xml === null) return;

  suppressChangeEvents = true;
  suppressSelectionEvents = true;
  try {
    await modeler.importXML(xml);
    modeler.get('canvas').viewbox(viewbox);
    const elementRegistry = modeler.get('elementRegistry');
    const toSelect = selectedIds.map((id) => elementRegistry.get(id)).filter(Boolean);
    if (toSelect.length > 0) {
      modeler.get('selection').select(toSelect);
    }
    applyMarkers(lastMarkers);
  } catch (err) {
    notifyHost('error', { message: 'Theme switch failed: ' + (err.message || String(err)) });
  } finally {
    suppressChangeEvents = false;
    suppressSelectionEvents = false;
  }
}

// Exports always use the light palette, so dark mode does not leak into SVG or PNG files. The light render is
// produced by a short-lived offscreen Modeler, so the visible dark canvas is not touched.
async function renderLightSvg() {
  const { xml } = await modeler.saveXML({ format: true });
  const host = document.createElement('div');
  host.style.cssText = 'position:absolute;left:-100000px;top:0;width:1200px;height:800px;';
  document.body.appendChild(host);
  const exporter = new BpmnModeler({ container: host });
  try {
    await exporter.importXML(xml);
    const { svg } = await exporter.saveSVG();
    return svg;
  } finally {
    exporter.destroy();
    host.remove();
  }
}

async function currentSvg() {
  if (darkTheme) {
    return renderLightSvg();
  }
  const { svg } = await modeler.saveSVG();
  return svg;
}

// ---- Custom task palette group ----------------------------------------------------------------------------------
// The host sends the runtime's palette entries (built-in and project custom tasks). They are added through a palette
// provider with a lower priority than bpmn-js's own provider, so they form extra groups after the standard ones.
// Up to CUSTOM_MENU_THRESHOLD entries get one tool each; more are listed in one "Custom tasks" popup.
const CUSTOM_GROUP = 'custom-tasks';
const CUSTOM_MENU_THRESHOLD = 4;
const CUSTOM_TASK_TYPES = {
  task: 'bpmn:Task',
  serviceTask: 'bpmn:ServiceTask',
  userTask: 'bpmn:UserTask',
  scriptTask: 'bpmn:ScriptTask',
  businessRuleTask: 'bpmn:BusinessRuleTask',
  sendTask: 'bpmn:SendTask',
  receiveTask: 'bpmn:ReceiveTask',
  manualTask: 'bpmn:ManualTask'
};
// The palette state (paletteEntries, pendingPaletteCreate, customMenuElement) is declared with the other state at the
// top of this file: createModeler() runs the palette provider before this point of the module is reached.

function customTaskType(bpmnLocalName) {
  return CUSTOM_TASK_TYPES[bpmnLocalName] || 'bpmn:Task';
}

// Up to two initials from the label: "Notify Slack channel" -> "NS", "Log" -> "LO". Letters and digits only.
function customTaskInitials(label) {
  const words = String(label || '').split(/[^A-Za-z0-9]+/).filter(Boolean);
  if (words.length === 0) {
    return '?';
  }
  const initials = words.length === 1 ? words[0].slice(0, 2) : words[0][0] + words[1][0];
  return initials.toUpperCase();
}

// An SVG data URL: a rounded task rectangle with the initials. The label comes from a project file, so only the
// letters and digits of customTaskInitials reach the SVG; an <img> never runs script in any case.
function customTaskGlyph(label) {
  const stroke = darkTheme ? '#d4d4d4' : '#22242a';
  const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="30" height="30" viewBox="0 0 30 30">'
    + '<rect x="2" y="5" width="26" height="20" rx="4" fill="none" stroke="' + stroke + '" stroke-width="1.6"/>'
    + '<text x="15" y="19.5" text-anchor="middle" font-family="Segoe UI, Arial, sans-serif" font-size="10" '
    + 'font-weight="600" fill="' + stroke + '">' + customTaskInitials(label) + '</text></svg>';
  return 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg);
}

function customPaletteEntries() {
  if (paletteEntries.length === 0) {
    return {};
  }
  const entries = {
    'custom-tasks-separator': { group: CUSTOM_GROUP, separator: true }
  };
  if (paletteEntries.length <= CUSTOM_MENU_THRESHOLD) {
    paletteEntries.forEach((entry, index) => {
      entries['custom-task-' + index] = {
        group: CUSTOM_GROUP,
        className: 'bpmn-studio-custom-tool',
        // A task glyph with the entry's initials, so tools from the same .wid file can be told apart at a glance.
        imageUrl: customTaskGlyph(entry.label || entry.id),
        title: entry.label || entry.id,
        action: {
          dragstart: (event) => startCustomCreate(event, entry),
          click: (event) => startCustomCreate(event, entry)
        }
      };
    });
  } else {
    entries['custom-tasks-menu'] = {
      group: CUSTOM_GROUP,
      className: 'bpmn-icon-task',
      title: 'Custom tasks (' + paletteEntries.length + ')',
      action: {
        click: (event) => openCustomTaskMenu(event)
      }
    };
  }
  return entries;
}

function rebuildPalette() {
  if (!modeler) return;
  const palette = modeler.get('palette');
  // diagram-js rebuilds its palette from its providers when one is registered; the provider reads paletteEntries.
  if (palette && typeof palette._rebuild === 'function') {
    palette._rebuild();
  }
}

function registerCustomPalette(instance) {
  const eventBus = instance.get('eventBus');
  const palette = instance.get('palette');
  palette.registerProvider(500, {
    getPaletteEntries() {
      return customPaletteEntries();
    }
  });
  // A tool started from a plain palette entry or a canvas shortcut cancels any pending custom task creation.
  eventBus.on('create.start', () => {
    pendingPaletteCreate = null;
  });
  eventBus.on('create.cancel', () => {
    pendingPaletteCreate = null;
  });
  eventBus.on('create.end', (event) => {
    const pending = pendingPaletteCreate;
    pendingPaletteCreate = null;
    const created = event.context && event.context.shape;
    if (!pending || instance !== modeler || !created) return;
    const modeling = instance.get('modeling');
    if (pending.label) {
      modeling.updateProperties(created, { name: pending.label });
    }
    announceCreatedTask(created, pending.label, pending.entryId).catch((err) => {
      notifyHost('error', { message: 'Failed to add custom task: ' + err.message });
    });
  });
}

function startCustomCreate(event, entry) {
  if (readOnlyMode || !modeler) return;
  closeCustomTaskMenu();
  const shape = modeler.get('elementFactory').createShape({ type: customTaskType(entry.bpmnLocalName) });
  modeler.get('create').start(event, shape);
  // create.start has fired, so this is set after the clearing listener above.
  pendingPaletteCreate = { entryId: entry.id, label: entry.label || '' };
}

function openCustomTaskMenu(event) {
  closeCustomTaskMenu();
  const menu = document.createElement('div');
  menu.className = 'bpmn-studio-palette-menu' + (darkTheme ? ' bpmn-studio-palette-menu-dark' : '');
  menu.setAttribute('role', 'menu');
  menu.setAttribute('aria-label', 'Custom tasks');
  paletteEntries.forEach((entry) => {
    const item = document.createElement('button');
    item.type = 'button';
    item.className = 'bpmn-studio-palette-menu-item';
    item.setAttribute('role', 'menuitem');
    item.textContent = entry.label || entry.id;
    item.title = entry.group ? entry.label + ' (' + entry.group + ')' : entry.label || entry.id;
    item.addEventListener('click', (itemEvent) => {
      closeCustomTaskMenu();
      startCustomCreate(itemEvent, entry);
    });
    menu.appendChild(item);
  });
  const rect = event.target && event.target.getBoundingClientRect ? event.target.getBoundingClientRect() : null;
  menu.style.left = (rect ? rect.right + 6 : event.clientX) + 'px';
  menu.style.top = (rect ? rect.top : event.clientY) + 'px';
  document.body.appendChild(menu);
  customMenuElement = menu;
  const dismiss = (dismissEvent) => {
    if (dismissEvent.type === 'keydown' && dismissEvent.key !== 'Escape') return;
    if (dismissEvent.type === 'mousedown' && menu.contains(dismissEvent.target)) return;
    closeCustomTaskMenu();
    document.removeEventListener('mousedown', dismiss, true);
    document.removeEventListener('keydown', dismiss, true);
  };
  document.addEventListener('mousedown', dismiss, true);
  document.addEventListener('keydown', dismiss, true);
  menu.querySelector('button') && menu.querySelector('button').focus();
}

function closeCustomTaskMenu() {
  if (customMenuElement) {
    customMenuElement.remove();
    customMenuElement = null;
  }
}

/**
 * Tells the host about a created custom task. The diagram goes first, so the host can find the new element and
 * apply the entry's defaults (by element id) to the document. A palette entry id is sent when the task came from
 * the palette; the properties panel path sends none.
 */
async function announceCreatedTask(created, label, entryId) {
  // The host applies runtime defaults by element id, so the new element must reach the Java document first.
  // Send the diagram now instead of waiting for the debounced diagramChanged, which would arrive too late.
  if (changeDebounceTimer) {
    clearTimeout(changeDebounceTimer);
    changeDebounceTimer = null;
  }
  const { xml } = await modeler.saveXML({ format: true });
  notifyHost('diagramChanged', { xml });
  notifyHost('customTaskCreated', { id: created.id, name: label || '', entryId: entryId || '' });
}

window.BpmnStudioHost = {
  async importXml(xml, options) {
    const keepViewport = Boolean(options && options.keepViewport) && hasImported;
    let previousViewbox = null;
    let previousSelectionIds = [];
    if (keepViewport) {
      const previousCanvas = modeler.get('canvas');
      const box = previousCanvas.viewbox();
      previousViewbox = { x: box.x, y: box.y, width: box.width, height: box.height };
      previousSelectionIds = modeler.get('selection').get().map((el) => el.id);
    }
    suppressChangeEvents = true;
    try {
      const result = await modeler.importXML(xml);
      hasImported = true;
      const canvas = modeler.get('canvas');
      if (previousViewbox) {
        canvas.viewbox(previousViewbox);
        const elementRegistry = modeler.get('elementRegistry');
        const toSelect = previousSelectionIds
          .map((id) => elementRegistry.get(id))
          .filter(Boolean);
        if (toSelect.length > 0) {
          modeler.get('selection').select(toSelect);
        }
      } else {
        fitToView(canvas);
      }
      // Markers that arrived before the import finished were applied to the previous diagram; re-apply them.
      applyMarkers(lastMarkers);
      notifyHost('imported', { warnings: result.warnings || [] });
      return JSON.stringify({ ok: true, warnings: (result.warnings || []).length });
    } catch (err) {
      // A process without BPMNDI has nothing to draw. The editor shows an info bar with "Generate Layout" for it,
      // so that case is not reported as a renderer error.
      const message = err.message || String(err);
      if (!/no diagram to display/i.test(message)) {
        notifyHost('error', { message });
      }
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
    try {
      const svg = await currentSvg();
      notifyHost('svgExported', { svg });
    } catch (err) {
      notifyHost('error', { message: 'SVG export failed: ' + (err.message || String(err)) });
    }
  },

  async exportPng() {
    try {
      const svg = await currentSvg();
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

  async addCustomTask(bpmnLocalName, label, x, y) {
    if (readOnlyMode) return null;
    try {
      const elementFactory = modeler.get('elementFactory');
      const modeling = modeler.get('modeling');
      const canvas = modeler.get('canvas');
      const root = canvas.getRootElement();
      const shape = elementFactory.createShape({ type: customTaskType(bpmnLocalName) });
      // The host passes a free spot computed from the document; without one the canvas finds a spot itself.
      const centre = Number.isFinite(x) && Number.isFinite(y) ? { x, y } : freeSpotCentre(canvas);
      const created = modeling.createShape(shape, centre, root);
      if (label) {
        modeling.updateProperties(created, { name: label });
      }
      modeler.get('selection').select(created);
      canvas.scrollToElement(created);
      await announceCreatedTask(created, label, null);
      return created.id;
    } catch (err) {
      notifyHost('error', { message: 'Failed to add custom task: ' + err.message });
      return null;
    }
  },

  /** Replaces the custom task palette entries: a JSON array of { id, label, bpmnLocalName, group }. */
  setPaletteEntries(json) {
    try {
      const parsed = JSON.parse(json || '[]');
      paletteEntries = Array.isArray(parsed) ? parsed : [];
    } catch (err) {
      paletteEntries = [];
      notifyHost('error', { message: 'Custom task palette could not be read: ' + err.message });
    }
    rebuildPalette();
  },

  zoom(action) {
    const canvas = modeler.get('canvas');
    if (action === 'fit') {
      fitToView(canvas);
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
    lastMarkers = Array.isArray(markers) ? markers : null;
    applyMarkers(lastMarkers);
  },

  setGridVisible(visible) {
    gridVisible = Boolean(visible);
    applyGridVisibility();
  },

  setTheme(theme) {
    const dark = theme === 'dark';
    document.body.classList.remove('theme-light', 'theme-dark');
    document.body.classList.add(dark ? 'theme-dark' : 'theme-light');
    // Theme switches run one after another, so a quick toggle cannot interleave two re-imports.
    themeChain = themeChain.then(() => switchTheme(dark));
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
