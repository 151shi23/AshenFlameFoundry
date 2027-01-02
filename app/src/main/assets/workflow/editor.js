'use strict';

const byId = id => document.getElementById(id);
const builtins = [
  { name: '图片压缩交付', text: '筛出图片 → 最长边 1280 px → WebP → 清单', steps: [['FILTER', 0], ['RESIZE', 1], ['IMAGE', 0], ['INVENTORY', 0]] },
  { name: '模型交付', text: '转换可用模型，保留随附贴图和其它文件，再生成清单', steps: [['MODEL', 0], ['INVENTORY', 0]] },
  { name: 'P3D → Blockbench', text: '批量把 Prisma3D 工程转为 Blockbench 静态模型，并附清单', steps: [['P3D', 1], ['INVENTORY', 0]] },
  { name: 'P3D → OBJ', text: '批量导出 OBJ、MTL 和贴图，并附清单', steps: [['P3D', 0], ['INVENTORY', 0]] },
  { name: '基岩存档 → Java', text: '把 .mcworld 或 ZIP 内的存档转到 Java 1.21.4，并附清单', steps: [['WORLD', 0], ['INVENTORY', 0]] },
  { name: 'Java 存档 → 基岩', text: '把 Java 存档 ZIP 转为基岩版 1.21.60 的 .mcworld，并附清单', steps: [['WORLD', 1], ['INVENTORY', 0]] },
  { name: '文档归档', text: '筛选常见文档 → 批量编号 → 清单', steps: [['FILTER', 2], ['RENAME', 0], ['INVENTORY', 0]] },
  { name: '音视频归档', text: '筛出音频和视频 → 批量编号 → 清单', steps: [['FILTER', 3], ['RENAME', 1], ['INVENTORY', 0]] },
  { name: '通用文件交付', text: '为普通文件加顺序编号，再附上文件清单', steps: [['RENAME', 0], ['INVENTORY', 0]] }
];
const state = { catalog: [], templates: [], steps: [], limit: 24, count: 0, active: false };
const compact = window.matchMedia('(max-width: 43rem)');

function send(action, payload) {
  if (window.WorkflowHost) window.WorkflowHost.send(JSON.stringify(Object.assign({ action }, payload)));
}

function element(tag, text, className) {
  const item = document.createElement(tag);
  if (text !== undefined) item.textContent = text;
  if (className) item.className = className;
  return item;
}

function button(text, handler, label) {
  const item = element('button', text);
  item.type = 'button';
  if (label) item.setAttribute('aria-label', label);
  item.addEventListener('click', handler);
  return item;
}

function selectOption(text, value) {
  const option = element('option', text);
  option.value = value;
  return option;
}

function commit() {
  send('edit', { steps: state.steps });
}

function updateButtons() {
  byId('step-count').textContent = state.steps.length;
  byId('empty').hidden = state.steps.length > 0;
  byId('save-template-button').disabled = !state.steps.length || !window.WorkflowHost;
  byId('run').disabled = !window.WorkflowHost || state.active || !state.count || !state.steps.length;
  byId('summary').textContent = state.active ? '后台处理中' : state.count + ' 个文件 · ' + state.steps.length + ' 个步骤';
  byId('library').querySelectorAll('button').forEach(item => { item.disabled = state.steps.length >= state.limit; });
}

function showStep(index) {
  const row = byId('steps').children[index];
  if (!row) return;
  row.scrollIntoView({ block: 'nearest' });
  row.focus({ preventScroll: true });
}

function redrawAt(index) {
  commit();
  renderSteps();
  showStep(index);
}

function move(from, to) {
  if (to < 0 || to >= state.steps.length) return;
  const step = state.steps.splice(from, 1)[0];
  state.steps.splice(to, 0, step);
  redrawAt(to);
}

