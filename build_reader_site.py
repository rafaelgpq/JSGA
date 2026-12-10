#!/usr/bin/env python3
"""Render six reader documents from repository Markdown; deploy only reader assets and all three optional JavaDoc editions."""
import argparse,html,json,os,re,shutil,unicodedata
from pathlib import Path
from urllib.parse import urlsplit,unquote,quote
import mistune
from bs4 import BeautifulSoup
PAGES=[('README.md','index.html','Start here'),('guide/02-genetic-algorithms.md','guide/02-genetic-algorithms.html','Genetic algorithms'),('guide/01-getting-started.md','guide/01-getting-started.html','Getting started'),('guide/03-architecture-and-api.md','guide/03-architecture-and-api.html','Architecture & API'),('guide/04-research-and-results.md','guide/04-research-and-results.html','Research & results'),('guide/05-verification-and-reference.md','guide/05-verification-and-reference.html','Verification & reference')]
BASE='https://github.com/rafaelgpq/JSGA/blob/592562f8346369e583a857870423b5566c005d73/'
PAGES_URL='https://rafaelgpq.github.io/JSGA/'
CSS='''*{box-sizing:border-box}body{margin:0;font:17px/1.65 system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif;color:#17283b;background:#f4f7fa}a{color:#075985;text-underline-offset:3px}a:focus-visible,summary:focus-visible,input:focus-visible{outline:3px solid #b45309;outline-offset:3px}.skip{position:absolute;left:-9999px}.skip:focus{left:1rem;top:1rem;background:white;padding:10px;z-index:10}header{background:#122d43;color:white;padding:1rem max(1rem,calc((100% - 1060px)/2))}.brand{font-size:1.45rem;font-weight:750;letter-spacing:.02em;color:white;text-decoration:none}.tagline{color:#d4e4ed;font-size:.9rem;margin:0}.nav{display:flex;gap:.45rem;flex-wrap:wrap;margin-top:.9rem}.nav a{color:#e0f2fe;padding:.35rem .6rem;border-radius:5px;text-decoration:none;font-size:.92rem}.nav a[aria-current=page]{background:#d7ebee;color:#123c42;font-weight:700}.layout{max-width:1060px;margin:1.4rem auto;padding:0 1rem;display:grid;grid-template-columns:minmax(0,1fr) 220px;gap:1.25rem;align-items:start}main{min-width:0;background:white;border:1px solid #dce4eb;border-radius:10px;padding:clamp(1rem,3vw,2.15rem);overflow-wrap:anywhere}.toc{background:#eaf1f5;border:1px solid #dce4eb;border-radius:8px;padding:1rem;font-size:.91rem;position:sticky;top:1rem;max-height:calc(100vh - 2rem);overflow:auto}.toc ul{padding-left:1.2rem;margin:.5rem 0}.toc li{margin:.4rem 0}h1,h2,h3{color:#14364b;line-height:1.25;scroll-margin-top:1rem}h1{font-size:clamp(1.65rem,3.5vw,2.25rem);margin-top:0}h2{border-bottom:1px solid #dce4eb;padding-bottom:.4rem;margin-top:2.2rem}h3{margin-top:1.6rem}p{margin:0 0 1rem}pre{background:#162b3d;color:#eef6fb;padding:1rem;border-radius:7px;overflow:auto;font-size:.86rem;line-height:1.5;white-space:pre}code{font-family:ui-monospace,SFMono-Regular,Consolas,monospace;font-size:.9em}p code,td code,li code{background:#edf2f7;padding:.12em .25em;border-radius:3px}table{border-collapse:collapse;width:100%;font-size:.91rem}th,td{border-bottom:1px solid #dce4eb;text-align:left;vertical-align:top;padding:.65rem .7rem}th{background:#eaf1f5;color:#16384c}tbody tr:nth-child(even){background:#f8fafc}.table-wrap{overflow-x:auto;margin:1.1rem 0}figure{margin:1.5rem 0;background:#f7fafc;border:1px solid #dce4eb;border-radius:8px;padding:1rem}figure img{display:block;max-width:100%;height:auto;margin:0 auto}figcaption{color:#344c60;font-size:.92rem;margin-top:.6rem}figcaption p{margin:.5rem 0}.zoom{font-size:.85rem}footer{max-width:1060px;margin:1.2rem auto 2rem;padding:0 1rem;font-size:.88rem;color:#4d6578}.next{display:flex;flex-wrap:wrap;justify-content:space-between;gap:1rem;border-top:1px solid #dce4eb;margin-top:2rem;padding-top:1rem}details{border:1px solid #dce4eb;border-radius:7px;margin:1rem 0;padding:.7rem .9rem}summary{font-weight:650;cursor:pointer;color:#14364b}.searchbox{margin:0 0 1rem;background:#eaf1f5;border-radius:7px;padding:.7rem}.searchbox input{width:100%;font:inherit;padding:.4rem;border:1px solid #7e96a6;border-radius:4px}@media(max-width:800px){.layout{display:flex;flex-direction:column}.toc{position:static;max-height:none;width:100%;order:1}main{width:100%}header{padding:1rem}.nav a{font-size:.88rem}.table-wrap{max-width:100%}figure{padding:.55rem}}@media(prefers-color-scheme:dark){body{background:#111c27;color:#e1ebf4}main{background:#1a2b3a;border-color:#3a5064}h1,h2,h3,summary{color:#d9edf4}a{color:#8edcf5}.toc,.searchbox,figure{background:#213848;border-color:#435c6d}figure img{background:white}figcaption,footer{color:#b5ccda}th{background:#254254;color:#e1ebf4}tbody tr:nth-child(even){background:#213646}td,th,h2,.next,details{border-color:#3a5064}p code,td code,li code{background:#294456}}'''

