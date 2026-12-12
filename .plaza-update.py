# -*- coding: utf-8 -*-
import json, io, os, hashlib

D = r'C:\mw-src\.plaza-repo'
VER = '2026-11-28.5'
TODAY = '2026-11-28'
HOME = 'https://space.bilibili.com/3537107870026208'
REL = 'https://github.com/151shi23/MinewaysMobile-Resources/releases/download/'
LIC = 'CC-BY-NC-SA-4.0'
LIC_NAME = 'CC BY-NC-SA 4.0 署名-非商业性使用-相同方式共享'
LIC_URL = 'https://creativecommons.org/licenses/by-nc-sa/4.0/deed.zh'


def load(n):
    with io.open(os.path.join(D, n), encoding='utf-8') as f:
        return json.load(f)


def save(n, o):
    p = os.path.join(D, n)
    with io.open(p, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(o, f, ensure_ascii=False, indent=2)
        f.write('\n')
    with open(p, 'rb') as f:
        return hashlib.sha256(f.read()).hexdigest()


def make_item(id_, title, summary, tags, tag, asset, size, sha, sub, anim):
    cover = REL + tag + '/' + id_.replace('zero-', 'zero-') + '.png'
    return {
        'id': id_,
        'source': 'official',
        'type': 'model',
        'category': 'cat-cross' if id_ == 'zero-street' else 'cat-bedrock-model',
        'subcategory': sub,
        'creator_id': 'zero-jiling',
        'title': title,
        'summary': summary,
        'author': 'ZERO寂零',
        'license': LIC,
        'license_name': LIC_NAME,
        'license_url': LIC_URL,
        'attribution': '作者：ZERO寂零 · 创作者主页：' + HOME + ' · ' + LIC_NAME,
        'third_party': False,
        'version': '1.0',
        'updated_at': TODAY,
        'tags': tags,
        'model': {
            'protocol': LIC,
            'protocol_name': LIC_NAME,
            'protocol_url': LIC_URL,
            'allow_commercial': False,
            'allow_modify': True,
            'require_credit': True,
            'credit': 'ZERO寂零',
            'usage': '原作者 ZERO寂零 入驻上传。禁止商业使用；转载/二创请署名「' + title + ' · ZERO寂零」并以相同协议（CC BY-NC-SA 4.0）共享。',
            'format': 'bbmodel',
            'software': 'Blockbench',
            'animations': anim,
        },
        'release_tag': tag,
        'file': {
            'asset_name': asset,
            'size': size,
            'sha256': sha,
            'mime': 'application/json',
        },
        'preview': {
            'cover': cover,
            'gallery': [cover],
            'kind': 'images',
        },
        'reviewed_at': TODAY,
    }


items_doc = load('items.json')
have = {it['id'] for it in items_doc['items']}

new_items = [
    make_item(
        'zero-street', '街头',
        'ZERO寂零 制作的 Blockbench 街区场景模型：暗色墙体、网格地面、街机与人物摆件，含 1 段动画。可直接导入 Blockbench 继续编辑，或作为地图/场景素材使用。',
        ['街头', '街区', '场景模型', 'Blockbench', '动画', 'ZERO寂零'],
        'res-model-zero-street-v1.0', 'zero-street.bbmodel', 553661,
        '0fe44b465d75768288ea867cefe9084c93f470a40499e9da8d25ca62688a3eb1',
        'cat-cross-model-map', 1),
    make_item(
        'zero-lighter', '打火机',
        'ZERO寂零 制作的 Blockbench 打火机道具模型：低面数、16×16 贴图，含开盖动画，适合第一人称手持或道具展示。',
        ['打火机', '道具模型', 'Blockbench', '动画', '低面数', 'ZERO寂零'],
        'res-model-zero-lighter-v1.0', 'zero-lighter.bbmodel', 12944,
        '054697ca6d8a55ceccf308bbfbab8af6e64cae7c90b64aec6b941b129f366661',
        'cat-bedrock-model-prop', 1),
    make_item(
        'zero-knife', '刀子',
        'ZERO寂零 制作的 Blockbench 刀子（短剑）武器模型：128×128 贴图、低面数，可直接导入 Blockbench 继续编辑或用于道具展示。',
        ['刀子', '短剑', '武器模型', '道具模型', 'Blockbench', 'ZERO寂零'],
        'res-model-zero-knife-v1.0', 'zero-knife.bbmodel', 6408,
        'e8b2fba160711ef29c14c5868602a6c20e774e20c05312252bde019229d67fb3',
        'cat-bedrock-model-prop', 0),
    # 红色光球：基岩粒子效果，不是模型，单独走自己的 release 与分类。
    {
        'id': 'zero-red-orb',
        'source': 'official',
        'type': 'other',
        'category': 'cat-bedrock-particle',
        'subcategory': 'cat-bedrock-particle-fx',
        'creator_id': 'zero-jiling',
        'title': '红色光球',
        'summary': 'ZERO寂零 制作的 Minecraft 基岩版粒子效果：球形发射器 + 加色混合材质，红白渐变持续发光光球，附带 16×16 贴图，可直接导入行为包使用。',
        'author': 'ZERO寂零',
        'license': LIC,
        'license_name': LIC_NAME,
        'license_url': LIC_URL,
        'attribution': '作者：ZERO寂零 · 创作者主页：' + HOME + ' · ' + LIC_NAME,
        'third_party': False,
        'version': '1.0',
        'updated_at': TODAY,
        'tags': ['红色光球', '粒子效果', '基岩粒子', '光球', 'Minecraft', 'ZERO寂零'],
        'release_tag': 'res-particle-zero-red-orb-v1.0',
        'file': {
            'asset_name': 'zero-red-orb.zip',
            'size': 1239,
            'sha256': 'df8c80ee29b6839f2230b9c94a095afbdcb0311b231f12ab9db09cb7e310605f',
            'mime': 'application/zip',
        },
        'preview': {
            'cover': REL + 'res-particle-zero-red-orb-v1.0/zero-red-orb.png',
            'gallery': [REL + 'res-particle-zero-red-orb-v1.0/zero-red-orb.png'],
            'kind': 'images',
        },
        'reviewed_at': TODAY,
    },
]

for it in new_items:
    if it['id'] not in have:
        items_doc['items'].append(it)

items_doc['catalog_version'] = VER
sha_items = save('items.json', items_doc)

creators_doc = load('creators.json')
if not any(c.get('id') == 'zero-jiling' for c in creators_doc['creators']):
    creators_doc['creators'].append({
        'id': 'zero-jiling',
        'name': 'ZERO寂零',
        'bio': 'Minecraft 模型 / 场景作者，B 站创作者',
        'homepage': HOME,
        'links': {'homepage': HOME, 'bilibili': HOME},
        'official': False,
    })
creators_doc['catalog_version'] = VER
sha_creators = save('creators.json', creators_doc)

search_doc = load('search.json')
if not any(c.get('id') == 'cat-bedrock-model-prop' for c in search_doc['categories']):
    # 插到「基岩模型」三个子分类之后，保持分类层级整齐
    idx = 0
    for i, c in enumerate(search_doc['categories']):
        if c.get('id') == 'cat-bedrock-model-anim':
            idx = i + 1
    search_doc['categories'].insert(idx, {
        'id': 'cat-bedrock-model-prop',
        'label': '道具模型',
        'level': 'small',
        'parent': 'cat-bedrock-model',
        'type': 'model',
        'tag': '道具模型',
    })
for cat in (
    {'id': 'cat-bedrock-particle', 'label': '基岩粒子', 'level': 'big', 'type': 'other'},
    {'id': 'cat-bedrock-particle-fx', 'label': '粒子效果', 'level': 'small',
     'parent': 'cat-bedrock-particle', 'type': 'other', 'tag': '粒子效果'},
):
    if not any(c.get('id') == cat['id'] for c in search_doc['categories']):
        search_doc['categories'].append(cat)
syn = search_doc.setdefault('synonyms', {})
syn.setdefault('道具模型', ['道具', 'prop', '物品模型'])
syn.setdefault('粒子效果', ['粒子', '特效', 'particle', '光球'])
ali = search_doc.setdefault('aliases', {})
ali['zero-street'] = ['街头', '街区', '场景', 'Street']
ali['zero-lighter'] = ['打火机', '火机', 'lighter']
ali['zero-knife'] = ['刀子', '短剑', '刀', 'knife']
ali['zero-red-orb'] = ['红色光球', '红球', '粒子', 'particle']
search_doc['catalog_version'] = VER
sha_search = save('search.json', search_doc)

hashes = {'items.json': sha_items, 'creators.json': sha_creators, 'search.json': sha_search}
for n in ('featured.json', 'collections.json', 'rankings.json'):
    doc = load(n)
    doc['catalog_version'] = VER
    hashes[n] = save(n, doc)

counts = {
    'items.json': len(items_doc['items']),
    'creators.json': len(creators_doc['creators']),
    'collections.json': len(load('collections.json')['collections']),
    'rankings.json': len(load('rankings.json')['rankings']),
}

catalog = load('catalog.json')
catalog['catalog_version'] = VER
catalog['updated_at'] = TODAY
for e in catalog['files']:
    n = e['name']
    if n in hashes:
        e['sha256'] = hashes[n]
        if n in counts:
            e['count'] = counts[n]
save('catalog.json', catalog)

print('done', VER)
for n, h in hashes.items():
    print(n, h, counts.get(n, ''))
