"""Independent offline checks of shipped data, generated NBT, localization and archive contents."""
from pathlib import Path
import json, gzip, struct, re, sys, zipfile
ROOT=Path(__file__).resolve().parents[1];R=ROOT/'src/main/resources';checks=0
def check(ok,msg):
    global checks;checks+=1
    if not ok: raise AssertionError(msg)
def readnbt(path):
    raw=gzip.decompress(path.read_bytes());offset=0
    def take(n):
        nonlocal offset
        x=raw[offset:offset+n];offset+=n;return x
    def text():return take(struct.unpack('>H',take(2))[0]).decode('utf-8')
    def val(t):
        if t==3:return struct.unpack('>i',take(4))[0]
        if t==8:return text()
        if t==9:
            subtype=take(1)[0];count=struct.unpack('>i',take(4))[0]
            return [val(subtype) for _ in range(count)]
        if t==10:
            d={}
            while True:
                tag=take(1)[0]
                if tag==0:return d
                key=text();d[key]=val(tag)
        raise AssertionError('unsupported NBT tag '+str(t))
    check(take(1)==b'\x0a','compound root');text();result=val(10)
    check(offset==len(raw),'complete NBT parse');return result
for p in R.rglob('*.json'):
    json.loads(p.read_text(encoding='utf-8'));check(True,'JSON '+str(p))
ko=json.loads((R/'assets/whileaway/lang/ko_kr.json').read_text(encoding='utf-8'))
en=json.loads((R/'assets/whileaway/lang/en_us.json').read_text(encoding='utf-8'))
check(ko.keys()==en.keys(),'language parity')
for key in ('record.whileaway.warning.3','story.whileaway.rail_survey.station_trail'):
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(key in data and len(data[key].strip())>60,
              'non-kit discovery hint '+lang+':'+key)

for suffix in ('first_sign','instructions','recorded','repeat','summary','state.none','state.off','state.on','state.both','compare'):
    key='story.whileaway.rail_survey.lamp.'+suffix
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(key in data and bool(data[key].strip()),'lamp observation '+lang+':'+key)

for lang,data in (('ko_kr',ko),('en_us',en)):
    check(bool(data.get('story.whileaway.rail_survey.passage_echo','').strip()), 'passage echo text '+lang)

vanilla=None
for p in (ROOT/'src/main/java').rglob('*.java'):
    for key in re.findall(r'Component\.translatable\("([a-zA-Z0-9_.]+)"',p.read_text(encoding='utf-8')):
        if key.endswith('.'):continue
        if key in ko:
            check(True,'mod language key '+key)
        elif 'whileaway' in key:
            check(False,'missing language key '+key)
        else:
            if vanilla is None:
                resource_jar=next((ROOT/'build/moddev/artifacts').glob('*client-extra-aka-minecraft-resources.jar'))
                with zipfile.ZipFile(resource_jar) as native:vanilla=json.loads(native.read('assets/minecraft/lang/en_us.json'))
            check(key in vanilla,'missing native language key '+key)
sounds=json.loads((R/'assets/whileaway/sounds.json').read_text())
for name,event in sounds.items():
    check(event['subtitle'] in ko,'sound subtitle '+name)
    for sample in event['sounds']:
        p=R/('assets/'+sample['name'].replace(':','/sounds/')+'.ogg')
        check(p.is_file() and p.stat().st_size>4000,'OGG present '+name)
        check(p.read_bytes().startswith(b'OggS'),'OGG magic '+name)
station=readnbt(R/'data/whileaway/structure/abandoned_station.nbt')
check(station['size']==[19,10,19],'station extent')
palette=station['palette'];placed={}
for b in station['blocks']:
    check(all(0<=b['pos'][i]<station['size'][i] for i in range(3)),'block in bounds')
    check(0<=b['state']<len(palette),'palette index')
    placed[tuple(b['pos'])]=palette[b['state']]['Name']
for p,name in [((6,1,9),'station_anchor'),((8,1,6),'signal_relay'),((3,1,6),'warning_note'),((3,1,11),'evacuation_note'),((8,1,13),'personal_note')]:
    check(placed[p]=='whileaway:'+name,'story object '+name)