function renderSteps() {
  const list = byId('steps');
  list.textContent = '';
  state.steps.forEach((step, index) => {
    const info = state.catalog.find(item => item.id === step.kind);
    if (!info) return;
    const card = element('li', undefined, 'step');
    card.tabIndex = -1;
    const top = element('div', undefined, 'step-head');
    top.appendChild(element('span', index + 1, 'number'));
    top.appendChild(element('h3', info.title));
    const actions = element('div', undefined, 'step-actions');
    const up = button('上移', () => move(index, index - 1), '上移：' + info.title);
    const down = button('下移', () => move(index, index + 1), '下移：' + info.title);
    up.disabled = index === 0;
    down.disabled = index === state.steps.length - 1;
    actions.appendChild(up);
    actions.appendChild(down);
    actions.appendChild(button('移除', () => {
      state.steps.splice(index, 1);
      redrawAt(Math.min(index, state.steps.length - 1));
    }, '移除：' + info.title));
    top.appendChild(actions);
    card.appendChild(top);
    card.appendChild(element('p', info.description, 'muted'));

    if (info.options.length > 1) {
      const settings = element('div', undefined, 'controls');
      const choice = element('select');
      const optionLabel = element('label', '设置', 'field');
      info.options.forEach((label, option) => choice.appendChild(selectOption(label, option)));
      choice.value = step.option;
      optionLabel.appendChild(choice);
      settings.appendChild(optionLabel);
      let qualityField;
      if (step.kind === 'IMAGE') {
        qualityField = element('label', undefined, 'field');
        const label = element('span', '质量 ' + step.quality);
        const value = element('input');
        value.type = 'range';
        value.min = 1;
        value.max = 100;
        value.value = step.quality;
        value.addEventListener('input', () => {
          step.quality = Number(value.value);
          label.textContent = '质量 ' + step.quality;
        });
        value.addEventListener('change', commit);
        qualityField.appendChild(label);
        qualityField.appendChild(value);
        qualityField.hidden = step.option === 1;
        settings.appendChild(qualityField);
      }
      choice.addEventListener('change', () => {
        step.option = Number(choice.value);
        if (qualityField) qualityField.hidden = step.option === 1;
        commit();
      });
      card.appendChild(settings);
    }
    list.appendChild(card);
  });
  updateButtons();
}

function renderCatalog(data) {
  state.catalog = data.steps;
  state.templates = data.templates;
  state.limit = data.limit;
  const library = byId('library');
  library.textContent = '';
  data.steps.forEach(info => {
    library.appendChild(button('＋ ' + info.title, () => {
      if (state.steps.length >= state.limit) return;
      state.steps.push({ kind: info.id, option: 0, quality: 90 });
      commit();
      renderSteps();
      if (!compact.matches) showStep(state.steps.length - 1);
    }));
  });
  const select = byId('template');
  const remembered = select.value;
  select.textContent = '';
  const examples = element('optgroup');
  examples.label = '内置示例';
  builtins.forEach((template, index) => examples.appendChild(selectOption(template.name, 'builtin:' + index)));
  select.appendChild(examples);
  if (data.templates.length) {
    const saved = element('optgroup');
    saved.label = '我的模板';
    data.templates.forEach(name => saved.appendChild(selectOption(name, 'saved:' + name)));
    select.appendChild(saved);
  }
  if (Array.from(select.options).some(item => item.value === remembered)) select.value = remembered;
  templateDescription();
  renderSteps();
}

function templateDescription() {
  const choice = byId('template').value;
  const saved = choice.indexOf('saved:') === 0;
  const builtin = builtins[Number(choice.slice(8))];
  byId('delete-template').hidden = !saved;
  byId('template-description').textContent = saved ? '复用保存的步骤和参数，不会替换已选文件。' : (builtin ? builtin.text : '');
}

