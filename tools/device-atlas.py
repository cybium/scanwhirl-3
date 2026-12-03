#!/usr/bin/env python3
"""One emulator, fictional fixtures, real UI. Never shares or uploads a document."""
import hashlib
import json
import os
import re
import shlex
import struct
import subprocess as sp
import tempfile
import time
import xml.etree.ElementTree as ET
import zlib
from pathlib import Path

PK = 'com.scanwhirl.app.v3test'
ENTRY = PK + '/org.scanwhirl.app.MainActivity'
OUT = Path('evidence')
OUT.mkdir(exist_ok=True)
shots, cases, assertions = [], [], []
HOME = '/sdcard/Download'
N = 20

def adb(*args, check=True):
    return sp.run(['adb', *args], check=check, stdout=sp.PIPE, stderr=sp.PIPE, timeout=22).stdout

def shell(*args, check=True):
    return adb('shell', shlex.join(str(a) for a in args), check=check).decode(errors='replace').strip()

def press(key):
    shell('input','keyevent',key)

def dump():
    adb('shell','rm -f /sdcard/atlas-window.xml',check=False)
    adb('shell','uiautomator dump /sdcard/atlas-window.xml',check=False)
    raw=adb('exec-out','cat','/sdcard/atlas-window.xml',check=False)
    try: return list(ET.fromstring(raw).iter('node'))
    except ET.ParseError: return []

def attrs(n):
    return [n.get(k,'') for k in ('text','content-desc','resource-id')]

def locate(nodes, names, prefix=False):
    names=[x.casefold() for x in names]
    for n in nodes:
        if n.get('enabled')=='false': continue
        for val in attrs(n):
            a=val.casefold()
            if a in names or any(a.endswith(':id/'+q) for q in names) or (prefix and any(a.startswith(q) for q in names)):
                box=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
                if len(box)==4 and box[2]>box[0] and box[3]>box[1]:
                    return n,(box[0]+box[2])//2,(box[1]+box[3])//2
    return None

def wait(*labels, prefix=False, wait_for=14):
    end=time.monotonic()+wait_for
    nodes=[]
    while time.monotonic()<end:
        nodes=dump()
        hit=locate(nodes,labels,prefix)
        if hit: return hit
        time.sleep(.3)
    visible=[v for n in nodes for v in attrs(n)[:2] if v]
    raise AssertionError(f'{labels!r} not visible; saw {visible[:24]}')

def coord(hit, long=False):
    _,x,y=hit
    if long: shell('input','swipe',x,y,x,y,620)
    else: shell('input','tap',x,y)

def tap(*labels, prefix=False, wait_for=14):
    coord(wait(*labels,prefix=prefix,wait_for=wait_for))

def ensure(ok, description):
    assertions.append({'description':description,'passed':bool(ok)})
    if not ok: raise AssertionError(description)

def shot(title, area, state='app', settle=.23):
    global N
    time.sleep(settle)
    name=f'{N:02d}-{re.sub(r"[^a-z0-9]+","-",title.lower()).strip("-")}.png'
    png=adb('exec-out','screencap','-p')
    if not png.startswith(b'\x89PNG\r\n\x1a\n'): raise RuntimeError('Bad screenshot bytes')
    (OUT/name).write_bytes(png)
    shots.append(dict(file=name,title=title,area=area,state=state))
    N+=1
    print('ATLAS SCREEN',name,flush=True)

def reset():
    for pkg in (PK,'com.android.documentsui','com.google.android.documentsui','com.android.camera2'):
        shell('am','force-stop',pkg,check=False)
    shell('am','start','-W','-f','0x10008000',ENTRY)
    wait('Your documents',wait_for=18)
    hit=locate(dump(),['Switch to light theme'])
    if hit: coord(hit); wait('Switch to dark theme')

def clear_input(value=None):
    shell('input','keycombination','113','29',check=False)
    press(67)
    if value: shell('input','text',value)
    press(4)

def files():
    return shell('run-as',PK,'ls','-1','files/documents',check=False).splitlines()