for p in [(5,1,3),(6,1,3),(5,2,3),(6,2,3)]:check(placed[p]=='minecraft:air','entry is open')
archive=readnbt(R/'data/whileaway/structure/dispatch_archive.nbt')
check(archive['size']==[13,8,13] and not archive['entities'],'archive extent')
ar={}
for b in archive['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<archive['size'][i] for i in range(3)),'archive bounds')
    check(p not in ar and 0<=b['state']<len(archive['palette']),'archive unique cell')
    ar[p]=(archive['palette'][b['state']],b.get('nbt'))
check(len(ar)==1352,'archive complete volume')
for x in (5,6,7):
    for z in range(13):
        check(ar[x,0,z][0]['Name']=='minecraft:polished_andesite','archive route floor')
        for y in (1,2,3):
            check(ar[x,y,z][0]['Name']=='minecraft:air','archive route clear')
for x in (3,9):
    check(ar[x,1,9][0]['Name']=='minecraft:weathered_copper_bulb','archive lamp')
    check(ar[x,1,8][0]['Name']=='minecraft:lever','archive lever')
for p,lines in (((1,2,5),['06','22:40','DEPARTED 01','출발 1']),((11,2,5),['06','22:40','ARRIVED 00','도착 0']),((3,2,1),['06','운행 기록소','DISPATCH','ARCHIVE'])):
    check(ar[p][0]['Name']=='minecraft:oak_wall_sign','archive sign')
    check([json.loads(t)['text'] for t in ar[p][1]['front_text']['messages']]==lines,'archive exact record')
archive_pool=json.loads((R/'data/whileaway/worldgen/template_pool/dispatch_archive.json').read_text())
check(archive_pool['elements'][0]['element']['processors']=='whileaway:rail_sites','archive protection')
for suffix in ('departure','arrival','first','instructions','mismatch','match','repeat','summary','echo_warning','echo_return','echo_absent','echo_recovery','echo_record'):
    for data in (ko,en):check(bool(data.get('story.whileaway.dispatch.'+suffix,'').strip()),'archive text')
station_rev=readnbt(R/'data/whileaway/structure/abandoned_station_v2.nbt')
check(station_rev['size']==station['size']==[19,10,19] and not station_rev['entities'],'station revision extent')
def station_cells(root):
    result={}
    for b in root['blocks']:
        p=tuple(b['pos'])
        check(all(0<=p[i]<root['size'][i] for i in range(3)),'station revision bounds')
        check(p not in result and 0<=b['state']<len(root['palette']),'station revision unique cell')
        result[p]=(root['palette'][b['state']],b.get('nbt'))
    return result
so=station_cells(station);sr=station_cells(station_rev)
for p,v in so.items():
    if v[0]['Name'].startswith('whileaway:') or v[0]['Name'] in ('minecraft:rail','minecraft:chest','minecraft:barrel','minecraft:crafting_table','minecraft:lantern'):
        check(sr[p]==v,'station original fixture and NBT')
for x in (5,6):
    for y in (1,2,3):
        check(sr[x,y,3][0]['Name']=='minecraft:air','station entrance')
for z in range(19):
    for x in (14,16):
        for y in (2,3):
            check(sr[x,y,z][0]['Name']=='minecraft:air','station rail clearance')
check(all(p in so for p,v in sr.items() if v[0]['Name']=='minecraft:air'),'station no new explicit air positions')
spool=json.loads((R/'data/whileaway/worldgen/template_pool/station.json').read_text())
check(spool['elements'][0]['element']['location']=='whileaway:abandoned_station_v2','station new starts')
check(spool['elements'][0]['element']['processors']=='whileaway:rail_sites','station added protected processor')
geo=json.loads((R/'assets/whileaway/geo/wayfarer.geo.json').read_text())['minecraft:geometry'][0]
bones={b['name'] for b in geo['bones']}
for b in geo['bones']:check(not b.get('parent') or b['parent'] in bones,'bone parent')
animations=json.loads((R/'assets/whileaway/animations/wayfarer.animation.json').read_text())['animations']
for name,a in animations.items():
    for bone in a['bones']:check(bone in bones,'animation bone '+bone)
check(set(animations)=={'animation.wayfarer.idle','animation.wayfarer.walk','animation.wayfarer.hunt','animation.wayfarer.warning','animation.wayfarer.turn'},'AI animation coverage')
for name,extent in [('rail_signal_office',[19,10,17]),('rail_maintenance_passage',[17,9,21])]:
    site=readnbt(R/('data/whileaway/structure/'+name+'.nbt'))
    check(site['size']==extent,'rail site extent '+name)
    positions=set()
    for b in site['blocks']:
        check(all(0<=b['pos'][i]<extent[i] for i in range(3)),'rail site bounds')
        check(tuple(b['pos']) not in positions,'rail site position unique');positions.add(tuple(b['pos']))
        check(0<=b['state']<len(site['palette']),'rail site palette')
    check(not site['entities'],'no actor embedded in optional structure')
    check(not any(p['Name'] in ['whileaway:station_anchor','whileaway:signal_relay'] for p in site['palette']),'optional site cannot impersonate story station')
pass_old=readnbt(R/'data/whileaway/structure/rail_maintenance_passage.nbt')
pass_rev=readnbt(R/'data/whileaway/structure/rail_maintenance_passage_v2.nbt')
check(pass_rev['size']==pass_old['size']==[17,9,21] and not pass_rev['entities'],'passage revision extent')
def passage_cells(root):
    result={}
    for b in root['blocks']:
        p=tuple(b['pos'])
        check(all(0<=p[i]<root['size'][i] for i in range(3)),'passage bounds')
        check(p not in result and 0<=b['state']<len(root['palette']),'passage unique cell')
        result[p]=(root['palette'][b['state']],b.get('nbt'))
    return result
po=passage_cells(pass_old);pr=passage_cells(pass_rev)
for p,v in po.items():
    if v[0]['Name'] in ('minecraft:stone_brick_stairs','minecraft:rail','minecraft:coal_ore','minecraft:weathered_copper_bulb','minecraft:lever','minecraft:crafting_table','minecraft:barrel','minecraft:lantern'):
        check(pr[p]==v,'passage original fixture')
p=(10,1,12)
check(pr[p][0]==po[p][0],'passage original sign state')
check([json.loads(t) for t in pr[p][1]['front_text']['messages']]==[json.loads(t) for t in po[p][1]['front_text']['messages']],'passage exact sign text')
for z,y in ((0,3),(1,3),(2,2),(3,1),(4,0),(5,0)):
    for x in (7,8,9):
        for up in (1,2):
            check(pr[x,y+up,z][0]['Name']=='minecraft:air','passage stair headroom')
for z in range(6,17):
    for x in (7,8,9):
        for y in (0,1,2):
            check(pr[x,y,z]==po[x,y,z],'passage central route unchanged')
for z in (10,11):
    for x in (4,5,6):
        for y in (1,2):
            check(pr[x,y,z][0]['Name']=='minecraft:air','passage workshop access')
ppool=json.loads((R/'data/whileaway/worldgen/template_pool/rail_maintenance_passage.json').read_text())
check(ppool['elements'][0]['element']['location']=='whileaway:rail_maintenance_passage_v2','passage new starts')
check(ppool['elements'][0]['element']['processors']=='whileaway:rail_sites','passage protection')
office_old=readnbt(R/'data/whileaway/structure/rail_signal_office.nbt')
office_rev=readnbt(R/'data/whileaway/structure/rail_signal_office_v2.nbt')
check(office_rev['size']==office_old['size']==[19,10,17] and not office_rev['entities'],'office revision extent')
def office_cells(root):
    result={}
    for b in root['blocks']:
        p=tuple(b['pos'])
        check(all(0<=p[i]<root['size'][i] for i in range(3)),'office cell bounds')
        check(p not in result and 0<=b['state']<len(root['palette']),'office unique cell')
        result[p]=(root['palette'][b['state']],b.get('nbt'))
    return result
oo=office_cells(office_old);orr=office_cells(office_rev)
for p,v in oo.items():
    if v[0]['Name'] in ('whileaway:rail_memory_beam','minecraft:rail','minecraft:weathered_copper_bulb','minecraft:lever','minecraft:crafting_table','minecraft:barrel'):
        check(orr[p]==v,'office preserved functional block')
p=(3,1,6)
check(orr[p][0]==oo[p][0],'office sign state')
check([json.loads(t) for t in orr[p][1]['front_text']['messages']]==[json.loads(t) for t in oo[p][1]['front_text']['messages']],'office sign text')
for x in (4,5):
    for y in (1,2,3):
        check(orr[x,y,4][0]['Name']=='minecraft:air','office entry')
for z in range(3,14):
    check(orr[5,9,z][0]['Name']=='minecraft:deepslate_tile_slab','office ridge')
opool=json.loads((R/'data/whileaway/worldgen/template_pool/rail_signal_office.json').read_text())
check(opool['elements'][0]['element']['location']=='whileaway:rail_signal_office_v2','office new starts')
check(opool['elements'][0]['element']['processors']=='whileaway:rail_sites','office protection')
hall=readnbt(R/'data/whileaway/structure/repeated_waiting_hall.nbt')
check(hall['size']==[15,7,19],'waiting hall extent')
check(not hall['entities'],'no preplaced hall entities')
hall_blocks={}
for b in hall['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<hall['size'][i] for i in range(3)),'hall block bounds')
    check(p not in hall_blocks,'hall unique position')
    check(0<=b['state']<len(hall['palette']),'hall palette')
    hall_blocks[p]=hall['palette'][b['state']]['Name']
check(len(hall_blocks)==15*7*19,'complete hall volume')
hazard={(x,0,z) for x in range(5,10) for z in range(8,11)}
check({p for p,n in hall_blocks.items() if n=='minecraft:magma_block'}==hazard,'bounded visible hazard')
for x in (2,3,11,12):
    for z in range(1,18):
        check(hall_blocks[x,0,z]=='minecraft:polished_andesite','safe aisle floor')
        for y in (1,2):
            check(hall_blocks[x,y,z]=='minecraft:air','safe aisle headroom')
for z in (0,18):
    for x in (6,7,8):
        for y in (1,2):
            check(hall_blocks[x,y,z]=='minecraft:air','open exit')
for b in hall['blocks']:
    if 'nbt' in b:
        check(hall_blocks[tuple(b['pos'])]=='minecraft:oak_wall_sign','hall sign data only')
        check(len(b['nbt']['front_text']['messages'])==4,'four sign lines')
check(sum('nbt' in b for b in hall['blocks'])==8,'eight hall signs')
hall_rev=readnbt(R/'data/whileaway/structure/repeated_waiting_hall_v2.nbt')
check(hall_rev['size']==[15,9,19] and not hall_rev['entities'],'hall revision extent')
hr={}
for b in hall_rev['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<hall_rev['size'][i] for i in range(3)),'hall revision bounds')
    check(p not in hr and 0<=b['state']<len(hall_rev['palette']),'hall revision unique cell')
    hr[p]=(hall_rev['palette'][b['state']],b.get('nbt'))
check(len(hr)==2565,'hall revision complete volume')
check({p for p,(s,n) in hr.items() if s['Name']=='minecraft:magma_block'}==hazard,'hall revision exact magma')
for x in range(15):
    for z in range(19):
        check(hr[x,0,z][0]['Name']==hall_blocks[x,0,z],'hall revision unchanged floor')
for x in (2,3,11,12):
    for z in range(1,18):
        for y in (1,2,3):
            check(hr[x,y,z][0]['Name']=='minecraft:air','hall revision safe aisle')
for x in (6,7,8):
    for z in (0,18):
        for y in (1,2,3):
            check(hr[x,y,z][0]['Name']=='minecraft:air','hall revision exits')
    for y in (4,5):
        check(hr[x,y,9][0]['Name']=='minecraft:air','hall revision visual clearance')
for z in (6,12):
    for y in (1,2,3):
        check(hr[7,y,z][0]['Name']=='minecraft:air','hall revision apparition slot')
old_signs={tuple(b['pos']):(hall['palette'][b['state']],b['nbt']) for b in hall['blocks'] if 'nbt' in b}
check({p:v for p,v in hr.items() if v[1] is not None}==old_signs,'hall revision eight exact signs')
for x in range(5,10):
    for z in range(1,18):
        check(hr[x,8,z][0]['Name']!='minecraft:air','hall revision roof monitor')
hp=json.loads((R/'data/whileaway/worldgen/template_pool/repeated_waiting_hall.json').read_text())
check(hp['elements'][0]['element']['location']=='whileaway:repeated_waiting_hall_v2','hall revision new starts')
check(hp['elements'][0]['element']['processors']=='whileaway:rail_sites','hall revision protection')
annex=readnbt(R/'data/whileaway/structure/observation_annex.nbt')
check(annex['size']==[13,6,15],'annex extent')
check(not annex['entities'],'annex has no preplaced entities')
annex_blocks={}
for b in annex['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<annex['size'][i] for i in range(3)),'annex bounds')
    check(p not in annex_blocks,'annex unique position')
    check(0<=b['state']<len(annex['palette']),'annex palette')
    annex_blocks[p]=(annex['palette'][b['state']],b.get('nbt'))
check(len(annex_blocks)==13*6*15,'complete annex volume')
for x,lit in ((4,'true'),(8,'false')):
    state=annex_blocks[x,1,7][0]
    check(state['Name']=='minecraft:copper_bulb' and state['Properties']=={'lit':lit,'powered':'false'},'opposite lamp state')
for x,facing in ((5,'east'),(7,'west')):
    state=annex_blocks[x,1,7][0]
    check(state['Name']=='minecraft:lever' and state['Properties']=={'face':'wall','facing':facing,'powered':'false'},'independent lever state')
for x,z,status in ((5,4,'OCCUPIED'),(7,10,'EMPTY')):
    state,nbt=annex_blocks[x,2,z]
    check(state['Name']=='minecraft:oak_wall_sign' and nbt is not None,'annex record sign')
    check([json.loads(line)['text'] for line in nbt['front_text']['messages'][:3]]==['03','06:10',status],'record content')
for z in range(15):
    check(annex_blocks[6,0,z][0]['Name']=='minecraft:polished_andesite','annex route floor')
    for y in (1,2,3):
        check(annex_blocks[6,y,z][0]['Name']=='minecraft:air','annex route headroom')
for x in (4,8):
    for z in range(5,10):
        for y in (2,3):
            check(annex_blocks[x,y,z][0]['Name']=='minecraft:glass','observation window')
for x in (5,6,7):
    for z in (0,14):
        for y in (1,2,3):
            check(annex_blocks[x,y,z][0]['Name']=='minecraft:air','both annex exits open')
annex_rev=readnbt(R/'data/whileaway/structure/observation_annex_v2.nbt')
check(annex_rev['size']==[13,9,15] and not annex_rev['entities'],'annex revision extent')
ar={}
for b in annex_rev['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<annex_rev['size'][i] for i in range(3)),'annex revision bounds')
    check(p not in ar and 0<=b['state']<len(annex_rev['palette']),'annex revision unique cell')
    ar[p]=(annex_rev['palette'][b['state']],b.get('nbt'))
check(len(ar)==1755,'annex revision volume')
for p in ((5,2,4),(7,2,10),(3,2,1),(9,2,13),(4,1,7),(8,1,7),(5,1,7),(7,1,7),(2,1,2),(10,1,12)):
    check(ar[p]==annex_blocks[p],'annex revision evidence and equipment')
for z in range(15):
    check(ar[6,0,z]==annex_blocks[6,0,z],'annex revision floor')
    for y in (1,2,3):
        check(ar[6,y,z][0]['Name']=='minecraft:air','annex revision clear central route')
for x in (5,6,7):
    for z in (0,14):
        for y in (1,2,3):
            check(ar[x,y,z][0]['Name']=='minecraft:air','annex revision clear exits')
for lo,hi,outer,inner in ((1,3,0,4),(9,11,12,8)):
    for z in range(3,12):
        for y in range(1,5):
            for x in (outer,inner):
                check(ar[x,y,z]==annex_blocks[x,y,z],'annex revision sealed longitudinal wall')
    for x in range(lo,hi+1):
        for z in (3,11):
            for y in range(1,5):
                check(ar[x,y,z]==annex_blocks[x,y,z],'annex revision sealed end wall')
        for z in range(4,11):
            for y in (0,5):
                check(ar[x,y,z]==annex_blocks[x,y,z],'annex revision sealed floor or ceiling')
    for y in (1,2,3):
        check(ar[(lo+hi)//2,y,8][0]['Name']=='minecraft:air','annex revision apparition clearance')
for x in range(4,9):
    for z in range(4,11):
        check(ar[x,8,z][0]['Name']!='minecraft:air','annex revision roof crown')
apool=json.loads((R/'data/whileaway/worldgen/template_pool/observation_annex.json').read_text())
check(apool['elements'][0]['element']['location']=='whileaway:observation_annex_v2','annex revision new starts')
check(apool['elements'][0]['element']['processors']=='whileaway:rail_sites','annex revision protection')
for suffix in ('occupied','empty','instructions','first_records','recorded','mismatch','match'):
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(bool(data.get('story.whileaway.annex.'+suffix,'').strip()),'annex text '+lang+':'+suffix)
shelter=readnbt(R/'data/whileaway/structure/return_shelter.nbt')
check(shelter['size']==[9,6,11],'shelter extent')
check(not shelter['entities'],'shelter has no preplaced entities')
shelter_blocks={}
for b in shelter['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<shelter['size'][i] for i in range(3)),'shelter bounds')
    check(p not in shelter_blocks,'shelter unique position')
    check(0<=b['state']<len(shelter['palette']),'shelter palette')
    shelter_blocks[p]=(shelter['palette'][b['state']],b.get('nbt'))
check(len(shelter_blocks)==9*6*11,'complete shelter volume')
for p,name in [((1,1,2),'crafting_table'),((7,1,2),'furnace'),((1,1,4),'barrel'),((7,1,4),'barrel')]:
    state,nbt=shelter_blocks[p]
    check(state['Name']=='minecraft:'+name,'shelter furniture')
    check(nbt is None,'no scripted inventory')
for p,lines in [((2,2,1),['04','귀환 휴게소','RETURN SHELTER']),((1,2,7),['03','06:10','CHECK PENDING']),((7,2,7),['03','06:10','NOT VERIFIED'])]:
    state,nbt=shelter_blocks[p]
    check(state['Name']=='minecraft:oak_wall_sign','shelter sign')
    check([json.loads(line)['text'] for line in nbt['front_text']['messages'][:3]]==lines,'shelter sign text')
for z in range(11):
    check(shelter_blocks[4,0,z][0]['Name']=='minecraft:polished_andesite','shelter route floor')
    for y in (1,2,3):
        check(shelter_blocks[4,y,z][0]['Name']=='minecraft:air','shelter route clear')
for x in (3,4,5):
    for z in (0,10):
        for y in (1,2,3):
            check(shelter_blocks[x,y,z][0]['Name']=='minecraft:air','shelter exits open')
for z in (2,5,8):
    check(shelter_blocks[4,4,z][0]['Name']=='minecraft:sea_lantern','shelter lighting')
revision=readnbt(R/'data/whileaway/structure/return_shelter_v2.nbt')
check(revision['size']==[9,8,11] and not revision['entities'],'revised shelter extent and no entities')
rev={}
for b in revision['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<revision['size'][i] for i in range(3)),'revised shelter bounds')
    check(p not in rev and 0<=b['state']<len(revision['palette']),'revised shelter unique valid cell')
    rev[p]=(revision['palette'][b['state']],b.get('nbt'))
check(len(rev)==792,'revised shelter complete volume')
for p in ((2,2,1),(1,2,7),(7,2,7),(1,1,2),(7,1,2)):
    check(rev[p]==shelter_blocks[p],'revision preserves record or workstation')
for p in ((1,1,4),(7,1,4)):
    check(rev[p][0]['Name']=='minecraft:barrel' and rev[p][1] is None,'revision empty barrel')
for z in range(11):
    check(rev[4,0,z][0]['Name']=='minecraft:polished_andesite','revision floor')
    for x in (3,4,5):
        for y in (1,2,3):
            check(rev[x,y,z][0]['Name']=='minecraft:air','revision open passage')
    for x in range(9):
        y=4+min(x,8-x,3)
        check(rev[x,y,z][0]['Name']!='minecraft:air','revision roof coverage')
for z in (2,5,8):
    check(rev[4,4,z][0]['Name']=='minecraft:sea_lantern','revision beam light')
pool=json.loads((R/'data/whileaway/worldgen/template_pool/return_shelter.json').read_text())
check(pool['elements'][0]['element']['location']=='whileaway:return_shelter_v2','revision selected for new starts')
check(pool['elements'][0]['element']['processors']=='whileaway:rail_sites','revision protection retained')
for suffix in ('pending','unverified','repeat','both','compare'):
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(bool(data.get('story.whileaway.shelter.'+suffix,'').strip()),'shelter text '+lang+':'+suffix)
for suffix in ('trace_departed','trace_return','trace_location'):
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(bool(data.get('story.whileaway.horizon.'+suffix,'').strip()),'horizon trace text '+lang+':'+suffix)
for suffix in ('repeat','extra','end'):
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(bool(data.get('story.whileaway.deep_echo.'+suffix,'').strip()),'deep echo text '+lang+':'+suffix)
excavation=readnbt(R/'data/whileaway/structure/abandoned_excavation.nbt')
check(excavation['size']==[9,6,11],'excavation extent')
check(not excavation['entities'],'no preplaced excavation entities')
cells={}
for b in excavation['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<excavation['size'][i] for i in range(3)),'excavation bounds')
    check(p not in cells,'excavation unique position')
    check(0<=b['state']<len(excavation['palette']),'excavation palette')
    cells[p]=(excavation['palette'][b['state']],b.get('nbt'))
check(len(cells)==594,'excavation complete volume')
exc_pool=json.loads((R/'data/whileaway/worldgen/template_pool/abandoned_excavation.json').read_text())
check(exc_pool['elements'][0]['element']['processors']=='whileaway:excavation_sites','separate protected excavation processor')
exc_protected=json.loads((R/'data/whileaway/tags/block/excavation_protected.json').read_text())['values']
check('#whileaway:rail_site_protected' in exc_protected,'inherit rail protection')
for tag in ('coal_ores','iron_ores','copper_ores','gold_ores','redstone_ores','lapis_ores','diamond_ores','emerald_ores'):
    check('#minecraft:'+tag in exc_protected,'excavation ore protection')
for p,name in [((2,1,4),'crafting_table'),((6,1,4),'furnace'),((2,1,7),'barrel'),((6,1,7),'barrel')]:
    check(cells[p][0]['Name']=='minecraft:'+name and cells[p][1] is None,'excavation furniture without scripted inventory')
for z in (2,8):
    check(cells[4,4,z][0]['Name']=='minecraft:sea_lantern','excavation lights')
for x in (3,4,5):
    for z in range(11):
        check(cells[x,0,z][0]['Name']=='minecraft:polished_deepslate','excavation floor')
        for y in (1,2,3):
            check(cells[x,y,z][0]['Name']=='minecraft:air','excavation cart volume and mouths')
for p,lines in [((2,2,1),['05','폐굴착실','EXCAVATION']),((1,2,6),['SHIFT 05','3 STRIKES','STOPPED']),((7,2,6),['SHIFT 05','4 STRIKES','NO CREW'])]:
    state,nbt=cells[p]
    check(state['Name']=='minecraft:oak_wall_sign','excavation sign')
    check([json.loads(line)['text'] for line in nbt['front_text']['messages'][:3]]==lines,'excavation record text')
exc_rev=readnbt(R/'data/whileaway/structure/abandoned_excavation_v2.nbt')
check(exc_rev['size']==[9,6,11] and not exc_rev['entities'],'excavation revision size')
er={}
for b in exc_rev['blocks']:
    p=tuple(b['pos'])
    check(all(0<=p[i]<exc_rev['size'][i] for i in range(3)),'excavation revision bounds')
    check(p not in er and 0<=b['state']<len(exc_rev['palette']),'excavation revision unique cell')
    er[p]=(exc_rev['palette'][b['state']],b.get('nbt'))
check(len(er)==594,'excavation revision complete volume')
for x in (3,4,5):
    for z in range(11):
        for y in range(4):
            check(er[x,y,z]==cells[x,y,z],'excavation revision exact cart path')
for p in ((2,2,1),(1,2,6),(7,2,6),(2,1,4),(6,1,4),(2,1,7),(6,1,7),(4,4,2),(4,4,8)):
    check(er[p]==cells[p],'excavation revision original records and fixtures')
check(exc_pool['elements'][0]['element']['location']=='whileaway:abandoned_excavation_v2','excavation revision new starts')
for data in (ko,en):check(bool(data.get('story.whileaway.rail_survey.site.abandoned_excavation','').strip()),'excavation search name')
for suffix in ('stopped','absent','repeat','compare','cue'):
    for lang,data in (('ko_kr',ko),('en_us',en)):
        check(bool(data.get('story.whileaway.excavation.'+suffix,'').strip()),'excavation text '+lang+':'+suffix)
umbra_geo=json.loads((R/'assets/whileaway/geo/umbra.geo.json').read_text())['minecraft:geometry'][0]
umbra_bones={b['name'] for b in umbra_geo['bones']}
check(len(umbra_bones)==len(umbra_geo['bones'])==15,'umbra unique bones')
for b in umbra_geo['bones']:
    check(not b.get('parent') or b['parent'] in umbra_bones,'umbra parent')
    for c in b.get('cubes',[]):
        u,v=c['uv'];x,y,z=c['size']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'umbra UV bounds')
umbra_anims=json.loads((R/'assets/whileaway/animations/umbra.animation.json').read_text())['animations']
check(set(umbra_anims)=={'animation.umbra.'+n for n in ('warning','approach','windup')},'umbra animation coverage')
for a in umbra_anims.values():
    check(set(a['bones'])<=umbra_bones,'umbra animation bones')
raw=(R/'assets/whileaway/textures/entity/umbra.png').read_bytes()
check(raw[:8]==b'\x89PNG\r\n\x1a\n','umbra PNG signature')
check(struct.unpack('>II',raw[16:24])==(128,128),'umbra atlas dimensions')
check(json.loads((R/'data/whileaway/loot_table/entities/umbra.json').read_text())['pools']==[],'umbra no loot')
for key in ('entity.whileaway.umbra','story.whileaway.umbra.warning','story.whileaway.umbra.windup','story.whileaway.umbra.evaded'):
    for data in (ko,en):check(bool(data.get(key,'').strip()),'umbra localization '+key)
texture=R/'assets/whileaway/textures/entity/wayfarer/workcoat-v2.png'
raw=texture.read_bytes();check(raw[:8]==b'\x89PNG\r\n\x1a\n','original skin PNG')
w,h=struct.unpack('>II',raw[16:24]);check(w==h and w>=128,'square original atlas')
for b in geo['bones']:
    for cube in b.get('cubes',[]):
        u,v=cube['uv'];x,y,z=cube['size']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'UV inside atlas')
figure_geo=json.loads((R/'assets/whileaway/geo/folded_figure.geo.json').read_text())['minecraft:geometry'][0]
figure_bones={b['name'] for b in figure_geo['bones']}
check(len(figure_bones)==len(figure_geo['bones']),'figure unique bones')
for b in figure_geo['bones']:
    check(not b.get('parent') or b['parent'] in figure_bones,'figure parent exists')
    for c in b.get('cubes',[]):
        u,v=c['uv'];x,y,z=c['size']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'figure UV within atlas')
figure_animations=json.loads((R/'assets/whileaway/animations/folded_figure.animation.json').read_text())['animations']
check(set(figure_animations)=={'animation.folded_figure.'+n for n in ('idle','warning','walk','windup')},'figure four animation states')
for a in figure_animations.values():
    check(set(a['bones'])<=figure_bones,'figure animation bones')
raw=(R/'assets/whileaway/textures/entity/folded_figure.png').read_bytes()
check(raw[:8]==b'\x89PNG\r\n\x1a\n','figure PNG signature')
check(struct.unpack('>II',raw[16:24])==(128,128),'figure atlas dimensions')
check(json.loads((R/'data/whileaway/loot_table/entities/folded_figure.json').read_text())['pools']==[],'figure has no loot')
check('entity.whileaway.folded_figure' in ko,'figure localized entity')
listener_geo=json.loads((R/'assets/whileaway/geo/listener.geo.json').read_text())['minecraft:geometry'][0]
listener_bones={b['name'] for b in listener_geo['bones']}
check(len(listener_bones)==len(listener_geo['bones'])==15,'listener unique bones')
for b in listener_geo['bones']:
    check(not b.get('parent') or b['parent'] in listener_bones,'listener parent exists')
    for c in b.get('cubes',[]):
        u,v=c['uv'];x,y,z=c['size']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'listener UV within atlas')
listener_animations=json.loads((R/'assets/whileaway/animations/listener.animation.json').read_text())['animations']
check(set(listener_animations)=={'animation.listener.'+n for n in ('warning','track','windup')},'listener animation coverage')
for a in listener_animations.values():
    check(set(a['bones'])<=listener_bones,'listener animation bones')
raw=(R/'assets/whileaway/textures/entity/listener.png').read_bytes()
check(raw[:8]==b'\x89PNG\r\n\x1a\n','listener PNG signature')
check(struct.unpack('>II',raw[16:24])==(128,128),'listener atlas dimensions')
check(json.loads((R/'data/whileaway/loot_table/entities/listener.json').read_text())['pools']==[],'listener has no loot')
for key in ('entity.whileaway.listener','story.whileaway.listener.warning','story.whileaway.listener.windup','story.whileaway.listener.evaded'):
    for data in (ko,en):check(bool(data.get(key,'').strip()),'listener localization '+key)
if len(sys.argv)>1:
    with zipfile.ZipFile(sys.argv[1]) as archive:
        for p in R.rglob('*'):
            if p.is_file():check(p.relative_to(R).as_posix() in archive.namelist(),'shipped resource '+str(p))
        check('io/github/whileaway/WhileAway.class' in archive.namelist(),'compiled entry point')
        check(not any('/minecraft/' in n and n.endswith('.ogg') for n in archive.namelist()),'no bundled original soundtrack')

for suffix in ('hint','warning','appear','fracture','recovery','record','record_location'):
    for data in (ko,en):check(bool(data.get('story.whileaway.collapse.'+suffix,'').strip()),'collapse text')

for suffix in ('depart_hint','hint','departed','warning','appear','recovery','record','examined'):
    for data in (ko,en):check(bool(data.get('story.whileaway.collapse.return_'+suffix,'').strip()),'collapse return text')
after=json.loads((R/'assets/whileaway/geo/afterimage.geo.json').read_text())['minecraft:geometry'][0]
names={b['name'] for b in after['bones']}
check(len(names)==len(after['bones'])==21,'afterimage unique bones')
uv_cells=set()
for b in after['bones']:
    check(not b.get('parent') or b['parent'] in names,'afterimage parent')
    for c in b.get('cubes',[]):
        u,v=c['uv'];x,y,z=c['size']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'afterimage UV bounds')
        cells={(a,d) for a in range(u,u+2*(x+z)) for d in range(v,v+y+z)}
        check(not cells & uv_cells,'afterimage unique UV rectangle')
        uv_cells.update(cells)
a=json.loads((R/'assets/whileaway/animations/afterimage.animation.json').read_text())['animations']
check(set(a)=={'animation.afterimage.'+n for n in ('warning','approach','still','windup')},'afterimage animations')
for v in a.values():check(set(v['bones'])<=names,'afterimage animation bones')
raw=(R/'assets/whileaway/textures/entity/afterimage.png').read_bytes()
check(raw[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',raw[16:24])==(128,128),'afterimage PNG')
check(json.loads((R/'data/whileaway/loot_table/entities/afterimage.json').read_text())['pools']==[],'afterimage no loot')
for k in ["entity.whileaway.afterimage","story.whileaway.afterimage.warning","story.whileaway.afterimage.windup","story.whileaway.afterimage.evaded"]:
    for data in (ko,en):check(bool(data.get(k,'')), 'afterimage language '+k)
for suffix in ('hint','warning','appear','silence','record'):
    for data in (ko,en):check(bool(data.get('story.whileaway.empty_train.'+suffix,'').strip()),'empty train text')
weather=readnbt(R/'data/whileaway/structure/weather_station.nbt')
check(weather['size']==[13,9,13] and not weather['entities'],'weather extent')
wc=station_cells(weather)
check(len(wc)==1521,'weather complete volume')
for x in (5,6,7):
    for z in range(13):
        check(wc[x,0,z][0]['Name']=='minecraft:polished_andesite','weather route floor')
        for y in (1,2,3):
            check(wc[x,y,z][0]['Name']=='minecraft:air','weather route clear')
for p,lines in (((1,2,5),['07','18:10','SKY CLEAR','맑음']),((11,2,8),['07','18:10','NO READING','관측 없음']),((3,2,1),['07','기상 관측소','WEATHER','STATION'])):
    check(wc[p][0]['Name']=='minecraft:oak_wall_sign','weather sign')
    check([json.loads(t)['text'] for t in wc[p][1]['front_text']['messages']]==lines,'weather exact record')
wp=json.loads((R/'data/whileaway/worldgen/template_pool/weather_station.json').read_text())
check(wp['elements'][0]['element']['processors']=='whileaway:rail_sites','weather protected processor')
for suffix in ('clear','absent','repeat','compare','incomplete'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.weather.'+suffix,'')), 'weather localization')
check(wc[10,2,9][0]['Name']=='minecraft:daylight_detector','weather real detector')
check(wc[10,2,9][0]['Properties']['inverted']=='false','weather ordinary detector')
check(wc[10,1,9][0]['Name']=='minecraft:spruce_planks','weather detector support')
for x in (5,6,7):
    for z in (5,6,7):
        for y in (1,2,3):
            check(wc[x,y,z][0]['Name']=='minecraft:air','weather anomaly volume')
for suffix in ('anomaly_hint','anomaly_unavailable','anomaly_warning','anomaly_rise','anomaly_hush','anomaly_recovery','anomaly_record'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.weather.'+suffix,'')), 'weather anomaly localization')
for suffix in ('compare','power','train'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.field_comparison.'+suffix,'')), 'field comparison text')
post=readnbt(R/'data/whileaway/structure/post_sorting_office.nbt')
check(post['size']==[15,10,15] and not post['entities'],'post extent')
pc=station_cells(post)
check(len(pc)==2250,'post complete volume')
for x in (6,7,8):
    for z in range(15):
        check(pc[x,0,z][0]['Name']=='minecraft:polished_andesite','post route floor')
        for y in (1,2,3):
            check(pc[x,y,z][0]['Name']=='minecraft:air','post route clear')
for p,lines in (((3,2,1),['08','우편 분류소','POST','SORTING']),((1,2,5),['B-08','ACCEPTED 03','19:25','접수 3']),((13,2,10),['B-08','RECEIPTS 02','20:15','수령증 2'])):
    check(pc[p][0]['Name']=='minecraft:oak_wall_sign','post sign')
    check([json.loads(t)['text'] for t in pc[p][1]['front_text']['messages']]==lines,'post exact record')
for x in (1,13):
    for z in (6,8,9,11,12):
        check(pc[x,1,z][0]['Name']=='minecraft:barrel' and pc[x,2,z][0]['Name']=='minecraft:bookshelf','post sorting shelves')
pp=json.loads((R/'data/whileaway/worldgen/template_pool/post_sorting_office.json').read_text())
check(pp['elements'][0]['element']['processors']=='whileaway:rail_sites','post protected processor')
post_structure=json.loads((R/'data/whileaway/worldgen/structure/post_sorting_office.json').read_text())
check(post_structure['layout']['step']=='top_layer_modification','post late decoration candidate')
for suffix in ('accepted','receipts','repeat','compare','incomplete'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.post.'+suffix,'')), 'post localization')
lost=readnbt(R/'data/whileaway/structure/lost_property_depot.nbt')
check(lost['size']==[13,8,13] and not lost['entities'],'lost property extent')
lc=station_cells(lost)
check(len(lc)==1352,'lost property complete volume')
for x in (5,6,7):
    for z in range(13):
        check(lc[x,0,z][0]['Name']=='minecraft:polished_andesite','lost route floor')
        for y in (1,2,3):check(lc[x,y,z][0]['Name']=='minecraft:air','lost route clear')
for p,lines in (((3,2,1),['12','유실물 보관소','LOST','PROPERTY']),((1,2,4),['L-12','INTAKE 04','17:35','접수 4']),((11,2,8),['L-12','RELEASE 04','21:05','반환 4']),((1,2,10),['L-12','HOLD 01','DATE UNKNOWN','보관 1'])):
    check(lc[p][0]['Name']=='minecraft:oak_wall_sign','lost sign')
    check([json.loads(t)['text'] for t in lc[p][1]['front_text']['messages']]==lines,'lost exact record')
lp=json.loads((R/'data/whileaway/worldgen/template_pool/lost_property_depot.json').read_text())
check(lp['elements'][0]['element']['processors']=='whileaway:rail_sites','lost protected processor')
for suffix in ('intake','release','hold','repeat','incomplete','compare'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.lost.'+suffix,'')),'lost localization')
for suffix in ('unclaimed_hint','unclaimed_unavailable','unclaimed_begin','unclaimed_behind','unclaimed_vanish','unclaimed_record'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.lost.'+suffix,'')),'unclaimed localization')
for suffix in ('counts','post_hint','hold_hint','post_check','hold_check','repeat','limit'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.ledger.'+suffix,'')),'ledger audit localization')
for name in ('weather_station','post_sorting_office','lost_property_depot'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.rail_survey.site.'+name,'')),'survey localization')
waterworks=readnbt(R/'data/whileaway/structure/waterworks.nbt')
check(waterworks['size']==[11,8,11] and not waterworks['entities'],'waterworks extent')
ww=station_cells(waterworks)
check(len(ww)==968,'waterworks complete volume')
for x in (4,5,6):
    for z in range(11):
        check(ww[x,0,z][0]['Name']=='minecraft:polished_andesite','waterworks route floor')
        for y in (1,2,3):check(ww[x,y,z][0]['Name']=='minecraft:air','waterworks route clear')
for p,lines in (((2,2,1),['W-03','용수 관리소','WATER','WORKS']),((1,2,3),['W-03','INLET 3','06:20','유입 3']),((9,2,7),['W-03','OUTLET 1','06:20','배출 1'])):
    check(ww[p][0]['Name']=='minecraft:oak_wall_sign','waterworks sign')
    check([json.loads(t)['text'] for t in ww[p][1]['front_text']['messages']]==lines,'waterworks exact record')
for p,level in (((2,1,4),'1'),((8,1,6),'3')):
    check(ww[p][0]['Name']=='minecraft:water_cauldron' and ww[p][0]['Properties']['level']==level,'waterworks initial levels')
wpool=json.loads((R/'data/whileaway/worldgen/template_pool/waterworks.json').read_text())
check(wpool['elements'][0]['element']['processors']=='whileaway:rail_sites','waterworks protection')
for suffix in ('inlet','outlet','incomplete','repeat','hint','levels','reproduced'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.waterworks.'+suffix,'')),'waterworks text')
for lang in (ko,en):check(bool(lang.get('story.whileaway.rail_survey.site.waterworks','')),'waterworks discovery')
for suffix in ('hint','unavailable','wait','begin','reverse','settle','record'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.waterworks.backflow_'+suffix,'')),'backflow text')
for suffix in ('stop','follow','appear','end'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.forest_echo.'+suffix,'')),'forest echo text')
thicket=json.loads((R/'assets/whileaway/geo/thicket.geo.json').read_text())['minecraft:geometry'][0]
names={b['name'] for b in thicket['bones']}
check(len(names)==len(thicket['bones'])==21,'thicket unique bones')
uv_cells=set()
cubes=0
for b in thicket['bones']:
    check(not b.get('parent') or b['parent'] in names,'thicket parent')
    for c in b.get('cubes',[]):
        cubes+=1
        u,v=c['uv'];x,y,z=c['size']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'thicket UV bounds')
        cells={(a,d) for a in range(u,u+2*(x+z)) for d in range(v,v+y+z)}
        check(not cells & uv_cells,'thicket unique UV rectangle')
        uv_cells.update(cells)
check(cubes==31 and len(uv_cells)==3546,'thicket art contract')
a=json.loads((R/'assets/whileaway/animations/thicket.animation.json').read_text())['animations']
check(set(a)=={'animation.thicket.'+n for n in ('warning','pursue','listen','windup')},'thicket animation set')
for v in a.values():check(set(v['bones'])<=names,'thicket animation bones')
raw=(R/'assets/whileaway/textures/entity/thicket.png').read_bytes()
check(raw[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',raw[16:24])==(128,128),'thicket PNG')
check(json.loads((R/'data/whileaway/loot_table/entities/thicket.json').read_text())['pools']==[],'thicket no loot')
for k in ('entity.whileaway.thicket','story.whileaway.thicket.warning','story.whileaway.thicket.windup','story.whileaway.thicket.evaded'):
    for lang in (ko,en):check(bool(lang.get(k,'')),'thicket localization')
for suffix in ('hint','recorded','repeat','quiet','cover','limit'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.woodland_trace.'+suffix,'')),'woodland trace text')
for suffix in ('arrival','knock','inside','end'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.threshold.'+suffix,'')),'threshold text')
for suffix in ('begin','appear','gone','hint','recorded','repeat','record'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.home_echo.'+suffix,'')),'home echo text')
for suffix in ('hint','unavailable','begin','recover','record','home_compare'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.memory_fragment.'+suffix,'')),'memory fragment text')
for lang in (ko,en):check(bool(lang.get('story.whileaway.wall_trace.record','')),'wall trace observation')
weather_v2=readnbt(R/'data/whileaway/structure/weather_station_v2.nbt')
wv=station_cells(weather_v2)
check(weather_v2['size']==weather['size'] and not weather_v2['entities'],'viewpoint revision extent')
changed={p for p in wc if wc[p]!=wv[p]}
check(changed=={(1,2,7),(11,2,5)},'only authored viewpoint plates changed')
for p,lines in (((1,2,7),['V-07','EYE 6 6 6','VIEW DOWN','시점']),((11,2,5),['V-07','TARGET 6 2 6','FRAME 01','대상'])):
    check(wv[p][0]['Name']=='minecraft:oak_wall_sign','viewpoint plate')
    check([json.loads(t)['text'] for t in wv[p][1]['front_text']['messages']]==lines,'viewpoint exact record')
check(wv[6,6,6][0]['Name']=='minecraft:weathered_cut_copper','eye inside solid roof')
check(wv[6,5,6][0]['Name']=='minecraft:dark_oak_planks','occluding ceiling')
check(wv[6,2,6][0]['Name']=='minecraft:air','target volume')
check(wp['elements'][0]['element']['location']=='whileaway:weather_station_v2','new starts use revision')
for suffix in ('source','eye','target','hint','plates','changed','record'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.viewpoint.'+suffix,'')),'viewpoint text')
for suffix in ('annex_hint','weather_hint','changed','repeat','annex_check','weather_check','limit','question'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.shadow_comparison.'+suffix,'')),'shadow comparison text')
kitchen=readnbt(R/'data/whileaway/structure/communal_kitchen.nbt')
kc=station_cells(kitchen)
check(kitchen['size']==[15,9,15] and len(kc)==2025 and not kitchen['entities'],'kitchen extent')
for x in (6,7,8):
    for z in range(15):
        check(kc[x,0,z][0]['Name']=='minecraft:polished_andesite','kitchen aisle floor')
        for y in (1,2,3):check(kc[x,y,z][0]['Name']=='minecraft:air','kitchen aisle clear')
for p,lines in (((3,2,1),['K-04','공동 식당','COMMUNAL','KITCHEN']),((1,2,4),['K-04','07:00','12 PLACES','아침 식사']),((13,2,5),['K-04','D4 PREP 12','SUPPER','저녁 준비']),((1,2,12),['K-04','D4 ISSUE 7','CLOSE 18:40','배급 종료'])):
    check(kc[p][0]['Name']=='minecraft:oak_wall_sign','kitchen sign')
    check([json.loads(t)['text'] for t in kc[p][1]['front_text']['messages']]==lines,'kitchen exact record')
for x in (2,4,10,12):
    for z in (8,9,10):check(kc[x,1,z][0]['Name']=='minecraft:spruce_stairs','kitchen seating')
for x in (3,11):
    for z in (8,9,10):
        check(kc[x,1,z][0]['Name']=='minecraft:stripped_spruce_log' and kc[x,2,z][0]['Name']=='minecraft:dark_oak_slab','kitchen table')
check(kc[11,1,4][0]['Name']=='minecraft:smooth_stone','kitchen counter')
check(all(kc[12,1,z][0]['Name']=='minecraft:furnace' for z in (2,3)),'kitchen ovens')
kpool=json.loads((R/'data/whileaway/worldgen/template_pool/communal_kitchen.json').read_text())
check(kpool['elements'][0]['element']['processors']=='whileaway:rail_sites','kitchen protection')
for suffix in ('breakfast','prepared','issued','more','hint','limit','changed'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.kitchen.'+suffix,'')),'kitchen text')
for lang in (ko,en):check(bool(lang.get('story.whileaway.rail_survey.site.communal_kitchen','')),'kitchen discovery')
for suffix in ('begin','setting','signal','close','record','hint','unavailable'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.supper.'+suffix,'')),'supper echo text')
muster=readnbt(R/'data/whileaway/structure/muster_point.nbt')
mcells=station_cells(muster)
check(muster['size']==[13,8,15] and len(mcells)==1560 and not muster['entities'],'muster extent')
for x in (5,6,7):
    for z in range(15):
        check(mcells[x,0,z][0]['Name']=='minecraft:polished_andesite','muster aisle floor')
        for y in (1,2,3):check(mcells[x,y,z][0]['Name']=='minecraft:air','muster aisle clear')
for p,lines in (((3,2,1),['E-02','대피 집결소','MUSTER','POINT']),((1,2,3),['E-02','OPEN 18:35','ROUTE B','집결 개시']),((11,2,5),['E-02','BATCH E2','ENTRY 9','접수 9']),((1,2,11),['E-02','BATCH E2','EXIT 6','출발 6'])):
    check(mcells[p][0]['Name']=='minecraft:oak_wall_sign','muster sign')
    check([json.loads(t)['text'] for t in mcells[p][1]['front_text']['messages']]==lines,'muster exact record')
for x in (4,8):
    for z in (2,12):check(mcells[x,1,z][0]['Name']=='minecraft:yellow_terracotta','muster threshold')
mpool=json.loads((R/'data/whileaway/worldgen/template_pool/muster_point.json').read_text())
check(mpool['elements'][0]['element']['processors']=='whileaway:rail_sites','muster protection')
for suffix in ('fact0','fact1','fact2','more','hint','limit','kitchen_compare'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.muster.'+suffix,'')),'muster text')
for lang in (ko,en):check(bool(lang.get('story.whileaway.rail_survey.site.muster_point','')),'muster discovery')
for suffix in ('hint','unavailable','begin','approach','reply','silence','record'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.muster_echo.'+suffix,'')),'muster echo text')
for suffix in ('meal_hint','route_hint','meal','route','repeat','limit','question'):
    for lang in (ko,en):check(bool(lang.get('story.whileaway.evac_audit.'+suffix,'')),'evacuation audit text')
transfer=readnbt(R/'data/whileaway/structure/transfer_station.nbt')
tcells=station_cells(transfer)
check(transfer['size']==[15,9,13] and len(tcells)==1755 and not transfer['entities'],'transfer extent')
for x in (6,7,8):
    for z in range(13):
        check(tcells[x,0,z][0]['Name']=='minecraft:polished_andesite','transfer floor')
        for y in (1,2,3):check(tcells[x,y,z][0]['Name']=='minecraft:air','transfer aisle')
for p,lines in (((3,2,1),['T-05','인계 연락소','TRANSFER','OFFICE']),((1,2,4),['T-05','ROUTE B','INTAKE 4','인계 4']),((13,2,5),['T-05','BATCH T5','HOLD 2','보류 2']),((1,2,10),['T-05','BATCH T5','DEST UNSET','목적지 미기입'])):
    check(tcells[p][0]['Name']=='minecraft:oak_wall_sign','transfer sign')
    check([json.loads(t)['text'] for t in tcells[p][1]['front_text']['messages']]==lines,'transfer exact record')
for x in (5,9):
    for z in (2,10):check(tcells[x,1,z][0]['Name']=='minecraft:blue_terracotta','transfer markers')
pool=json.loads((R/'data/whileaway/worldgen/template_pool/transfer_station.json').read_text())
check(pool['elements'][0]['element']['processors']=='whileaway:rail_sites','transfer protection')
for suffix in ('intake','hold','destination','more','hint','limit','compare'):
    for data in (ko,en):check(bool(data.get('story.whileaway.transfer.'+suffix,'')),'transfer text')
for data in (ko,en):check(bool(data.get('story.whileaway.rail_survey.site.transfer_station','')),'transfer discovery')
for suffix in ('hint','unavailable','begin','appear','rise','reply','vanish','record'):
    for data in (ko,en):check(bool(data.get('story.whileaway.transfer_echo.'+suffix,'')),'transfer echo text')
for z in (3,4,5):
    check(tcells[11,1,z][0]['Name']=='minecraft:smooth_stone','transfer counter')
    for y in (2,3):check(tcells[11,y,z][0]['Name']=='minecraft:air','transfer presentation volume')
check(tcells[4,1,3][0]['Name']=='minecraft:cartography_table','transfer map desk')
check(tcells[4,1,4][0]['Name']=='minecraft:lectern','transfer lectern')
for suffix in ('begin','line','wrong','fade','end'):
    for data in (ko,en):check(bool(data.get('story.whileaway.fishing_echo.'+suffix,'')),'fishing echo text')
siltjaw=json.loads((R/'assets/whileaway/geo/siltjaw.geo.json').read_text())['minecraft:geometry'][0]
names={b['name'] for b in siltjaw['bones']}
check(len(names)==len(siltjaw['bones'])==12,'siltjaw unique bones')
uv_cells=set()
cubes=0
for bone in siltjaw['bones']:
    check(not bone.get('parent') or bone['parent'] in names,'siltjaw parent')
    for cube in bone.get('cubes',[]):
        cubes+=1
        x,y,z=cube['size']
        u,v=cube['uv']
        check(u>=0 and v>=0 and u+2*(x+z)<=128 and v+y+z<=128,'siltjaw UV bounds')
        cells={(i,j) for i in range(u,u+2*(x+z)) for j in range(v,v+y+z)}
        check(not cells & uv_cells,'siltjaw unique UV rectangle')
        uv_cells|=cells
check(cubes==22 and len(uv_cells)==4056,'siltjaw art contract')
a=json.loads((R/'assets/whileaway/animations/siltjaw.animation.json').read_text())['animations']
check(set(a)=={'animation.siltjaw.'+n for n in ('warning','glide','windup','withdraw')},'siltjaw animation set')
for v in a.values():check(set(v['bones'])<=names,'siltjaw animation bones')
raw=(R/'assets/whileaway/textures/entity/siltjaw.png').read_bytes()
check(raw[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',raw[16:24])==(128,128),'siltjaw PNG')
check(json.loads((R/'data/whileaway/loot_table/entities/siltjaw.json').read_text())['pools']==[],'siltjaw no loot')
for k in ('entity.whileaway.siltjaw','story.whileaway.siltjaw.warning','story.whileaway.siltjaw.windup','story.whileaway.siltjaw.evaded','story.whileaway.siltjaw.withdraw'):
    for data in (ko,en):check(bool(data.get(k,'')),'siltjaw localization')
print(f'PASS asset assertions={checks}; station/animation/localization/OGG'+('/JAR' if len(sys.argv)>1 else ''))
