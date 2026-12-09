#!/usr/bin/env python3
"""Build a private, offline HTML portal. Build dependencies: mistune 3, beautifulsoup4."""
from pathlib import Path
import html,json,os,re,shutil,unicodedata
from urllib.parse import urlsplit,unquote,quote
import mistune
from bs4 import BeautifulSoup
ROOT=Path(__file__).resolve().parents[2]; DOC=ROOT/'documentation'; SITE=ROOT/'site'
md=mistune.create_markdown(escape=True,plugins=['table','strikethrough','task_lists'])
paths=[DOC/'README.md',*sorted((DOC/'guides').glob('*.md')),DOC/'reference/INDEX.md',DOC/'evidence/INDEX.md',*sorted((DOC/'maintainer').glob('*.md')),*sorted((DOC/'maintainer/future').glob('*.md'))]
paths=list(dict.fromkeys(paths)); mapping={p.resolve():SITE/('index.html' if p==DOC/'README.md' else p.relative_to(DOC).with_suffix('.html')) for p in paths}

def rel(a,b):return quote(os.path.relpath(b,a.parent).replace(os.sep,'/'),safe='/.-_~')
def slug(t):return re.sub(r'[^\w\- ]','',unicodedata.normalize('NFKC',t).lower()).strip().replace(' ','-') or 'section'
records=[]; errors=[]
for p in paths:
    target=mapping[p.resolve()]; target.parent.mkdir(parents=True,exist_ok=True)
    soup=BeautifulSoup(md(p.read_text(encoding='utf-8')),'html.parser'); title=soup.h1.get_text(' ',strip=True) if soup.h1 else p.stem
    counts={}
    for h in soup.find_all(re.compile('^h[1-6]$')):
        s=slug(h.get_text(' ',strip=True)); n=counts.get(s,0);counts[s]=n+1;h['id']=s if n==0 else f'{s}-{n}'
    for a in soup.find_all('a',href=True):
        u=urlsplit(a['href']);
        if u.scheme or u.netloc or not u.path:continue
        old=(p.parent/unquote(u.path)).resolve();new=mapping.get(old,old)
        if not old.exists():errors.append({'source':str(p.relative_to(ROOT)),'href':a['href']})
        a['href']=rel(target,new)+('?' +u.query if u.query else '')+('#'+u.fragment if u.fragment else '')
    for img in soup.find_all("img",src=True):
        u=urlsplit(img["src"])
        if not u.scheme and not u.netloc and u.path:
            old=(p.parent/unquote(u.path)).resolve(); img["src"]=rel(target,old)
            if not old.exists():errors.append({"source":str(p.relative_to(ROOT)),"href":img["src"]})
    headings=[(h['id'],h.get_text(' ',strip=True)) for h in soup.find_all(['h2','h3'])];toc=''.join(f'<li><a href="#{html.escape(k)}">{html.escape(t)}</a></li>' for k,t in headings)
    if toc: toc='<nav class="toc" aria-label="On this page"><strong>On this page</strong><ul>'+toc+'</ul></nav>'
    links=[('Home',SITE/'index.html'),('Getting started',mapping[(DOC/'guides/01-getting-started.md').resolve()]),('Concepts',mapping[(DOC/'guides/02-user-guide.md').resolve()]),('Examples',mapping[(DOC/'guides/03-problems-and-examples.md').resolve()]),('Workbook',mapping[(DOC/'guides/08-algorithm-workbook.md').resolve()]),('API',ROOT/'api/public/index.html'),('Developer API',ROOT/'api/developer/index.html'),('Future projects',mapping[(DOC/'maintainer/MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md').resolve()]),('Status',mapping[(DOC/'maintainer/STEP3-STATUS.md').resolve()])]
    nav=''.join(f'<a href="{rel(target,b)}">{html.escape(a)}</a>' for a,b in links)
    search='<section class="search" aria-label="Documentation search"><label for="q">Search the guides and maintainer documents</label><input id="q" type="search" placeholder="e.g. mutation, restart, selection" autocomplete="off"><p id="summary" role="status" aria-live="polite"></p><ul id="results"></ul><noscript>Search requires JavaScript; navigation links remain available.</noscript></section>'
    target.write_text(f'<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>{html.escape(title)} | JSGA</title><link rel="stylesheet" href="{rel(target,SITE/"style.css")}"></head><body><a class="skip" href="#main">Skip to content</a><header><div class="brand">JSGA <small>Private documentation · working edition</small></div><nav aria-label="Main navigation">{nav}</nav></header><main id="main">{search}{toc}{soup}<footer>Frozen Phase 11 implementation · no public redistribution authorized.</footer></main><script src="{rel(target,SITE/"search-index.js")}"></script><script src="{rel(target,SITE/"search.js")}"></script></body></html>',encoding='utf-8')
    records.append({'path':str(target.relative_to(SITE)).replace(os.sep,'/'),'title':title,'text':soup.get_text(' ',strip=True)})