def hash_file(name):
    return shell('run-as',PK,'sha256sum','files/documents/'+name).split()[0]

def pick(name, long=False, second=None):
    """Navigate actual Android DocumentsUI on the emulator, not through a test-only route."""
    used=set()
    query='AtlasPhoto' if second else name.rsplit('.',1)[0]
    for _ in range(20):
        nodes=dump()
        hit=locate(nodes,[name],prefix=True)
        if hit and hit[0].get('resource-id','').endswith('search_src_text'):
            hit=None
        if hit:
            coord(hit,long=long)
            if second:
                tap(second,prefix=True)
                tap('Open','Select','Add','action_menu_select')
            return
        if locate(nodes,['Sort by...','Show hidden files']):
            press(4)
            continue
        root=locate(nodes,['Download'])
        if root and 'direct-folder' not in used:
            coord(root);used.add('direct-folder');continue
        if 'query' in used and 'suggestion' not in used:
            suggestion=locate([n for n in nodes if 'search_src_text' not in n.get('resource-id','')],[query])
            if suggestion and any('history' in v.casefold() for n in nodes for v in attrs(n)):
                coord(suggestion)
                used.add('suggestion')
                time.sleep(.8)
                continue
        if 'query' not in used:
            search=locate(nodes,['Search','Search files','action_menu_search','search'])
            if search:
                coord(search)
                shell('input','text',query)
                press(66)
                used.add('query')
                continue
        browse=locate(nodes,['Browse','Browse files'])
        if browse and 'browse' not in used:
            coord(browse);used.add('browse');continue
        downs=locate(nodes,['Downloads'])
        if downs and 'downloads' not in used:
            coord(downs);used.add('downloads');continue
        scroll_view()
        time.sleep(.35)
    raise AssertionError(f'Android picker did not show {name}; labels: {[(n.get("text"),n.get("content-desc")) for n in dump() if n.get("text") or n.get("content-desc")][:30]}')

def identify_external(kind):
    end=time.monotonic()+13
    while time.monotonic()<end:
        nodes=dump()
        visible={x.get('package','') for x in nodes}
        if kind=='picker' and any('documentsui' in p or 'photopicker' in p for p in visible): return True
        if kind=='share' and any(('resolver' in p or p=='android') for p in visible): return True
        time.sleep(.25)
    return False

