import json,re
from pathlib import Path
BASE=Path(__file__).resolve().parent
ROOT=BASE.parent
meta=json.loads((ROOT/'integracion-seguridad/servicios.json').read_text(encoding='utf-8-sig'))
def balanced(s,start,op='(',cl=')'):
    level=0; quote=None; escape=False
    for i in range(start,len(s)):
        c=s[i]
        if quote:
            if escape:escape=False
            elif c=='\\':escape=True
            elif c==quote:quote=None
        elif c in "\"'":quote=c
        elif c==op:level+=1
        elif c==cl:
            level-=1
            if level==0:return i+1
    raise ValueError(s[start:start+80])
def ann(s,m):
    i=m.end()
    while i<len(s) and s[i].isspace():i+=1
    return (s[i:balanced(s,i)],balanced(s,i)) if i<len(s) and s[i]=='(' else ('',i)
def path(a):
    m=re.search(r'(?:value|path)\s*=\s*"([^"]*)"',a)
    if m:return m[1]
    m=re.match(r'\(\s*"([^"]*)"',a)
    return m[1] if m else ''
out=[]
for svc in meta:
    root=Path(svc['original']);endpoints=[];dtos=[]
    for f in sorted((root/'src/main/java').rglob('*.java')):
        s=f.read_text(encoding='utf-8-sig')
        if '/controller/' in f.as_posix():
            # Commented legacy mappings must not become requests.
            s=re.sub(r'/\*.*?\*/',lambda m:'\n'*m[0].count('\n'),s,flags=re.S)
            s=re.sub(r'(?m)^\s*//.*$','',s)
            cl=re.search(r'\bclass\s+(\w+)',s)
            prefix=''
            if cl:
                m=re.search(r'@RequestMapping\b',s[:cl.start()])
                if m:prefix=path(ann(s,m)[0])
            for m in re.finditer(r'@(Get|Post|Put|Delete|Patch)Mapping\b',s):
                a,end=ann(s,m);route='/'+('/'.join([prefix.strip('/'),path(a).strip('/')])).strip('/')
                tail=s[end:]
                decl=re.search(r'public\s+([A-Za-z0-9_.$<>,?\[\]\s]+?)\s+(\w+)\s*\(',tail)
                if not decl:raise ValueError(f)
                paramstart=end+decl.end()-1;paramend=balanced(s,paramstart)
                signature=' '.join(s[end+decl.start()+7:paramend].split())
                bodystart=s.index('{',paramend);body=s[bodystart:balanced(s,bodystart,'{','}')]
                status='201' if re.search(r'HttpStatus.CREATED|ResponseEntity.created',body) else '204' if 'noContent()' in body else '202' if 'accepted()' in body else '200'
                endpoints.append(dict(method=m[1].upper(),path=route,signature=signature,name=decl[2],annotation=a,
                  file=f.relative_to(root).as_posix(),line=s[:m.start()].count('\n')+1,status=status))
        if '/dto/' in f.as_posix() or '/enums/' in f.as_posix() or '/entity/Estado' in f.as_posix():
            clean=re.sub(r'^import .*$','',s,flags=re.M)
            clean=re.sub(r'@(?:Getter|Setter|Data|NoArgsConstructor|AllArgsConstructor|Builder)\b','',clean)
            dtos.append(dict(file=f.relative_to(root).as_posix(),text=clean.strip()))
    props=(root/'src/main/resources/application.properties').read_text(encoding='utf-8-sig')
    name=re.search(r'(?m)^spring.application.name=(.*)',props)[1].strip()
    port=re.search(r'(?m)^server.port=(.*)',props)[1].strip()
    item=dict(id=svc['id'],root=str(root),package=svc['package'],name=name,port=port,endpoints=endpoints,dtos=dtos)
    out.append(item)
    lines=[f"{e['method']} {e['path']} | {e['name']} | {e['signature']}" for e in endpoints]
    (BASE/svc['id']/'rutas.txt').write_text('\n'.join(lines),encoding='utf-8')
(BASE/'inventario.json').write_text(json.dumps(out,ensure_ascii=False,indent=2),encoding='utf-8')
print('\n'.join(f"{s['id']}: {len(s['endpoints'])} rutas" for s in out))
print("TOTAL",sum(len(s['endpoints']) for s in out))