def slug(s):return re.sub(r'[^\w\- ]','',unicodedata.normalize('NFKC',s).lower()).strip().replace(' ','-') or 'section'
def relative(source,target):return quote(os.path.relpath(target,Path(source).parent).replace(os.sep,'/'),safe='/.-_~')
def main():
 p=argparse.ArgumentParser(description=__doc__);p.add_argument('--repo',type=Path,default=Path.cwd());p.add_argument('--output',type=Path,required=True);a=p.parse_args();root=a.repo.resolve();out=a.output.resolve()
 if out==root or root in out.parents and out.parts[-1] not in ('_site','reader-preview'):raise SystemExit('Use a dedicated new _site or reader-preview directory, or a location outside the repository.')
 if out.exists():raise SystemExit(f'Output already exists: {out}')
 out.mkdir(parents=True); mapping={x:y for x,y,_ in PAGES};md=mistune.create_markdown(escape=True,plugins=['table','strikethrough']);assets=set();pages=[]
 for i,(src,dst,navtitle) in enumerate(PAGES):
  source=root/src; soup=BeautifulSoup(md(source.read_text(encoding='utf-8')),'html.parser'); title=soup.h1.get_text(' ',strip=True);counts={}
  # The Markdown has its own cross-links for GitHub; use the shared web nav instead.
  first=soup.h1.find_next_sibling('p');
  if first and len(first.find_all('a'))>=5:first.decompose()
  for h in soup.find_all(re.compile('^h[1-6]$')):
   k=slug(h.get_text(' ',strip=True));n=counts.get(k,0);counts[k]=n+1;h['id']=k if not n else f'{k}-{n}'
  for node in soup.find_all(['a','img']):
   attr='href' if node.name=='a' else 'src';v=node.get(attr,'');u=urlsplit(v)
   if v==PAGES_URL:node[attr]=relative(dst,'index.html');continue
   if v in {PAGES_URL+f'api/{edition}/index.html' for edition in ('public','developer','test')}:node[attr]=relative(dst,v.removeprefix(PAGES_URL));continue
   if u.scheme or u.netloc or not u.path:continue
   target=(source.parent/unquote(u.path)).resolve();key=target.relative_to(root).as_posix()
   if not target.is_file():raise SystemExit(f'Missing source link: {src} -> {key}')
   fragment=('#'+u.fragment) if u.fragment else ''
   if key in mapping:node[attr]=relative(dst,mapping[key])+fragment
   elif node.name=='img' or target.suffix.lower() in ('.svg','.png','.jpg','.jpeg','.webp'):
    assets.add(key);node[attr]=relative(dst,key)+fragment
   else:node[attr]=BASE+quote(key,safe='/.-_~')+fragment
  for table in soup.find_all('table'):
   wrapper=soup.new_tag('div',attrs={'class':'table-wrap','tabindex':'0','role':'region','aria-label':'Scrollable data table'});table.wrap(wrapper)
  for img in list(soup.find_all('img')):
   img['loading']='lazy';img['decoding']='async';parent=img.parent
   if parent.name!='p':continue
   next_p=parent.find_next_sibling();fig=soup.new_tag('figure');parent.replace_with(fig);fig.append(img.extract());caption=soup.new_tag('figcaption')
   if next_p and next_p.name=='p' and next_p.get_text(' ',strip=True).startswith('How to read this figure.'):
    caption.append(next_p.extract())
   zoom=soup.new_tag('a',attrs={'href':img['src'],'class':'zoom','target':'_blank','rel':'noopener'});zoom.string='Open full-size figure';caption.append(zoom);fig.append(caption)
  headings=[(h['id'],h.get_text(' ',strip=True)) for h in soup.find_all('h2')];toc=''.join(f'<li><a href="#{html.escape(k)}">{html.escape(t)}</a></li>' for k,t in headings)
  nav=''.join(f'<a href="{relative(dst,link)}"'+(' aria-current="page"' if link==dst else '')+f'>{html.escape(label)}</a>' for _,link,label in PAGES)
  prevnext=''.join(f'<a href="{relative(dst,PAGES[k][1])}">{prefix}{html.escape(PAGES[k][2])}{suffix}</a>' for k,prefix,suffix in [(i-1,'← ','') ,(i+1,'',' →')] if 0<=k<len(PAGES))
  q=out/dst;q.parent.mkdir(parents=True,exist_ok=True);q.write_text(f'<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>{html.escape(title)} | JSGA</title><meta name="description" content="JSGA: Java evolutionary computation documentation, examples and scientific results"><link rel="stylesheet" href="{relative(dst,"reader.css")}"></head><body><a class="skip" href="#main">Skip to content</a><header><a class="brand" href="{relative(dst,"index.html")}">JSGA · Java Simple Genetic Algorithm</a><p class="tagline">Finding better solutions with Java · By Rafael Padron</p><nav class="nav" aria-label="Main navigation">{nav}</nav></header><div class="layout"><main id="main">{soup}<nav class="next" aria-label="Previous and next guides">{prevnext}</nav></main><aside class="toc"><strong>On this page</strong><ul>{toc}</ul><a href="{relative(dst,"api/public/index.html")}">Public Java API reference</a></aside></div><footer><a href="https://github.com/rafaelgpq/JSGA">GitHub repository</a> · <a href="{BASE}LICENSE">License and attribution</a> · Experimental results are limited to their recorded scope.</footer></body></html>',encoding='utf-8');pages.append(dst)
 for key in assets:
  target=out/key;target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(root/key,target)
 shutil.copytree(root/'api',out/'api');(out/'reader.css').write_text(CSS,encoding='utf-8');(out/'.nojekyll').touch()
 # The generated API theme links to the old portal. Rewrite only those home links in the deployment copy.
 for file in (out/'api').rglob('*.html'):
  content=file.read_text(encoding='utf-8'); replaced=re.sub(r'href="(?:\.\./)+site/index\.html"',lambda m:'href="'+relative(file.relative_to(out),'index.html')+'"',content)
  if replaced!=content:file.write_text(replaced,encoding='utf-8')
 # Compatibility paths for bookmarks from the former site; not additional reader guides.
 aliases={'site/index.html':'index.html','site/visual-atlas.html':'guide/04-research-and-results.html'}
 for old,new in aliases.items():
  dest=out/old;dest.parent.mkdir(parents=True,exist_ok=True);href=relative(old,new)
  dest.write_text(f'<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta http-equiv="refresh" content="0; url={href}"><title>JSGA documentation moved</title></head><body><p>The documentation has moved. <a href="{href}">Open the updated guide.</a></p></body></html>',encoding='utf-8')
 # Check all relative HTML links, resources and fragment anchors in deployed output.
 errors=[];checked=0;anchor_checks=0;cache={}
 def parsed(file):
  if file not in cache:cache[file]=BeautifulSoup(file.read_text(errors='replace'),'html.parser')
  return cache[file]
 for file in sorted(out.rglob('*.html')):
  soup=parsed(file)
  for n in soup.find_all(['a','link','img','script']):
   v=n.get('href') or n.get('src');
   if not v:continue
   u=urlsplit(v)
   if u.scheme or u.netloc:continue
   t=(file.parent/unquote(u.path)).resolve() if u.path else file
   if t.is_dir():t=t/'index.html'
   checked+=1
   if not t.is_file() or not t.is_relative_to(out):errors.append([str(file.relative_to(out)),v]);continue
   if u.fragment and t.suffix=='.html':
    anchor_checks+=1;name=unquote(u.fragment);s=parsed(t)
    if not s.find(id=name) and not s.find('a',attrs={'name':name}):errors.append([str(file.relative_to(out)),v])
 report={'reader_pages':len(pages),'figures':len(assets),'api_files_by_edition':{edition:sum(x.is_file() for x in (out/'api'/edition).rglob('*')) for edition in ('public','developer','test')},'local_link_checks':checked,'anchor_checks':anchor_checks,'broken_links':errors}
 print(json.dumps(report,indent=2));
 if errors:raise SystemExit(1)
if __name__=='__main__':main()