function loadTemplate() {
  const choice = byId('template').value;
  if (choice.indexOf('saved:') === 0) {
    send('loadTemplate', { key: choice.slice(6) });
    return;
  }
  const template = builtins[Number(choice.slice(8))];
  if (!template) return;
  const steps = template.steps.map(step => ({ kind: step[0], option: step[1], quality: 90 }));
  if (window.WorkflowHost) send('applyTemplate', { steps });
  else {
    state.steps = steps;
    renderSteps();
  }
}

window.workflowReceive = message => {
  const data = message.data;
  switch (message.event) {
    case 'theme': {
      const style = document.documentElement.style;
      ['background', 'text', 'secondary', 'surface', 'border', 'accent'].forEach(key => style.setProperty('--' + key, data[key]));
      style.setProperty('--on-accent', data.onAccent);
      style.setProperty('--radius', data.radius + 'px');
      style.setProperty('--glass', data.glass ? 'blur(14px)' : 'none');
      style.colorScheme = data.dark ? 'dark' : 'light';
      break;
    }
    case 'catalog': renderCatalog(data); break;
    case 'draft': state.steps = data; renderSteps(); break;
    case 'inputs': {
      state.count = data.count;
      byId('input-count').textContent = data.count > 0 ? '已选择 ' + data.count + ' 个文件' : '尚未选择文件';
      const names = byId('input-names');
      names.textContent = '';
      data.names.forEach(name => names.appendChild(element('li', name)));
      if (data.names.length && data.count > data.names.length) names.appendChild(element('li', '还有 ' + (data.count - data.names.length) + ' 个'));
      names.hidden = !data.names.length;
      updateButtons();
      break;
    }
    case 'run': {
      state.active = data.active;
      if (byId('run-detail').textContent !== data.detail) byId('run-detail').textContent = data.detail;
      const progress = byId('progress');
      progress.hidden = !data.active && data.percent < 0;
      if (data.percent < 0) progress.removeAttribute('value');
      else progress.value = data.percent;
      byId('export').hidden = !data.archive;
      byId('retry').hidden = !data.retry;
      byId('cancel').hidden = !data.active;
      updateButtons();
      break;
    }
  }
};

byId('template').addEventListener('change', templateDescription);
byId('load-template').addEventListener('click', loadTemplate);
byId('delete-template').addEventListener('click', () => send('deleteTemplate', { key: byId('template').value.slice(6) }));
function placeLibrary() {
  const library = byId('step-library');
  const inline = byId('inline-library');
  (compact.matches ? inline : byId('sidebar')).appendChild(library);
  inline.hidden = true;
  const trigger = byId('show-library');
  trigger.textContent = '添加步骤';
  if (compact.matches) trigger.setAttribute('aria-expanded', 'false');
  else trigger.removeAttribute('aria-expanded');
}
if (compact.addEventListener) compact.addEventListener('change', placeLibrary);
else compact.addListener(placeLibrary);
placeLibrary();
byId('show-library').addEventListener('click', () => {
  if (compact.matches) {
    const inline = byId('inline-library');
    inline.hidden = !inline.hidden;
    byId('show-library').textContent = inline.hidden ? '添加步骤' : '收起步骤库';
    byId('show-library').setAttribute('aria-expanded', String(!inline.hidden));
    if (inline.hidden) return;
  }
  const first = byId('library').querySelector('button:not(:disabled)');
  if (first) {
    first.closest('.panel').scrollIntoView({ block: 'start' });
    first.focus({ preventScroll: true });
  }
});
byId('save-template').addEventListener('submit', event => {
  event.preventDefault();
  commit();
  send('saveTemplate', { name: byId('template-name').value });
});
['back', 'pick', 'jobs', 'cancel', 'retry', 'export'].forEach(id => byId(id).addEventListener('click', () => send(id)));
byId('run').addEventListener('click', () => {
  commit();
  send('run');
  byId('result').scrollIntoView({ block: 'start' });
});
if (window.WorkflowHost) send('ready');
else {
  byId('preview-note').hidden = false;
  byId('pick').disabled = true;
  byId('jobs').disabled = true;
}
