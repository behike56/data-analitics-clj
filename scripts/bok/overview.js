const map = document.querySelector('.overview-map');
const viewport = map.querySelector('.map-viewport');
const stage = map.querySelector('.map-stage');
const svg = map.querySelector('.map-shared-lines');
const shared = map.querySelector('.map-shared');
const sharedNode = shared.querySelector('.map-node');
const nodes = new Map(Array.from(map.querySelectorAll('[data-node]'), node => [node.dataset.node, node]));
const targets = shared.dataset.sharedTargets.split(' ').map(id => nodes.get(id));
const edges = Array.from(map.querySelectorAll('.map-edge'));
const controls = map.querySelector('.map-controls');
const clear = controls.querySelector('[data-action="clear"]');
const zoomIn = controls.querySelector('[data-action="zoom-in"]');
const zoomOut = controls.querySelector('[data-action="zoom-out"]');
const detail = map.querySelector('.map-detail');
const chapterLink = detail.querySelector('a');
const scales = [75, 100, 125, 150, 175];
const initialScale = scales.indexOf(100);
let scaleIndex = initialScale;
let selection = null;

function drawSharedLines() {
  const bounds = stage.getBoundingClientRect();
  const scale = scales[scaleIndex] / 100;
  const point = (node, side) => {
    const rect = node.getBoundingClientRect();
    return [(rect[side] - bounds.left) / scale, ((rect.top + rect.bottom) / 2 - bounds.top) / scale];
  };
  const [sharedX, sharedY] = point(sharedNode, 'left');
  const endpoints = targets.map(node => point(node, 'right'));
  const junction = (sharedX + endpoints[0][0]) / 2;
  const vertical = [sharedY, ...endpoints.map(([, y]) => y)];

  function path(d, active) {
    const line = document.createElementNS('http://www.w3.org/2000/svg', 'path');
    line.setAttribute('d', d);
    line.classList.toggle('is-muted', !active);
    return line;
  }

  const allActive = !selection || selection === sharedNode;
  const sharedActive = allActive || targets.includes(selection);
  svg.setAttribute('viewBox', `0 0 ${bounds.width / scale} ${bounds.height / scale}`);
  svg.replaceChildren(
    path(`M${sharedX} ${sharedY}H${junction} M${junction} ${Math.min(...vertical)}V${Math.max(...vertical)}`, sharedActive),
    ...endpoints.map(([x, y], index) => path(`M${x} ${y}H${junction}`, allActive || selection === targets[index])),
  );
}

function select(node) {
  selection = node;
  const related = new Set([node]);
  for (const edge of edges) {
    const endpoints = [nodes.get(edge.dataset.from), nodes.get(edge.dataset.to)];
    const connected = node && endpoints.includes(node);
    edge.classList.toggle('is-muted', Boolean(node && !connected));
    if (connected) endpoints.forEach(endpoint => related.add(endpoint));
  }
  if (node === sharedNode) targets.forEach(target => related.add(target));
  if (targets.includes(node)) related.add(sharedNode);
  for (const item of nodes.values()) {
    item.classList.toggle('is-muted', Boolean(node && !related.has(item)));
    item.setAttribute('aria-pressed', String(item === node));
  }
  clear.disabled = !node;
  detail.hidden = !node;
  if (node) {
    detail.querySelector('strong').textContent = node.querySelector('strong').textContent;
    detail.querySelector('p').textContent = node.querySelector('span').textContent;
    chapterLink.href = node.href;
  }
  drawSharedLines();
}

function zoom(index) {
  scaleIndex = Math.max(0, Math.min(index, scales.length - 1));
  stage.style.zoom = `${scales[scaleIndex]}%`;
  controls.querySelector('output').value = `${scales[scaleIndex]}%`;
  zoomOut.disabled = scaleIndex === 0;
  zoomIn.disabled = scaleIndex === scales.length - 1;
  drawSharedLines();
}

for (const node of nodes.values()) {
  node.setAttribute('role', 'button');
  node.setAttribute('aria-pressed', 'false');
  node.setAttribute('aria-controls', detail.id);
  node.addEventListener('click', event => {
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    select(node);
  });
  node.addEventListener('keydown', event => {
    if (event.key === ' ' || event.key === 'Enter') {
      event.preventDefault();
      select(node);
      chapterLink.focus();
    }
  });
}

clear.addEventListener('click', () => {
  viewport.focus({ preventScroll: true });
  select(null);
});
zoomOut.addEventListener('click', () => zoom(scaleIndex - 1));
zoomIn.addEventListener('click', () => zoom(scaleIndex + 1));
controls.querySelector('[data-action="reset"]').addEventListener('click', () => {
  zoom(initialScale);
  viewport.scrollTo(0, 0);
});
new ResizeObserver(() => {
  stage.style.width = `${viewport.clientWidth}px`;
  drawSharedLines();
}).observe(viewport);
new ResizeObserver(drawSharedLines).observe(stage);
controls.hidden = false;
drawSharedLines();
