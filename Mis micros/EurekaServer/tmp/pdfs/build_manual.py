from pathlib import Path
import re, textwrap, html
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, PageBreak, Table, TableStyle, Preformatted, KeepTogether
from reportlab.platypus.tableofcontents import TableOfContents
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from pypdf import PdfReader

BASE=Path(__file__).resolve().parents[2]
OUT=BASE/'output'/'pdf'/'MANUAL-ENDPOINTS-EVENTOITCH.pdf'
OUT.parent.mkdir(parents=True, exist_ok=True)
FONT=Path('C:/Windows/Fonts')
for name, file in [('Body','arial.ttf'),('BodyBold','arialbd.ttf'),('BodyItalic','ariali.ttf'),('Code','consola.ttf')]:
    pdfmetrics.registerFont(TTFont(name,str(FONT/file)))
pdfmetrics.registerFontFamily('Body',normal='Body',bold='BodyBold',italic='BodyItalic',boldItalic='BodyBold')
NAVY=colors.HexColor('#16334A'); TEAL=colors.HexColor('#087F8C'); LIGHT=colors.HexColor('#F1F5F8')
styles=getSampleStyleSheet()
styles.add(ParagraphStyle(name='TextBody',fontName='Body',fontSize=9.5,leading=14,spaceAfter=7,textColor=NAVY))
styles.add(ParagraphStyle(name='Section',fontName='BodyBold',fontSize=20,leading=25,spaceAfter=16,textColor=NAVY,keepWithNext=True))
styles.add(ParagraphStyle(name='Subsection',fontName='BodyBold',fontSize=13,leading=18,spaceBefore=12,spaceAfter=9,textColor=TEAL,keepWithNext=True))
styles.add(ParagraphStyle(name='Endpoint',fontName='BodyBold',fontSize=11,leading=15,spaceBefore=12,spaceAfter=7,textColor=NAVY,keepWithNext=True))
styles.add(ParagraphStyle(name='CodeBlock',fontName='Code',fontSize=8,leading=11,backColor=LIGHT,borderPadding=9,spaceBefore=5,spaceAfter=13))
styles.add(ParagraphStyle(name='Cell',fontName='Body',fontSize=8,leading=11,textColor=NAVY,spaceAfter=0))
styles.add(ParagraphStyle(name='CellHead',parent=styles['Cell'],fontName='BodyBold',textColor=colors.white))
styles.add(ParagraphStyle(name='Cover',fontName='BodyBold',fontSize=34,leading=40,textColor=NAVY,spaceAfter=24))
styles.add(ParagraphStyle(name='CoverSub',fontName='Body',fontSize=16,leading=23,textColor=TEAL,spaceAfter=20))
styles.add(ParagraphStyle(name='TOCMain',fontName='Body',fontSize=11,leading=22,leftIndent=0,firstLineIndent=0,textColor=NAVY))

def inline(s):
    s=s.replace('\u2011','-').replace('\u2013','-').replace('\u2014','-')
    s=html.escape(s)
    s=re.sub(r'\[([^\]]+)\]\([^)]*\)',r'\1',s)
    s=re.sub(r'`([^`]+)`',r'<font name="Code">\1</font>',s)
    s=re.sub(r'\*\*(.+?)\*\*',r'<b>\1</b>',s)
    return s

class ManualDoc(SimpleDocTemplate):
    def afterFlowable(self,f):
        if isinstance(f,Paragraph) and f.style.name=='Section' and f.getPlainText()!='Contenido':
            text=f.getPlainText(); key='section-'+re.sub('[^a-zA-Z0-9]','-',text)
            self.canv.bookmarkPage(key)
            self.canv.addOutlineEntry(text,key,0,False)
            self.notify('TOCEntry',(0,text,self.page,key))

def chrome(c,doc):
    if doc.page==1:return
    w,h=A4;c.saveState()
    c.setStrokeColor(colors.HexColor('#CCD8DF'));c.line(48,h-43,w-48,h-43)
    c.setFont('BodyBold',8);c.setFillColor(TEAL);c.drawString(48,h-32,'EVENTOITCH  /  MANUAL DE API LOCAL')
    c.setFont('Body',8);c.setFillColor(NAVY);c.drawString(48,29,'Agenda · Inscripciones · QR · Soporte')
    c.drawRightString(w-48,29,str(doc.page));c.restoreState()

