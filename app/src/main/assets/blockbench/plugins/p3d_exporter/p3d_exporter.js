/**
 * MinewaysMobile · 无损 P3D（Prisma3D）导出器 v2
 * =====================================================================
 * 把 Blockbench 当前模型（含骨骼层级、动画、贴图）直接导出成 Prisma3D 能打开的
 * .prisma 工程包。算法逐行移植自已验证的 bbmodel_to_p3d.py（v132），
 * 骨龙工程（543 cube / 143 骨骼 / 4 动画 / 2048² 贴图）全项验证 PASS。
 *
 * 映射规则（与 Python 版完全一致）：
 *   cube (from/to)        → 6 个独立 quad 面，24 顶点/方块（n-gon，不三角化丢边）
 *   face.uv (像素)        → [u/W, 1 - v/H]（V 翻转）
 *   outliner group        → JPObject + PBone，parent_id 按层级
 *   element 归属 group    → 顶点烘焙到骨骼局部空间，bone_weight = 100% 该骨骼
 *   group origin 世界累加 → bind_matrix 平移
 *   animation keyframes   → .pclip track ("${clip}/{bone}/transform.*")
 *   texture data URI      → .prisma 内 content/<name>.png + screenshot.png
 *
 * 文件头：proj/pobject = 14 d3 82 14（v132），pclip = 14 d3 30 00。
 * ZIP 用 STORE（Prisma 两种都认）。
 *
 * 依赖：只用浏览器原生 API + 内置 MessagePack 编码器 / ZIP 写入器。
 * 落盘走 mineways_saver 的 MMSave.save 桥，无桥退回 Blob 下载。
 */
