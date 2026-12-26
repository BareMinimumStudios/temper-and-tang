"""Validate every shipped model, texture reference, face UV and display transform."""
from pathlib import Path
import json, math, struct

root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/temperandtang'
models={str(p.relative_to(assets/'models')).replace('\\','/').removesuffix('.json'):json.loads(p.read_text()) for p in (assets/'models').rglob('*.json')}
report=[]
def own(identifier,folder,suffix):
    if identifier.startswith('temperandtang:'):
        p=assets/folder/(identifier.split(':',1)[1]+suffix)
        assert p.is_file(),f'Missing {folder} reference: {identifier}'
def textures(name,seen=()):
    assert name not in seen,f'Parent cycle: {name}'
    m=models[name]; result={}
    parent=m.get('parent','')
    if parent.startswith('temperandtang:'):result.update(textures(parent.split(':',1)[1],seen+(name,)))
    result.update(m.get('textures',{}));return result
for name,m in models.items():
    own(m.get('parent',''),'models','.json')
    tex=textures(name)
    def resolve(value,seen=()):
        if value.startswith('#'):
            key=value[1:];assert key in tex,f'{name}: unbound texture {key}'
            assert key not in seen,f'{name}: texture alias cycle'
            return resolve(tex[key],seen+(key,))
        own(value,'textures','.png');return value
    for value in tex.values():resolve(value)
    bounds=[]
    for i,e in enumerate(m.get('elements',[])):
        lo=e['from'];hi=e['to'];assert len(lo)==len(hi)==3
        assert all(math.isfinite(v) and -16<=v<=32 for v in lo+hi),(name,i,'invalid element bounds')
        assert all(x<=y for x,y in zip(lo,hi)),(name,i,'inverted element')
        bounds.extend([lo,hi])
        rot=e.get('rotation',{})
        assert rot.get('angle',0) in (-45,-22.5,0,22.5,45),(name,i,'illegal element rotation')
        assert not rot or rot['axis'] in 'xyz'
        for direction,f in e['faces'].items():
            assert direction in ('up','down','north','south','east','west')
            resolve(f['texture'])
            uv=f.get('uv')
            assert uv is None or len(uv)==4 and all(math.isfinite(v) and 0<=v<=16 for v in uv),(name,i,'UV outside texture')
            assert f.get('rotation',0) in (0,90,180,270),(name,i,'illegal UV rotation')
    for context,display in m.get('display',{}).items():
        for key,values in display.items():
            assert len(values)==3 and all(math.isfinite(v) for v in values),(name,context,key)
        assert all(0<v<=4 for v in display.get('scale',[1,1,1])),(name,context,'invalid display scale')
    report.append({'model':name,'elements':len(m.get('elements',[])),'bounds':[[min(p[i] for p in bounds) for i in range(3)],[max(p[i] for p in bounds) for i in range(3)]] if bounds else None})
for p in (assets/'textures').rglob('*.png'):
    data=p.read_bytes();assert data[:8]==b'\x89PNG\r\n\x1a\n',p
    w,h=struct.unpack('>II',data[16:24]);assert w>0 and h>0,p
    meta=p.with_suffix('.png.mcmeta')
    if h>w:assert meta.exists(),f'Animated texture missing metadata: {p}'
out=root/'build/reports/model-audit.json';out.parent.mkdir(parents=True,exist_ok=True);out.write_text(json.dumps(report,indent=2))
print(f'Validated all {len(models)} models: parents, textures, UVs, element dimensions/rotations, and display sizing. Report: {out}')

visual_fields={'model','mesh','texture','item','block','anchor','tint','translucent','emissive','double_sided','glass','lit_as_block'}
def scene_nodes(nodes):
    for node in nodes:
        yield node
        yield from scene_nodes(node.get('children',[]))
