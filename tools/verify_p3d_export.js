/**
 * 离线验证 p3d_exporter.js：用最小 Blockbench 桩跑插件的 compile()，
 * 生成 .prisma 写到工作区，供 Python / Java P3DPack 解析。
 *
 * 用法：node tools/verify_p3d_export.js [out.prisma]
 */
'use strict';
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const root = path.resolve(__dirname, '..');
const plugin = path.join(root, 'app/src/main/assets/blockbench/plugins/p3d_exporter/p3d_exporter.js');
const out = process.argv[2] || path.join(root, 'tools/p3d-export-test.prisma');

// ---- 最小 Blockbench 桩
let codec = null;
const sandbox = {
	console,
	TextEncoder, TextDecoder, Uint8Array, ArrayBuffer, DataView, Blob, URL,
	Math, JSON, Object, Array, Number, String, Boolean, Map, Set, Error, Date,
	setTimeout, clearTimeout,
	crypto: require('crypto').webcrypto,
};
sandbox.window = sandbox;
sandbox.globalThis = sandbox;
sandbox.Codec = class Codec {
	constructor(id, opts) { this.id = id; Object.assign(this, opts); codec = this; }
};
sandbox.Codecs = {};
sandbox.exportCalls = [];
sandbox.Blockbench = {
	showQuickMessage() {},
	export(opts, cb) {
		sandbox.exportCalls.push(opts);
		if (!(opts.content instanceof Uint8Array)) throw new Error('content 不是 Uint8Array');
		if (opts.savetype !== 'buffer') throw new Error('savetype 必须是 buffer');
		if (cb) cb('Download/MinewaysMobile/test.prisma');
	},
};
sandbox.Project = {
	name: 'VerifyCube',
	texture_width: 16,
	texture_height: 16,
	elements: [{
		type: 'cube',
		from: [0, 0, 0],
		to: [1, 1, 1],
		uv: {},
		faces: {
			0: { uv: [[0, 0], [4, 0], [4, 4], [0, 4]] },
			1: { uv: [[4, 0], [8, 0], [8, 4], [4, 4]] },
			2: { uv: [[8, 0], [12, 0], [12, 4], [8, 4]] },
			3: { uv: [[12, 0], [16, 0], [16, 4], [12, 4]] },
			4: { uv: [[4, 4], [8, 4], [8, 8], [4, 8]] },
			5: { uv: [[8, 4], [12, 4], [12, 8], [8, 8]] },
		},
	}],
};
sandbox.document = { createElement: () => ({ click() {}, remove() {} }), body: { appendChild() {} } };

vm.createContext(sandbox);
vm.runInContext(fs.readFileSync(plugin, 'utf8'), sandbox, { filename: plugin });

if (!sandbox.P3DExport) throw new Error('插件没有暴露 P3DExport');
if (!codec || codec.id !== 'p3d_lossless') throw new Error('p3d_lossless 格式没有注册');

// 走内核导出路径（不是直接调 compile），验证 codec.export 的调用参数
codec.afterDownload = function () {};
codec.export({});
if (sandbox.exportCalls.length !== 1) throw new Error('codec.export 没有调用 Blockbench.export');
const call = sandbox.exportCalls[0];
console.log('Blockbench.export:', 'savetype=' + call.savetype, 'ext=' + call.extensions[0],
	'content=' + call.content.constructor.name, call.content.length + ' bytes');

const bytes = call.content;
fs.writeFileSync(out, Buffer.from(bytes));
console.log('wrote', out, bytes.length, 'bytes');
console.log('codec', codec.id, codec.name, codec.extension);