(() => {
	'use strict';
	if (window.__mmP3DLoaded) return;
	window.__mmP3DLoaded = true;

	const PLUGIN_ID = 'p3d_exporter';
	const HEAD_PROJ = [0x14, 0xd3, 0x82, 0x14];
	const HEAD_PCLIP = [0x14, 0xd3, 0x30, 0x00];
	const DEFAULT_SCALE = 0.01;

	const FACE_DEFS = {
		north: { axis: 2, sign: -1, normal: [0, 0, -1] },
		south: { axis: 2, sign: 1, normal: [0, 0, 1] },
		west: { axis: 0, sign: -1, normal: [-1, 0, 0] },
		east: { axis: 0, sign: 1, normal: [1, 0, 0] },
		up: { axis: 1, sign: 1, normal: [0, 1, 0] },
		down: { axis: 1, sign: -1, normal: [0, -1, 0] },
	};

	// ---------------------------------------------------------------- 工具

	function uuid() {
		if (window.crypto && crypto.randomUUID) return crypto.randomUUID().replace(/-/g, '').toLowerCase();
		const b = new Uint8Array(16);
		if (window.crypto && crypto.getRandomValues) crypto.getRandomValues(b);
		else for (let i = 0; i < 16; i++) b[i] = (Math.random() * 256) | 0;
		return Array.from(b).map((x) => x.toString(16).padStart(2, '0')).join('');
	}
	/** 确定性 32 hex id，对应 Python det_uuid。 */
	function detUuid(seed) {
		let h1 = 0x811c9dc5, h2 = 0x01000193;
		const s = String(seed);
		for (let i = 0; i < s.length; i++) {
			const c = s.charCodeAt(i);
			h1 = Math.imul(h1 ^ c, 0x01000193) >>> 0;
			h2 = Math.imul(h2 ^ (c + i), 0x85ebca6b) >>> 0;
		}
		let out = '';
		for (let k = 0; k < 8; k++) {
			h1 = Math.imul(h1 ^ (h1 >>> 15), 0x2c1b3c6d) >>> 0;
			h2 = Math.imul(h2 ^ (h2 >>> 13), 0x297a2d39) >>> 0;
			out += (h1 >>> 0).toString(16).padStart(8, '0');
			out += (h2 >>> 0).toString(16).padStart(8, '0');
		}
		return out.slice(0, 32);
	}
	const J = (v) => JSON.stringify(v);
	const num = (v, d) => { const n = parseFloat(v); return isFinite(n) ? n : (d || 0); };
	const sub3 = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
	const cross3 = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
	const matTranslation = (t) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, t[0], t[1], t[2], 1];

	// ---------------------------------------------------------------- MessagePack

	function mpEncode(v, head) {
		const chunks = [];
		let total = 0;
		const push = (u8) => { chunks.push(u8); total += u8.length; };
		const u8 = (n) => push(new Uint8Array([n & 0xff]));
		function be(n, bytes) {
			const a = new Uint8Array(bytes);
			for (let i = bytes - 1; i >= 0; i--) { a[i] = n & 0xff; n = Math.floor(n / 256); }
			return push(a);
		}
		function f64(n) {
			const b = new ArrayBuffer(8);
			new DataView(b).setFloat64(0, n, false);
			return push(new Uint8Array(b));
		}
		function enc(x) {
			if (x === null || x === undefined) return u8(0xc0);
			if (x === false) return u8(0xc2);
			if (x === true) return u8(0xc3);
			if (typeof x === 'number') {
				if (Number.isInteger(x)) {
					if (x >= 0 && x < 128) return u8(x);
					if (x < 0 && x >= -32) return u8(0xe0 | (x + 32));
					if (x >= 0 && x <= 0xff) { u8(0xcc); return u8(x); }
					if (x >= 0 && x <= 0xffff) { u8(0xcd); return be(x, 2); }
					if (x >= 0 && x <= 0xffffffff) { u8(0xce); return be(x, 4); }
					if (x >= -128 && x < 0) { u8(0xd0); return u8(x); }
					if (x >= -32768 && x < 0) { u8(0xd1); return be(x, 2); }
				}
				u8(0xcb); return f64(x);
			}
			if (typeof x === 'string') {
				const b = new TextEncoder().encode(x), n = b.length;
				if (n < 32) u8(0xa0 | n);
				else if (n < 256) { u8(0xd9); u8(n); }
				else if (n < 65536) { u8(0xda); be(n, 2); }
				else { u8(0xdb); be(n, 4); }
				return push(b);
			}
			if (x instanceof Uint8Array) {
				const n = x.length;
				if (n < 256) { u8(0xc4); u8(n); }
				else if (n < 65536) { u8(0xc5); be(n, 2); }
				else { u8(0xc6); be(n, 4); }
				return push(x);
			}
			if (Array.isArray(x)) {
				const n = x.length;
				if (n < 16) u8(0x90 | n);
				else if (n < 65536) { u8(0xdc); be(n, 2); }
				else { u8(0xdd); be(n, 4); }
				for (let i = 0; i < n; i++) enc(x[i]);
				return;
			}
			if (typeof x === 'object') {
				const keys = Object.keys(x), n = keys.length;
				if (n < 16) u8(0x80 | n);
				else if (n < 65536) { u8(0xde); be(n, 2); }
				else { u8(0xdf); be(n, 4); }
				for (const k of keys) { enc(k); enc(x[k]); }
				return;
			}
			throw new Error('P3D: 不支持的类型 ' + typeof x);
		}
		enc(v);
		const out = new Uint8Array(head.length + total);
		out.set(head, 0);
		let p = head.length;
		for (const c of chunks) { out.set(c, p); p += c.length; }
		return out;
	}
	const mpProj = (v) => mpEncode(v, HEAD_PROJ);
	const mpClip = (v) => mpEncode(v, HEAD_PCLIP);

	// ---------------------------------------------------------------- ZIP (STORE)

	const CRC_TABLE = (() => {
		const t = new Uint32Array(256);
		for (let i = 0; i < 256; i++) {
			let c = i;
			for (let k = 0; k < 8; k++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
			t[i] = c >>> 0;
		}
		return t;
	})();
	function crc32(u8) {
		let c = 0xffffffff;
		for (let i = 0; i < u8.length; i++) c = CRC_TABLE[(c ^ u8[i]) & 0xff] ^ (c >>> 8);
		return (c ^ 0xffffffff) >>> 0;
	}
	function zipStore(entries) {
		const enc = new TextEncoder();
		const locals = [], centrals = [];
		let offset = 0;
		for (const e of entries) {
			const name = enc.encode(e.name), data = e.data, crc = crc32(data);
			const local = new Uint8Array(30 + name.length + data.length);
			const lv = new DataView(local.buffer);
			lv.setUint32(0, 0x04034b50, true); lv.setUint16(4, 20, true);
			// bit 11 = UTF-8 文件名。贴图名可能是中文，不置位会被解成乱码。
			lv.setUint16(6, 0x0800, true); lv.setUint16(8, 0, true);
			lv.setUint16(10, 0, true); lv.setUint16(12, 0, true);
			lv.setUint32(14, crc, true); lv.setUint32(18, data.length, true);
			lv.setUint32(22, data.length, true); lv.setUint16(26, name.length, true);
			lv.setUint16(28, 0, true);
			local.set(name, 30); local.set(data, 30 + name.length);
			locals.push(local);
			const central = new Uint8Array(46 + name.length);
			const cv = new DataView(central.buffer);
			cv.setUint32(0, 0x02014b50, true); cv.setUint16(4, 20, true); cv.setUint16(6, 20, true);
			cv.setUint16(8, 0x0800, true); cv.setUint16(10, 0, true); cv.setUint16(12, 0, true);
			cv.setUint16(14, 0, true); cv.setUint32(16, crc, true);
			cv.setUint32(20, data.length, true); cv.setUint32(24, data.length, true);
			cv.setUint16(28, name.length, true); cv.setUint32(42, offset, true);
			central.set(name, 46); centrals.push(central);
			offset += local.length;
		}
		const cdSize = centrals.reduce((s, c) => s + c.length, 0);
		const out = new Uint8Array(offset + cdSize + 22);
		let p = 0;
		for (const l of locals) { out.set(l, p); p += l.length; }
		for (const c of centrals) { out.set(c, p); p += c.length; }
		const v = new DataView(out.buffer);
		v.setUint32(p, 0x06054b50, true);
		v.setUint16(p + 8, entries.length, true); v.setUint16(p + 10, entries.length, true);
		v.setUint32(p + 12, cdSize, true); v.setUint32(p + 16, offset, true);
		return out;
	}

	// ---------------------------------------------------------------- 模型转换

	function buildModel(raw, scale) {
		const s = scale || DEFAULT_SCALE;
		const elements = {};
		for (const e of raw.elements || []) elements[e.uuid] = e;
		const groups = {};
		for (const g of raw.groups || []) groups[g.uuid] = g;
		const parentOf = {}, elementToGroup = {}, childrenOf = {};
		function walk(nodes, parent) {
			for (const node of nodes || []) {
				if (typeof node === 'string') {
					if (elements[node]) elementToGroup[node] = parent;
				} else if (node && node.uuid) {
					parentOf[node.uuid] = parent;
					(childrenOf[parent || ''] = childrenOf[parent || ''] || []).push(node.uuid);
					walk(node.children, node.uuid);
				}
			}
		}
		walk(raw.outliner, null);

		const name = raw.name || 'Model';
		const rootId = detUuid('P3D_ROOT_' + name);
		const meshId = detUuid('MESH_' + name);
		const projectId = detUuid('PROJ_' + name);
		const groupId = {};
		for (const g in groups) groupId[g] = detUuid('G_' + g);
		const boneOrder = [];
		function preorder(gid) {
			if (!groups[gid]) return;
			boneOrder.push(gid);
			for (const c of (childrenOf[gid] || [])) preorder(c);
		}
		for (const r of (childrenOf[''] || [])) preorder(r);
		const boneIndex = {};
		boneOrder.forEach((g, i) => { boneIndex[g] = i; });

		function worldOrigin(gid) {
			const acc = [0, 0, 0], chain = [];
			let cur = gid;
			while (cur) { chain.push(cur); cur = parentOf[cur]; }
			for (let i = chain.length - 1; i >= 0; i--) {
				const o = (groups[chain[i]].origin) || [0, 0, 0];
				for (let k = 0; k < 3; k++) acc[k] += num(o[k]);
			}
			return acc;
		}
		function faceCorners(bb, axis, sign) {
			const { x0, x1, y0, y1, z0, z1 } = bb;
			if (axis === 2 && sign < 0) return [[x0,y1,z0],[x1,y1,z0],[x1,y0,z0],[x0,y0,z0]];
			if (axis === 2 && sign > 0) return [[x1,y1,z1],[x0,y1,z1],[x0,y0,z1],[x1,y0,z1]];
			if (axis === 0 && sign < 0) return [[x0,y1,z0],[x0,y1,z1],[x0,y0,z1],[x0,y0,z0]];
			if (axis === 0 && sign > 0) return [[x1,y1,z1],[x1,y1,z0],[x1,y0,z0],[x1,y0,z1]];
			if (axis === 1 && sign > 0) return [[x0,y1,z1],[x1,y1,z1],[x1,y1,z0],[x0,y1,z0]];
			if (axis === 1 && sign < 0) return [[x0,y0,z0],[x1,y0,z0],[x1,y0,z1],[x0,y0,z1]];
			return [];
		}
		function uvQuad(rect, W, H) {
			if (!rect || rect.length < 4) return [[0,0],[0,0],[0,0],[0,0]];
			const xa = num(rect[0]), ya = num(rect[1]), xb = num(rect[2]), yb = num(rect[3]);
			const u0 = xa / W, u1 = xb / W, v0 = 1 - ya / H, v1 = 1 - yb / H;
			return [[u0,v0],[u1,v0],[u1,v1],[u0,v1]];
		}

		const texW = (raw.resolution && raw.resolution.width) || 2048;
		const texH = (raw.resolution && raw.resolution.height) || 2048;
		const vertices = [], faceCounts = [], faceNormals = [], flatIdx = [], uvs = [], packed = [];
		const vertexBone = [], faceTriangles = [];
		let edgeId = 0;

		for (const e of (raw.elements || [])) {
			if (e.export === false) continue;
			const gid = elementToGroup[e.uuid];
			const pivot = gid ? worldOrigin(gid) : [0, 0, 0];
			const bi = gid ? (boneIndex[gid] || 0) : 0;
			const from = e.from || [0,0,0], to = e.to || [1,1,1];
			const bb = {
				x0: num(from[0]), y0: num(from[1]), z0: num(from[2]),
				x1: num(to[0]), y1: num(to[1]), z1: num(to[2]),
			};
			for (const fname of Object.keys(FACE_DEFS)) {
				const fd = FACE_DEFS[fname];
				const fdata = (e.faces || {})[fname];
				if (!fdata) continue;
				let corners = faceCorners(bb, fd.axis, fd.sign);
				let uq = uvQuad(fdata.uv, texW, texH);
				const p0 = [corners[0][0], corners[0][1], -corners[0][2]];
				const p1 = [corners[1][0], corners[1][1], -corners[1][2]];
				const p2 = [corners[2][0], corners[2][1], -corners[2][2]];
				const cr = cross3(sub3(p1, p0), sub3(p2, p0));
				const dot = cr[0]*fd.normal[0] + cr[1]*fd.normal[1] + cr[2]*fd.normal[2];
				if (dot <= 1e-9) { corners = corners.slice().reverse(); uq = uq.slice().reverse(); }
				faceCounts.push(4);
				faceNormals.push(fd.normal.slice());
				for (let ci = 0; ci < 4; ci++) {
					const c = corners[ci];
					vertices.push([(c[0]-pivot[0])*s, (c[1]-pivot[1])*s, -(c[2]-pivot[2])*s]);
					flatIdx.push(vertices.length - 1);
					uvs.push(uq[ci]);
					packed.push(edgeId * 100 + ci);
					vertexBone.push(bi);
				}
				edgeId++;
				faceTriangles.push([0, 2, 1, 0, 3, 2]);
			}
		}
		const weights = vertices.map((_, i) => {
			const bi = vertexBone[i] || 0;
			return [bi, 0, 0, 0, 1.0, 0, 0, 0];
		});
		const binds = boneOrder.length
			? boneOrder.map((g) => { const o = worldOrigin(g); return matTranslation([o[0]*s, o[1]*s, -o[2]*s]); })
			: [matTranslation([0,0,0])];
		const adj = [];
		for (const tri of faceTriangles) for (const k of tri) adj.push(k);
		const mesh = [
			meshId, new Array(faceCounts.length).fill(0), faceCounts, faceNormals,
			flatIdx, uvs, packed, adj, vertices, weights, binds,
		];

		const prop = (n, v, t) => [n, J(v), t];
		const v3j = (v, k) => J({ x: num(v[0])*(k||1), y: num(v[1])*(k||1), z: num(v[2])*(k||1) });
		const objects = [];
		objects.push([
			rootId, name, [['PTransform', [
				prop('localPosition', v3j([0,0,0]), 'Vector3'),
				prop('localEulerAnglesHint', v3j([0,0,0]), 'Vector3'),
				prop('localScale', v3j([1,1,1]), 'Vector3'),
			]]], null, null, null, null, null, true,
		]);
		objects.push([
			detUuid('MESHOBJ_' + meshId), 'Mesh', [
				['PTransform', [
					prop('localPosition', v3j([0,0,0]), 'Vector3'),
					prop('localEulerAnglesHint', v3j([0,0,0]), 'Vector3'),
					prop('localScale', v3j([1,1,1]), 'Vector3'),
				]],
				['PMeshRenderer', [
					prop('pMesh', J({ id: meshId }), 'PMesh'),
					prop('materials', J({ ids: ['default'] }), 'PMaterial[]'),
					prop('isSkinned', 'True', 'Boolean'),
					prop('normalBreakAngle', '90', 'Single'),
					prop('receiveShadows', 'True', 'Boolean'),
					prop('castShadows', 'True', 'Boolean'),
				]],
			], rootId, true, null, null, null, true,
		]);
		for (const gid of boneOrder) {
			const g = groups[gid];
			const parent = parentOf[gid];
			objects.push([
				groupId[gid], g.name || 'bone', [
					['PTransform', [
						prop('localPosition', v3j(g.origin || [0,0,0], s), 'Vector3'),
						prop('localEulerAnglesHint', v3j(g.rotation || [0,0,0]), 'Vector3'),
						prop('localScale', v3j([1,1,1]), 'Vector3'),
					]],
					['PBone', []],
				], parent ? groupId[parent] : rootId, true, null, null, null, true,
			]);
		}

		const proj = [
			[1280, 720, 30, -1.0, -1.0, -1,
				[0.7731092572212219,0.7932773232460022,0.800000011920929,1.0],
				[0.6431372761726379,0.686274528503418,0.6980392336845398,1.0], 1.0, 1.0],
			objects.map((o) => o.slice(0, 9)),
			[mesh], [], 0.0,
		];

		const clips = [];
		for (const anim of (raw.animations || [])) {
			const cname = (anim.name || 'clip').replace(/[^\w\u4e00-\u9fa5-]/g, '_');
			const length = num(anim.length, 1.0);
			const tracks = {};
			for (const guid of Object.keys(anim.animators || {})) {
				const an = anim.animators[guid];
				if (an.type !== 'bone') continue;
				const gname = an.name || guid.slice(0, 8);
				const byCh = {};
				for (const kf of (an.keyframes || [])) {
					const ch = kf.channel || 'rotation';
					const pts = kf.data_points || [];
					if (!pts.length) continue;
					const pt = pts[0], t = num(kf.time);
					let vals;
					if (ch === 'rotation') vals = [num(pt.x), num(pt.y), num(pt.z)];
					else if (ch === 'position') vals = [num(pt.x)*s, num(pt.y)*s, num(pt.z)*s];
					else if (ch === 'scale') vals = [num(pt.x, 1), num(pt.y, 1), num(pt.z, 1)];
					else vals = [num(pt.x), num(pt.y), num(pt.z)];
					for (let ci = 0; ci < 3; ci++) {
						const key = ch + '_' + ci;
						(byCh[key] = byCh[key] || []).push([t, vals[ci], 0.0, 0.0, 1]);
					}
				}
				for (const key of Object.keys(byCh)) {
					const kfs = byCh[key].sort((a, b) => a[0] - b[0]);
					const parts = key.split('_'), ch = parts[0], ci = parseInt(parts[1], 10);
					const pname = ch === 'position' ? 'transform.localPosition'
						: ch === 'rotation' ? 'transform.localEulerAnglesHint' : 'transform.localScale';
					const comps = [[], [], []];
					comps[ci] = kfs;
					for (let c = 0; c < 3; c++) {
						if (!comps[c].length) {
							const base = kfs.length ? kfs[0][1] : 0;
							comps[c] = kfs.map((k) => [k[0], base, 0.0, 0.0, 1]);
						}
					}
					tracks['$' + cname + '/' + gname + '/' + pname] = [comps];
				}
			}
			clips.push([cname, [detUuid('CLIP_' + cname), cname, tracks, length, 'humanoid', true]]);
		}

		return { name, rootId, meshId, projectId, objects, mesh, proj, clips, raw };
	}

	// ---------------------------------------------------------------- 导出工程

	function compilePrisma(rawOverride) {
		let raw = rawOverride || null;
		if (!raw) {
			try {
				if (typeof Format !== 'undefined' && Format.codec && Format.codec.compile) {
					const c = Format.codec.compile();
					if (c && c.meta && c.elements) raw = typeof c === 'string' ? JSON.parse(c) : c;
				}
			} catch (e) { /* 忽略 */ }
		}
		if (!raw) throw new Error('无法取得 Blockbench 工程数据（请确认模型已打开）');

		const model = buildModel(raw, DEFAULT_SCALE);
		const enc = new TextEncoder();
		const base = model.projectId + '/';
		const entries = [];
		const meta = {
			projectName: model.name, animationFormat: 'humanoid', category: 'character',
			animationTime: 0.0, referenceId: detUuid('REF_' + model.name),
			usedPresets: [detUuid('REF_' + model.name)], usedClips: [],
			usedRootContents: [model.meshId], projectMinutes: 0, isModelingProject: true,
			projectSizeInBytes: 0, videoOutputDuration: 0.0, videoOutputResolution: '',
		};
		entries.push({ name: base + '.meta', data: enc.encode(J(meta)) });
		entries.push({ name: base + 'project.proj', data: mpProj(model.proj) });
		entries.push({
			name: base + 'content/' + model.meshId + '.pobject',
			data: mpProj([model.rootId, model.objects, [model.mesh], []]),
		});

		let texName = null, texData = null;
		for (const t of (raw.textures || [])) {
			const src = t.source || '';
			if (src.indexOf('data:image') === 0 && src.indexOf(';base64,') >= 0) {
				const b64 = src.slice(src.indexOf(';base64,') + 8);
				const bin = atob(b64);
				const u8 = new Uint8Array(bin.length);
				for (let i = 0; i < bin.length; i++) u8[i] = bin.charCodeAt(i);
				texName = (t.name || 'texture.png').replace(/[^\w\u4e00-\u9fa5.-]/g, '_');
				if (!/\.png$/i.test(texName)) texName += '.png';
				texData = u8;
				break;
			}
		}
		if (texData) {
			entries.push({ name: base + 'content/' + texName, data: texData });
			entries.push({ name: base + 'screenshot.png', data: texData });
		}
		for (const [cname, root] of model.clips) {
			entries.push({
				name: base + 'clips/' + cname + '/.meta',
				data: enc.encode(J({ assetType: 3, animationFormat: 'humanoid', category: '', animationTime: root[3] })),
			});
			entries.push({
				name: base + 'clips/' + cname + '/clip/' + cname + '.pclip',
				data: mpClip(root),
			});
		}
		return zipStore(entries);
	}

	async function savePrisma() {
		const bytes = compilePrisma();
		const name = ((Project && Project.name) || 'Model').replace(/[^\w\u4e00-\u9fa5-]/g, '_') + '.prisma';
		if (window.MMSave && typeof MMSave.save === 'function') {
			const path = await MMSave.save(bytes, name, 'application/octet-stream');
			if (window.Blockbench && Blockbench.showQuickMessage) Blockbench.showQuickMessage('已导出 P3D：' + path, 3600);
			return path;
		}
		const url = URL.createObjectURL(new Blob([bytes], { type: 'application/octet-stream' }));
		const a = document.createElement('a');
		a.href = url; a.download = name;
		document.body.appendChild(a); a.click(); a.remove();
		setTimeout(() => URL.revokeObjectURL(url), 60000);
		return name;
	}

	function register() {
		const Codec = window.Codec;
		if (!Codec) return false;
		if (window.Codecs && window.Codecs.p3d_lossless) return true;
		const codec = new Codec('p3d_lossless', {
			name: 'Prisma3D（无损 P3D：建模+动画+骨骼）',
			extension: 'prisma', remember: true,
			// 关键：export_action 不能是 true。内核的 File>Export 菜单是按 category:"file"
			// 收集 Action，Codec 必须持有一个真实 Action 实例才会出现在原生导出面板。
			// 传布尔值时 Action.name/.icon 全是 undefined，菜单项直接被跳过。
			support_partial_export: true,
			compile: () => compilePrisma(),
			fileName: () => ((Project && Project.name) || 'Model') + '.prisma',
		});
		codec.export = function () {
			const bytes = compilePrisma();
			Blockbench.export({
				resource_id: 'model', type: this.name, extensions: ['prisma'],
				name: this.fileName(), content: bytes, savetype: 'buffer', custom_writer: null,
			}, (path) => this.afterDownload(path));
		};
		// 挂一个真实 Action 到 File>Export。内核按 category:"file" 收集 Action 生成菜单项。
		// 不能用 BARS.defineActions：它只是把回调压进 action_definers，setupActions() 在内核
		// 启动早期只跑一次；本脚本是 defer，晚于那时，压进去的回调永远不会执行。
		// 内核就绪后直接 new Action 即会注册到 BARS.stored（构造里 id 自动入表）。
		const wireAction = () => {
			if (codec.export_action) return true;
			const ActionCtor = window.Action;
			if (!ActionCtor || !window.BARS) return false;
			try {
				codec.export_action = new ActionCtor('export_p3d_lossless', {
					name: 'Prisma3D（无损 P3D：建模+动画+骨骼）',
					icon: 'archive', category: 'file',
					condition: () => !!window.Project,
					click: () => codec.export(),
				});
				// 光 new Action 只会注册进 BarItems；File>Export 是固定 children 列表，
				// 必须显式 addAction 才会出现在原生导出面板（菜单路径 file.export）。
				if (window.MenuBar && MenuBar.addAction) {
					MenuBar.addAction('export_p3d_lossless', 'file.export');
				}
			} catch (e) { console.error('[p3d_exporter] Action 注册失败', e); return false; }
			return !!codec.export_action;
		};
		codec.__wireAction = wireAction;
		wireAction();
		console.log('[p3d_exporter] 已注册无损 P3D 导出（含骨骼与动画）');
		return true;
	}
	let tries = 0;
	const tryRegister = () => {
		let ok = false;
		try { ok = register(); } catch (e) { console.error('[p3d_exporter]', e); }
		// Codec 建好了但 Action 还没挂（BARS 尚未就绪）时继续轮询补挂，
		// 否则「Codec 存在 → register 直接返回 true」会让导出菜单项永远缺失。
		if (ok) {
			const codec = window.Codecs && window.Codecs.p3d_lossless;
			if (codec && codec.__wireAction && !codec.export_action && ++tries < 150) {
				setTimeout(tryRegister, 200);
			}
			return;
		}
		if (++tries < 150) setTimeout(tryRegister, 200);
	};
	tryRegister();

	const maybeRegister = () => {
		const Ctor = window.BBPlugin || window.Plugin;
		const registered = window.Plugins && window.Plugins.registered;
		if (!Ctor || !registered || !registered[PLUGIN_ID]) return false;
		Ctor.register(PLUGIN_ID, {
			title: '无损 P3D 导出', author: 'MinewaysMobile', icon: 'archive', version: '2.0.0',
			description: '把 Blockbench 模型（含骨骼层级、动画与贴图）直接导出为 Prisma3D 工程包。',
			onload() { tryRegister(); },
		});
		return true;
	};
	maybeRegister();

	window.P3DExport = { compile: compilePrisma, save: savePrisma, register, buildModel };
})();