def scroll_view():
    parts=re.findall(r'(\d+)x(\d+)',shell('wm','size'))
    w,h=map(int,parts[-1])
    shell('input','swipe',w//2,int(h*.74),w//2,int(h*.33),380)

def close_dialog():
    tap('OK','Close','Cancel');time.sleep(.25)

def pdf(pages=1,pad=1700,many_marks=False):
    objects=[b'<< /Type /Catalog /Pages 2 0 R >>',b'']
    kids=[]
    for i in range(pages):
        page_object=3+2*i; kids.append(f'{page_object} 0 R')
        objects.append(f'<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents {page_object+1} 0 R >>'.encode())
        payload=(f'.06 .25 .22 rg 46 710 503 62 re f\n.20 .22 .24 rg 48 {640-i%7} 390 5 re f\n' +
                 ''.join(f'48 {580-j*17} {290+(j*7)%170} 1 re f\n' for j in range(22))).encode()
        if many_marks:
            payload+=b''.join(f'{.1+(j%7)*.1:.1f} .2 .25 rg {45+(j*53+i*7)%500} {80+(j*97+i*13)%630} 5 4 re f\n'.encode().replace(b'\\n',b'\n') for j in range(9000))
        objects.append(f'<< /Length {len(payload)} >>\nstream\n'.encode()+payload+b'endstream')
    objects[1]=f'<< /Type /Pages /Count {pages} /Kids [{" ".join(kids)}] >>'.encode()
    out=bytearray(b'%PDF-1.4\n%'+b'x'*pad+b'\n'); offsets=[0]
    for n,o in enumerate(objects,1):
        offsets.append(len(out));out.extend(f'{n} 0 obj\n'.encode()+o+b'\nendobj\n')
    start=len(out);out.extend(f'xref\n0 {len(offsets)}\n0000000000 65535 f \n'.encode())
    for o in offsets[1:]:out.extend(f'{o:010d} 00000 n \n'.encode())
    out.extend(f'trailer\n<< /Size {len(offsets)} /Root 1 0 R >>\nstartxref\n{start}\n%%EOF\n'.encode())
    return bytes(out)

def image(seed):
    w,h=680,920
    def chunk(t,b):return struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b)&0xffffffff)
    raw=b''.join(b'\0'+bytes(
        (55+seed*22 if 45<x<635 and 50<y<145 else
        115 if 46<x<620-((y//16)*31+seed*71)%190 and y>190 and 3<y%22<7 else 242)
        for x in range(w)) for y in range(h))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,0,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')

def stage():
    with tempfile.TemporaryDirectory() as tmp:
        inputs={
            'AtlasTiny.pdf':pdf(),
            'AtlasCancel.pdf':pdf(pages=44,many_marks=True),
            'AtlasDamaged.pdf':b'%PDF-1.7\n intentionally broken fictional data\n',
            'AtlasPhotoA.png':image(0),'AtlasPhotoB.png':image(1),
            'AtlasBroken.png':b'fictional malformed image',
        }
        for name, data in inputs.items():
            f=Path(tmp)/name;f.write_bytes(data)
            adb('push',str(f),HOME+'/'+name)
            shell('am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file://'+HOME+'/'+name,check=False)
    shell('truncate','-s','165000000',HOME+'/AtlasOversize.pdf')
    shell('am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file://'+HOME+'/AtlasOversize.pdf',check=False)

def scenario(title, fn):
    print('ATLAS CASE',title,flush=True)
    start=len(assertions)
    try:
        reset()
        fn()
        cases.append(dict(name=title,status='PASS',assertions=len(assertions)-start))
    except Exception as e:
        cases.append(dict(name=title,status='FAIL',reason=str(e),assertions=len(assertions)-start))
        print('ATLAS CASE FAILED',title,str(e),flush=True)
        try: shot('FAIL '+title,title,'failure')
        except Exception: pass

def search():
    tap('Search documents'); clear_input('notfoundatlas')
    ensure(bool(wait('No matching documents')),'Search explains no matches.')
    shot('Library search no match','Library')
    tap('Search documents'); clear_input('Practice')
    ensure(bool(wait('Practice')),'Search matches a known title.')
    shot('Library search matched','Library')
    tap('Search documents');clear_input()
    wait('Practice')

def pickers():
    before=files()
    tap('Import PDF')
    ensure(identify_external('picker'),'PDF import opens Android DocumentsUI.')
    shot('System PDF import picker','Import','system')
    press(4);wait('Your documents')
    ensure(files()==before,'Canceling import preserves Library entries.')
    tap('Practice');wait('PDF page 1 of 2')
    tap('Save a copy');wait('Save')
    shot('System export location','Export','system')
    press(4);wait('Share PDF')
    ensure(files()==before,'Canceling export leaves Library unchanged.')
    tap('Share PDF')
    ensure(identify_external('share'),'Share opens the Android chooser.')
    shot('System share chooser','Share','system')
    press(4);wait('Share PDF')

def file_error(name, labels, title):
    before=files()
    tap('Import PDF')
    pick(name)
    ensure(bool(wait(*labels,wait_for=30)),title+' shows an error.')
    shot(title,'Import')
    close_dialog()
    wait('Your documents')
    ensure(files()==before,title+' created no Library file.')

def create_photos():
    before=files()
    tap('Photos to PDF')
    ensure(identify_external('picker'),'Photos action opens the system picker.')
    shot('System photo picker','Photos','system')
    pick('AtlasPhotoA.png',long=True,second='AtlasPhotoB.png')
    wait('PDF page 1 of 2',wait_for=30)
    shot('Photos PDF first page','Photos')
    tap('Next page'); wait('PDF page 2 of 2')
    shot('Photos PDF second page','Photos')
    after=files()
    ensure(sum(x.startswith('Photos ') for x in set(after)-set(before))==1,'Two selected photos produced one two-page document.')
    tap('Back'); wait('Your documents')
    before=files();tap('Photos to PDF');pick('AtlasBroken.png')
    wait("Couldn’t finish","Couldn't finish",wait_for=20)
    shot('Unreadable photo recovery','Photos')
    close_dialog();wait('Your documents')
    ensure(files()==before,'Invalid image created no Library file.')

def camera():
    before=files()
    tap('Scan')
    time.sleep(.8)
    for _ in range(6):
        nodes=dump()
        if locate(nodes,['Camera not available']):
            shot('Camera unavailable fallback','Camera')
            close_dialog();wait('Your documents')
            ensure(files()==before,'Unavailable camera leaves Library unchanged.')
            raise RuntimeError('Emulator has no ACTION_IMAGE_CAPTURE handler; physical camera not covered.')
        option=locate(nodes,['While using the app','Only this time','permission_allow_foreground_only_button'])
        if option:coord(option);time.sleep(.4);continue
        option=locate(nodes,['No thanks','Not now','Skip'])
        if option:coord(option);time.sleep(.3);continue
        if locate(nodes,['Shutter','Capture','Take photo','shutter_button','shutter']):break
        time.sleep(.4)
    if not any('camera' in n.get('package','').casefold() for n in dump()):
        wait('Shutter','Capture','Take photo','shutter_button',wait_for=8)
    shot('Emulator camera viewfinder','Camera','system')
    press(4); wait('Your documents')
    ensure(files()==before,'Canceling camera creates no document.')
    tap('Scan')
    shutter=wait('Shutter','Capture','Take photo','shutter_button','shutter',wait_for=16)
    coord(shutter)
    action=wait('Done','OK','Use photo','Confirm','done_button','btn_done','btn_done_save','capture_done_button','confirm_button',wait_for=18)
    shot('Camera captured photo confirmation','Camera','system')
    coord(action)
    wait('PDF page 1 of 1',wait_for=30)
    shot('Camera scan saved as PDF','Camera')
    ensure(sum(n.startswith('Scan ') for n in set(files())-set(before))==1,'Camera result created one readable PDF.')

def compression():
    tap('Tools');tap('Compress a PDF');wait('Choose a PDF')
    shot('Choose a Library PDF','Compression')
    tap('Practice');wait('Compress PDF')
    shot('Compression input','Compression')
    tap('Find a smaller copy');time.sleep(.6)
    shot('Compression invalid target','Compression')
    hit=wait('Enter a whole number from 1 to 150,000.')
    ensure(bool(hit),'Empty target is rejected with a visible error.')
    tap('Target size in kilobytes');clear_input('1')
    tap('Find a smaller copy');wait('Above target',wait_for=30)
    tap('Original');wait('Close')
    shot('Full-size original comparison','Compression')
    tap('Close');tap('Smaller copy');wait('Close')
    shot('Full-size compressed comparison','Compression')
    tap('Close');tap('Try another size');wait('Compress PDF')
    ensure(bool(wait('Compress PDF')),'Retry returns to the size form.')
    tap('Back');wait('Tools')
    tap('Import PDF');pick('AtlasTiny.pdf');wait('PDF page 1 of 1')
    tap('Back');wait('Your documents')
    tap('Tools');tap('Compress a PDF');tap('AtlasTiny')
    tap('Target size in kilobytes');clear_input('1')
    tap('Find a smaller copy');wait('No smaller copy',wait_for=30)
    ensure(not locate(dump(),['Keep this copy']),'No-gain result cannot be saved as a smaller copy.')
    shot('Compression no size gain','Compression')
    tap('Back to settings');wait('Compress PDF')

def cancel_compression():
    tap('Import PDF');pick('AtlasCancel.pdf')
    wait('PDF page 1 of 44',wait_for=35)
    tap('Back');wait('Your documents')
    before=files()
    tap('Tools');tap('Compress a PDF');tap('AtlasCancel')
    tap('Target size in kilobytes');clear_input('1')
    coord(wait('Find a smaller copy'))
    shot('Compression running','Compression',settle=.26)
    tap('Cancel',wait_for=12)
    wait('Find a smaller copy',wait_for=30)
    ensure(files()==before,'Canceled compression publishes no copy.')
    shot('Compression canceled returns to settings','Compression')

def deletion():
    before=files()
    tap('Search documents');clear_input('Practice')
    for _ in range(5):
        found=locate(dump(),['Practice'])
        if found:
            coord(found)
            break
        scroll_view()
    else: raise AssertionError('Fixture is not visible after scrolling Library search.')
    wait('PDF page 1 of 2')
    tap('More actions');wait('Document actions')
    shot('Document actions menu','Viewer')
    tap('Delete from Library');wait('Delete this PDF?')
    shot('Delete confirmation','Viewer')
    tap('Keep file')
    ensure(files()==before,'Keep file leaves the Library unchanged.')
    tap('More actions');tap('Delete from Library');tap('Delete')
    wait('Your documents')
    after=files()
    ensure('Practice.pdf' not in after and len(after)==len(before)-1,'Delete removes only the selected Library file.')
    external=shell('find',HOME,'/sdcard/Documents','-maxdepth','2','-type','f','-name','Practice*.pdf',check=False).splitlines()
    ensure(len(external)>=2,'Exported and source copies remain outside the Library.')
    shot('Library after protected deletion','Library')

def themes():
    tap('Switch to dark theme');wait('Switch to light theme')
    shot('Dark library','Library')
    tap('Tools');wait('Compress a PDF')
    shot('Dark tools','Tools')
    tap('Compress a PDF');wait('Choose a PDF')
    shot('Dark app dialog','Tools')
    tap('Cancel')
    tap('Switch to light theme');wait('Switch to dark theme')
    shot('Tools back in light theme','Tools')

def empty_actions():
    last=files()
    shell('pm','clear',PK)
    shell('am','start','-W',ENTRY)
    wait('Start with a scan')
    tap('Tools');tap('Compress a PDF');wait('Add a PDF first')
    shot('Compression with an empty Library','Compression')
    close_dialog()
    ensure(not [x for x in files() if x.endswith('.pdf')],'Empty Library guard creates no document.')
    ensure(any(x.endswith('.pdf') for x in last),'Reset happened only after other fictional journeys.')

def main():
    if shell('getprop','ro.kernel.qemu') != '1':raise RuntimeError('Atlas must run on a disposable Android emulator.')
    stage()
    for label, fn in [
        ('Library search',search),('PDF picker cancellation, export cancellation, and share chooser',pickers),
        ('Damaged PDF handling',lambda:file_error('AtlasDamaged.pdf',["Couldn’t read this PDF","Couldn't read this PDF"],'Unreadable PDF recovery')),
        ('Oversized PDF handling',lambda:file_error('AtlasOversize.pdf',['File is too large'],'Oversize PDF recovery')),
        ('Multi-photo conversion and malformed photo',create_photos),
        ('Camera capture and cancellation',camera),('Compression input, full comparison, and no gain',compression),
        ('Compression cancellation',cancel_compression),('Theme navigation',themes),
        ('Document delete and keep',deletion),('Empty Library compression guard',empty_actions),
    ]: scenario(label,fn)
    (OUT/'atlas.json').write_text(json.dumps(dict(screens=shots,cases=cases,assertions=assertions),indent=2),encoding='utf-8')
    print('ATLAS TOTALS',len(shots),'screens,',len(cases),'scenarios,',sum(x['passed'] for x in assertions),'passed assertions',flush=True)
    if any(c['status']=='FAIL' for c in cases):raise SystemExit(1)

if __name__=='__main__':main()