for p in (assets/'diegesis/scenes').glob('*.json'):
    scene=json.loads(p.read_text())
    session=next(node for node in scene['nodes'] if node['id']=='workshop_session')
    assert any(n['id']=='folio' and n.get('pickable') is False for n in session['children']), (p.name, 'missing handbook painter')
    for node in scene_nodes(scene['nodes']):
        visual=node.get('visual',{})
        assert not set(visual)-visual_fields,(p.name,node['id'],'unknown visual fields',set(visual)-visual_fields)
        if 'model' in visual:
            own(visual['model'],'models','.json')
            if visual['model'].startswith('temperandtang:'):
                assert visual['model'].startswith('temperandtang:diegesis/'),(p.name,node['id'],'Scene model needs an auto-loaded diegesis alias or explicit model registration')
print('Validated every station visual schema and model reference.')

# Duplicate IDs make Diegesis reject an entire scene even when all references resolve.
for path in (assets/'diegesis/scenes').glob('*.json'):
    nodes=list(scene_nodes(json.loads(path.read_text())['nodes']))
    ids=[n['id']for n in nodes]
    assert len(ids)==len(set(ids)),f'Duplicate scene node ids: {path}'
print('Validated unique node identities in all station scenes.')

for path in (assets/'diegesis/scenes').glob('*.json'):
    for node in scene_nodes(json.loads(path.read_text())['nodes']):
        assert not set(node.get('output',{}))-{'output','display','size','count_facing'},(path,node['id'],'Unsupported output field')
print('Validated output bindings against the Diegesis output schema.')

# Only the moving door may differ between the focused forge and the world block.
from collections import Counter

def boxes(model, scale=(1, 1, 1), origin=(0, 0, 0)):
    return Counter(tuple(round(coord * scale[i] + origin[i], 6)
                         for side in ('from', 'to')
                         for i, coord in enumerate(element[side]))
                   for element in model['elements'])

for station in ('alloy_forge', 'nether_alloy_forge'):
    scene = json.loads((assets / ('diegesis/scenes/' + station + '.json')).read_text())
    nodes = {n['id']: n for n in scene_nodes(scene['nodes'])}
    transform = nodes['workshop_scale']
    assert nodes['furnace_body']['visual']['model'] == 'temperandtang:diegesis/' + station + '_body'
    assert models['item/' + station]['parent'] == 'temperandtang:diegesis/' + station + '_unscaled'
    world = boxes(models['block/' + station])
    focused = boxes(models['diegesis/' + station + '_body'], transform['scale'], transform['pos'])
    assert not (focused - world), (station, 'Missing forge body detail', focused - world)
    door = world - focused
    assert sum(door.values()) == len(models['diegesis/' + station + '_gate']['elements'])
    for x, y, z, right, top, back in door:
        assert 0 <= x < right <= 16 and 10 <= y < top <= 19 and 7.6 <= z < back <= 9, station
    assert 'visual' not in nodes['heat']
    assert {'door', 'hatch', 'firelight'} <= nodes.keys()
    for slot in ('stock', 'additive', 'fuel'):
        x, y, z = nodes[slot]['pos']
        assert nodes[slot]['slot']['slot'] == slot and 4 < x < 12 and 5 < y < 9 and 4 < z < 7.25, (station, slot)
        half_depth = nodes[slot]['slot']['item_size'] / 2
        front = transform['pos'][2] + transform['scale'][2] * (z - half_depth)
        assert front > max(box[5] for box in door), (station, slot, 'Item intersects closed grate')
        assert z + half_depth < 6.9, (station, slot, 'Item intersects fire')
    assert len({nodes[key]['pos'][0] for key in ('stock', 'additive', 'fuel')}) == 3
    assert nodes['result']['output']['display'] == 'flat' and nodes['result']['pos'][1] < 4
print('Verified forge shells, firebox inputs and grounded outputs.')

for name,model in models.items():
    if name.startswith('diegesis/materials/'):
        assert model['parent'].startswith('temperandtang:diegesis/')
        parent = models[model['parent'].split(':', 1)[1]]
        expected = {'metal','face','particle'}
        if 'remapped' in parent.get('textures', {}): expected.add('remapped')
        assert set(model['textures'])==expected,(name,'Invalid workpiece material atlas bindings')
print('Verified shared shaping geometry and metal-only material overrides.')
