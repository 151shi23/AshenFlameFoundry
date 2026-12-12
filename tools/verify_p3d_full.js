/**
 * 用真实 .bbmodel 验证 P3D 导出插件（含建模 + 骨骼 + 动画 + 贴图）。
 * 用法：node tools/verify_p3d_full.js "<input.bbmodel>" "<out.prisma>"
 */
'use strict';
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const root = path.resolve(__dirname, '..');
const plugin = path.join(root, 'app/src/main/assets/blockbench/plugins/p3d_exporter/p3d_exporter.js');
const input = process.argv[2];
const out = process.argv[3] || path.join(root, 'tools/p3d-full-test.prisma');
if (!input) throw new Error('需要输入 .bbmodel 路径');

const raw = JSON.parse(fs.readFileSync(input, 'utf8'));
let codec = null;
const sandbox = {
	console, TextEncoder, TextDecoder, Uint8Array, ArrayBuffer, DataView, Blob, URL,
	Math, JSON, Object, Array, Number, String, Boolean, Map, Set, Error, Date,
	setTimeout, clearTimeout,
	crypto: require('crypto').webcrypto,
	atob: (s) => Buffer.from(s, 'base64').toString('binary'),
	btoa: (s) => Buffer.from(s, 'binary').toString('base64'),
};
sandbox.window = sandbox;
sandbox.globalThis = sandbox;
sandbox.Codec = class { constructor(id, opts) { this.id = id; Object.assign(this, opts); codec = this; } };
sandbox.Codecs = {};
sandbox.Blockbench = { showQuickMessage() {}, export() {} };
sandbox.Project = { name: raw.name || 'Model' };
sandbox.document = { createElement: () => ({ click() {}, remove() {} }), body: { appendChild() {} } };

vm.createContext(sandbox);
vm.runInContext(fs.readFileSync(plugin, 'utf8'), sandbox, { filename: plugin });
if (!sandbox.P3DExport) throw new Error('插件没有暴露 P3DExport');

const model = sandbox.P3DExport.buildModel(raw, 0.01);
console.log('模型:', raw.name, '| cubes', (raw.elements || []).length,
	'| bones', model.mesh[10].length, '| faces', model.mesh[2].length,
	'| verts', model.mesh[8].length, '| clips', model.clips.length,
	'| textures', (raw.textures || []).length);

const bytes = sandbox.P3DExport.compile(raw);
fs.writeFileSync(out, Buffer.from(bytes));
console.log('wrote', out, bytes.length, 'bytes');