story=[Spacer(1,62),Paragraph('EVENTOITCH',styles['CoverSub']),Paragraph('Manual de uso<br/>de endpoints',styles['Cover']),Paragraph('Guía práctica para Postman',styles['CoverSub']),Spacer(1,15),Paragraph('Agenda · Inscripciones · Código QR<br/>Soporte y diagnóstico de Eureka',styles['TextBody']),Spacer(1,38),Paragraph('<b>44 endpoints de negocio + 2 consultas de diagnóstico</b><br/>Métodos, URLs, cuerpos JSON, respuestas y solución de errores.',styles['TextBody']),Spacer(1,18),Paragraph('Revisión: 20 de octubre de 2026<br/>Ejemplos locales con datos editables y sin variables de entorno.',styles['TextBody']),PageBreak(),Paragraph('Contenido',styles['Section'])]
toc=TableOfContents();toc.levelStyles=[styles['TOCMain']];story.extend([toc,PageBreak()])
lines=(BASE/'MANUAL-ENDPOINTS-EVENTOITCH.md').read_text(encoding='utf-8').splitlines()
i=0
while i<len(lines) and not lines[i].startswith('## 1. '): i+=1
first_section=True
while i<len(lines):
    line=lines[i].strip()
    if not line:i+=1;continue
    if line.startswith('```'):
        code=[];i+=1
        while i<len(lines) and not lines[i].startswith('```'):
            raw=lines[i].replace('\t','  ')
            code.extend(textwrap.wrap(raw,width=96,replace_whitespace=False,drop_whitespace=False,break_long_words=True,break_on_hyphens=False) or [''])
            i+=1
        story.append(KeepTogether([Preformatted('\n'.join(code),styles['CodeBlock'])]));i+=1;continue
    if line.startswith('|'):
        table=[]
        while i<len(lines) and lines[i].strip().startswith('|'):
            cells=[x.strip() for x in lines[i].strip().strip('|').split('|')]
            if not all(re.fullmatch(r'[:\- ]+',x or ' ') for x in cells):table.append(cells)
            i+=1
        n=len(table[0]);width=A4[0]-96
        widths=([width*.34,width*.66] if n==2 else [width*.17,width*.42,width*.41])
        if table[0][0]=='Método':widths=[width*.12,width*.49,width*.39]
        data=[[Paragraph(inline(x),styles['CellHead' if r==0 else 'Cell']) for x in row] for r,row in enumerate(table)]
        t=Table(data,colWidths=widths,repeatRows=1,hAlign='LEFT')
        t.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),NAVY),('ROWBACKGROUNDS',(0,1),(-1,-1),[colors.white,LIGHT]),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),7),('RIGHTPADDING',(0,0),(-1,-1),7),('TOPPADDING',(0,0),(-1,-1),7),('BOTTOMPADDING',(0,0),(-1,-1),7),('LINEBELOW',(0,0),(-1,0),.6,TEAL)]))
        story.extend([t,Spacer(1,12)]);continue
    h=re.match(r'^(#{2,4}) (.+)$',line)
    if h:
        level=len(h[1]);style={2:'Section',3:'Subsection',4:'Endpoint'}[level]
        if level==2:
            if not first_section:story.append(PageBreak())
            first_section=False
        story.append(Paragraph(inline(h[2]),styles[style]));i+=1;continue
    bullet=re.match(r'^(-|\d+\.)\s+(.+)',line)
    if bullet:
        label='•' if bullet[1]=='-' else bullet[1]
        story.append(Paragraph(inline(bullet[2]),styles['TextBody'],bulletText=label));i+=1;continue
    para=[line];i+=1
    while i<len(lines) and lines[i].strip() and not re.match(r'^(#|\||```|- |\d+\. )',lines[i]):
        para.append(lines[i].strip());i+=1
    p=Paragraph(inline(' '.join(para)),styles['TextBody'])
    next_line=i
    while next_line<len(lines) and not lines[next_line].strip():next_line+=1
    if next_line<len(lines) and lines[next_line].startswith('```'):p.keepWithNext=True
    story.append(p)

doc=ManualDoc(str(OUT),pagesize=A4,rightMargin=48,leftMargin=48,topMargin=62,bottomMargin=52,title='EventoITCH - Manual de uso de endpoints',author='EventoITCH')
doc.multiBuild(story,onFirstPage=chrome,onLaterPages=chrome)
pdf=PdfReader(str(OUT));text='\n'.join(p.extract_text() or '' for p in pdf.pages)
assert len(pdf.pages)>10
assert 'Fecha o horario sin sesion reservada' in text
assert 'Reprogramar' in text and 'PEGA_AQUI_EL_TOKEN_REAL' in text
print(f'PDF: {OUT}\nPaginas: {len(pdf.pages)}\nTexto extraido: {len(text)} caracteres')
