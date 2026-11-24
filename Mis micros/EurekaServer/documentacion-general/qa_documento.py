from pathlib import Path
from pypdf import PdfReader
from pdf2image import convert_from_path
from PIL import Image,ImageOps,ImageDraw
import json,re
BASE=Path(__file__).resolve().parent
OUT=BASE/'render'
PDF=OUT/'Guia_general_EventoITCH.pdf'
POPPLER=r'C:\Program Files\WindowsApps\OpenAI.CodexPrimaryRuntime.v26-1118-904-0_26.1118.904.0_x64__3k8sg7r9htsxt\dependencies\native\poppler\Library\bin'
reader=PdfReader(PDF)
report=[]
for i,page in enumerate(reader.pages,1):
    text=page.extract_text() or ''
    report.append({'pagina':i,'caracteres':len(text),'palabras':len(text.split()),
      'error_de_campo':bool(re.search(r'Error!\s*(?:Bookmark|Reference)|Marcador no definido|Error de referencia',text,re.I)),
      'caracter_de_reemplazo':'\ufffd' in text})
assert not any(x['error_de_campo'] or x['caracter_de_reemplazo'] for x in report),report
paths=convert_from_path(str(PDF),dpi=144,fmt='png',output_folder=str(OUT),paths_only=True,
  poppler_path=POPPLER,thread_count=2,output_file='raster')
for i,path in enumerate(paths,1):
    p=Path(path);target=OUT/f'page-{i}.png'
    if p!=target:p.replace(target)
# Miniaturas solo para localizar páginas; la revisión final usa cada PNG completo.
for first in range(1,len(paths)+1,12):
    sheet=Image.new('RGB',(1020,1380),'#dddddd');draw=ImageDraw.Draw(sheet)
    for j,n in enumerate(range(first,min(first+12,len(paths)+1))):
        im=Image.open(OUT/f'page-{n}.png').convert('RGB');im.thumbnail((245,315))
        x=(j%4)*255+5;y=(j//4)*460+25
        sheet.paste(im,(x,y));draw.text((x,y-18),str(n),fill='black')
    sheet.save(OUT/f'indice-{first}.png')
(OUT/'control-texto.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('Paginas',len(reader.pages),'PNG',len(paths),'Minimo palabras',min(x['palabras'] for x in report))