(SITE/'search-index.js').write_text('window.JSGA_SEARCH='+json.dumps(records,ensure_ascii=True)+';\n')
(SITE/'search.js').write_text('''(()=>{const input=document.getElementById('q'), list=document.getElementById('results'), status=document.getElementById('summary');const base=new URL('./',document.currentScript.src);function search(){const words=input.value.toLowerCase().trim().split(/\\s+/).filter(Boolean);list.replaceChildren();if(!words.length){status.textContent='';return;}const hits=window.JSGA_SEARCH.filter(r=>words.every(w=>(r.title+' '+r.text).toLowerCase().includes(w)));status.textContent=`${hits.length} matching pages`;for(const r of hits.slice(0,30)){const li=document.createElement('li'),a=document.createElement('a');a.textContent=r.title;a.href=new URL(r.path,base).href;li.append(a);const text=r.text, i=Math.max(0,text.toLowerCase().indexOf(words[0])-45),s=document.createElement('p');s.textContent=(i?'…':'')+text.slice(i,i+180)+'…';li.append(s);list.append(li);}}input.addEventListener('input',search);})();''')
(SITE/'style.css').write_text('''*{box-sizing:border-box}html{font-family:system-ui,-apple-system,sans-serif;line-height:1.65;color:#1e293b;background:#f7f9fc}body{margin:0}header{background:#17344a;color:white;padding:1.3rem max(1.3rem,calc((100vw - 1050px)/2));}header .brand{font-size:1.6rem;font-weight:750}small{font-size:.85rem;font-weight:400;display:block}header nav{display:flex;flex-wrap:wrap;gap:.35rem 1.1rem;margin-top:.8rem}header a{color:#e2edf5}main{max-width:1000px;margin:1.5rem auto;padding:1.6rem 2rem;background:white;box-shadow:0 1px 5px #cbd5e1;border-radius:12px;overflow-wrap:anywhere}a{color:#075985;text-underline-offset:3px}a:focus-visible,input:focus-visible{outline:3px solid #bc6c25;outline-offset:3px}.skip{position:absolute;left:-10000px}.skip:focus{left:1rem;top:1rem;background:white;padding:.6rem;z-index:10}h1,h2,h3{line-height:1.25;color:#17344a;scroll-margin-top:1rem}h1{font-size:2rem}h2{margin-top:2rem;border-bottom:1px solid #e2e8f0;padding-bottom:.3rem}.search,.toc{background:#eef4f8;padding:1rem 1.3rem;border-radius:8px;margin-bottom:1.3rem}.search label{display:block;font-weight:650}.search input{width:100%;padding:.6rem;font:inherit;border:1px solid #64748b;border-radius:6px;background:white}.search ul{padding-left:1.25rem}.search li p{margin:.2rem 0 1rem;color:#334155}.toc ul{margin:.25rem 0}table{border-collapse:collapse;width:100%;display:block;overflow-x:auto}th,td{border:1px solid #cbd5e1;padding:.55rem .8rem;text-align:left;vertical-align:top}th{background:#e7eef4}pre{white-space:pre;overflow:auto;background:#122b3d;color:#edf4f8;padding:1rem;border-radius:7px}code{font-family:ui-monospace,monospace;font-size:.9em}p code,li code,td code{background:#f1f5f9;padding:0 .15em}footer{border-top:1px solid #cbd5e1;margin-top:3rem;padding-top:1rem;color:#475569;font-size:.9rem}@media(max-width:650px){main{padding:1rem;margin:0;border-radius:0}header{padding:1rem}h1{font-size:1.6rem}}@media print{header,.search,.toc,.skip{display:none}main{box-shadow:none;max-width:none}}''')
print(json.dumps({'pages':len(records),'unresolved_source_links':errors},indent=2))

# Reapply the offline visual design after rendering Markdown.
import subprocess, sys
subprocess.run([sys.executable, str(Path(__file__).with_name("enhance_site.py"))], check=True)
