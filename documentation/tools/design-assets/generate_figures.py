#!/usr/bin/env python3
"""Generate offline vector figures from included data. Requires matplotlib for rebuilding only."""
from pathlib import Path
import csv,re,math,statistics,html
from collections import defaultdict
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.ticker import MaxNLocator
ROOT=Path(__file__).resolve().parents[3]; DOC=ROOT/'documentation'; OUT=ROOT/'site/assets'; OUT.mkdir(parents=True,exist_ok=True)
plt.rcParams.update({'font.family':'DejaVu Sans','font.size':10,'axes.titlesize':15,'axes.titleweight':'bold','axes.titlepad':15,'axes.labelcolor':'#334155','axes.edgecolor':'#cbd5e1','axes.spines.top':False,'axes.spines.right':False,'xtick.color':'#475569','ytick.color':'#475569','text.color':'#17283c','svg.fonttype':'none','svg.hashsalt':'jsga-design-2026','figure.facecolor':'white','axes.facecolor':'white'})
C=['#087f72','#376ba3','#ba6c29','#7958a4','#62748a','#c44767']
def save(fig,name):
    fig.savefig(OUT/(name+'.svg'),format='svg',bbox_inches='tight',pad_inches=.24,metadata={'Date':None});plt.close(fig)
def axis(title,xlabel,ylabel,figsize=(8,4.4)):
    fig,ax=plt.subplots(figsize=figsize);ax.set_title(title,loc='left');ax.set_xlabel(xlabel);ax.set_ylabel(ylabel);ax.grid(axis='y',color='#e0e7ee',linewidth=.8);ax.set_axisbelow(True);return fig,ax
# PolicyComparison exact teaching example
text=(DOC/'evidence/step2/examples/PolicyComparison.txt').read_text(); results=defaultdict(dict)
for seed,mode,ones,cycles,calls in re.findall(r'seed=(\d+) policy=(\w+) ones=(\d+) cycles=(\d+) calls=(\d+)',text):
    assert int(calls)==254;results[int(seed)][mode]=int(ones)
fig,ax=axis('Same budget, different replacement policies','Seed','One bits (max = 64)');seeds=sorted(results); xs=list(range(len(seeds)))
for j,m in enumerate(['generational','steady']):
    bars=ax.bar([x+(j-.5)*.34 for x in xs],[results[s][m] for s in seeds],width=.34,color=[C[1],C[0]][j],label=['Generational','Steady state'][j]);ax.bar_label(bars,padding=3,fontsize=10)
ax.set_xticks(xs,seeds);ax.set_ylim(0,72);ax.legend(loc='upper center',bbox_to_anchor=(.5,-.18),ncol=2,frameon=False);save(fig,'policy-comparison')
# Archived final trap observations
with (DOC/'design-data/deceptive-trap.csv').open() as f: trap=list(csv.DictReader(f))
labels=['Crowding','Tournament 2','Tournament 8'];modes=['crowding','single2','single8']; colors=[C[0],C[1],C[2]]
rows=[r for r in trap if r['length']=='20' and r['population']=='64' and r['evaluations']=='4096']; vals=[sum(int(r['best_ever'])==0 for r in rows if r['mode']==m) for m in modes]; assert all(sum(r['mode']==m for r in rows)==10 for m in modes)
fig,ax=axis('Finding the 20-bit deceptive-trap optimum','Policy','Successful seeds (out of 10)');b=ax.bar(labels,vals,color=colors,width=.55);ax.set_ylim(0,10.8);ax.yaxis.set_major_locator(MaxNLocator(integer=True));ax.bar_label(b,labels=[f'{v}/10' for v in vals],padding=5);save(fig,'trap-success')
rows=[r for r in trap if r['length']=='80' and r['population']=='64' and r['evaluations']=='4096'];fig,ax=axis('Diversity retained in the 80-bit deceptive trap','Policy','Normalized pairwise Hamming distance');
for i,m in enumerate(modes):
    v=sorted(float(r['hamming']) for r in rows if r['mode']==m);assert len(v)==10;ax.scatter([i+(j-4.5)*.035 for j in range(len(v))],v,color=colors[i],s=32,alpha=.75);med=statistics.median(v);ax.hlines(med,i-.24,i+.24,color='#17283c',linewidth=3);ax.text(i, max(v)+.025,f'median {med:.3f}',ha='center',fontsize=9)
ax.set_xticks(range(3),labels);ax.set_ylim(0,.55);save(fig,'trap-diversity')
# All five seed trajectories aggregated per mode, one bit length. Epoch is NOT a matched work budget.
with (DOC/'design-data/packed-diagnostics.csv').open() as f: rows=list(csv.DictReader(f))
series=defaultdict(list)
for r in rows:
    if r['bits']=='128':series[(r['mode'],int(r['epoch']))].append(float(r['hamming']))
fig,ax=axis('Packed population diversity across epochs','Epoch (not equal objective work)','Median normalized Hamming distance',(8.6,4.8))
for i,m in enumerate(['deterministic','deceptive','consensus','migration','persistent-migration','persistent-control']):
    ep=sorted(e for (k,e) in series if k==m);assert all(len(series[m,e])==5 for e in ep);ax.plot(ep,[statistics.median(series[m,e]) for e in ep],label=m.replace('-',' '),color=C[i],linewidth=2.2,linestyle=['-','--','-.',':','-','--'][i]);
ax.set_ylim(0,.55);ax.legend(loc='upper center',bbox_to_anchor=(.5,-.21),ncol=2,frameon=False,fontsize=9);save(fig,'packed-diversity')
# Actual evaluation ledger, expressed in positive ones only if raw objective semantics allow it; retain raw objective.
text=(DOC/'evidence/step2/examples/BudgetAndObserver.txt').read_text();v=[tuple(map(int,m)) for m in re.findall(r'generation=(\d+) evaluations=(\d+) populationBest=(-?\d+)',text)]
fig,ax=axis('Observe progress at an explicit evaluation budget','Objective evaluations','Raw population-best score');ax.plot([r[1] for r in v],[r[2] for r in v],marker='o',color=C[0],linewidth=2.5);ax.axvline(28,color=C[2],linestyle='--',linewidth=1.5);ax.set_xticks([r[1] for r in v]);ax.set_xlim(7,32);ax.set_ylim(-76,-67)
for _,x,y in v:ax.annotate(str(y),(x,y),xytext=(0,10),textcoords='offset points',ha='center');
ax.text(28.3,-68,'Stop: budget',color=C[2],fontsize=9);save(fig,'evaluation-ledger')
fig,ax=axis('Binary entropy: maximum uncertainty at p = 0.5','Frequency of allele 1 (p)','Entropy (bits)');p=[i/200 for i in range(201)];H=lambda x: 0 if x in (0,1) else -x*math.log2(x)-(1-x)*math.log2(1-x);ax.fill_between(p,[H(x) for x in p],color='#dcefeb');ax.plot(p,[H(x) for x in p],color=C[0],linewidth=2.5);ax.scatter([0,.5,1],[0,1,0],color=C[1]);ax.set_xlim(0,1);ax.set_ylim(0,1.08);save(fig,'binary-entropy')
# Exact teaching tour.
fig,ax=plt.subplots(figsize=(7.5,4.5));ax.set_title('Four-city unit square: a known optimal tour',loc='left');pts=[(0,0),(1,0),(1,1),(0,1)];tour=[3,0,1,2,3];ax.plot([pts[i][0] for i in tour],[pts[i][1] for i in tour],color=C[0],linewidth=3);ax.scatter(*zip(*pts),s=600,color='#102a43',zorder=3)
for i,(x,y) in enumerate(pts):ax.text(x,y,str(i),color='white',weight='bold',ha='center',va='center',zorder=4)
for x,y in [(.5,-.08),(.5,1.08),(-.11,.5),(1.11,.5)]:ax.text(x,y,'1 unit',ha='center',va='center',color='#475569')
ax.text(.5,.5,'Closed length\n4.00 units',ha='center',va='center',fontsize=15,weight='bold',color=C[0]);ax.set(xlim=(-.28,1.28),ylim=(-.22,1.22),aspect='equal');ax.axis('off');save(fig,'tsp-tour')
# Hand-authored technical diagrams, no data claims.
def svg(name,w,h,body,desc):
    (OUT/(name+'.svg')).write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" role="img"><title>{html.escape(desc)}</title><defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path d="M0 0L10 5L0 10Z" fill="#718399"/></marker></defs>{body}</svg>')
def txt(x,y,t,size=15,fill='#17283c',weight=400,anchor='middle'):
    return f'<text x="{x}" y="{y}" font-family="system-ui, sans-serif" font-size="{size}" font-weight="{weight}" text-anchor="{anchor}" fill="{fill}">{html.escape(t)}</text>'
def node(x,y,w,h,title,sub='',color='#e7f3f1'):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="12" fill="{color}" stroke="#b7cbd3"/>'+txt(x+w/2,y+25,title,16,weight=700)+ (txt(x+w/2,y+46,sub,12,'#475569') if sub else '')
def arrow(x,y,x2,y2):return f'<path d="M{x} {y} L{x2} {y2}" stroke="#718399" stroke-width="2" fill="none" marker-end="url(#arrow)"/>'
bg=lambda w,h:f'<rect width="{w}" height="{h}" fill="#fff"/>'
b=bg(800,330)+txt(30,34,'The evolutionary cycle',20,weight=750,anchor='start')
for x,y,w,h,t,s in [(30,64,220,62,'Initialize','Create candidates'),(290,64,220,62,'Evaluate','Compute objective'),(550,64,220,62,'Select','Choose parents'),(550,184,220,62,'Vary + evaluate','Crossover · mutation · score'),(290,184,220,62,'Replace','Survivor policy'),(30,184,220,62,'Observe / stop','Budget or solved test')]:b+=node(x,y,w,h,t,s)
for a in [(250,95,290,95),(510,95,550,95),(660,126,660,184),(550,215,510,215),(290,215,250,215),(140,184,140,126)]:b+=arrow(*a)
b+=txt(400,292,'Conceptual loop: check stopping conditions; otherwise continue selection.',13,'#475569');svg('evolution-cycle',800,330,b,'Conceptual evolution cycle: initialize, evaluate, select, vary, replace, observe or stop.')
# Correct loop path: observe -> evaluate not initialize.
f=OUT/'evolution-cycle.svg';s=f.read_text().replace('M140 184 L140 126','M140 184 L140 153 L660 153 L660 126');f.write_text(s)
b=bg(800,402)+txt(30,32,'Two native Java execution paths',20,weight=750,anchor='start')
for x,t,s in [(30,'Packed binary simulator','GAucsd-derived'),(420,'Typed optimization API','GAlib-inspired')]:
    b+=node(x,58,350,62,t,s,'#e4f3f2' if x==30 else '#e6edf8')
for x,t,s in [(30,'Properties → MainSimulator','Packed genomes; raw and adjusted fitness'),(420,'Java caller → GeneticAlgorithm','OptimizationProblem<S>; evaluated slots'),(30,'Selection · gap · recombination','DPE · schema · diversity · reports'),(420,'Selection · crossover · mutation','Replacement · objective statistics'),(30,'Supported packed modes','Crowding and persistent islands'),(420,'OptimizationResult<S>','Direction, budget, observations')]:
    y=145 if '→' in t else (230 if 'Selection' in t else 315);b+=node(x,y,350,64,t,s,'#f4f7fa')
for x in [205,595]:
    for y in [120,209,294]:b+=arrow(x,y,x,y+25 if y==120 else y+21)
svg('architecture',800,402,b,'Two separate native Java engines, packed MainSimulator and typed GeneticAlgorithm.')
# Restart visual.
b=bg(800,282)+txt(30,35,'Checkpoint and restart: supported persistent islands',20,weight=750,anchor='start')
for y,l in [(82,'Uninterrupted'),(165,'Split + resumed')]:
    b+=txt(24,y+24,l,13,'#475569',700,'start')
    for i in range(5):
        x=175+122*i; b+=node(x,y,104,49,f'Epoch {i}','', '#dcebf6' if y==165 and i<3 else '#e2f3ec');
        if i<4:b+=arrow(x+104,y+24,x+122,y+24)
b+=txt(440,242,'Checkpoint boundary',13,'#376ba3',700)+txt(400,268,'Actual fixture: 15 boundary records and final checkpoint bytes agree.',13,'#475569');svg('restart',800,282,b,'Uninterrupted and resumed epoch sequences converge to identical final checkpoint bytes in the verified fixture.')
# Hero motif: chromosome strands / diversity, purely decorative.
b='';
for i in range(10):
    x=30+i*32; y=130+70*math.sin(i*.67); y2=130-70*math.sin(i*.67); b+=f'<line x1="{x}" y1="{y:.2f}" x2="{x}" y2="{y2:.2f}" stroke="#99d8d5" stroke-opacity=".55" stroke-width="3"/>'
for sign,color in [(1,'#9aebd7'),(-1,'#8ab8f2')]:
    points=' '.join(f'{30+i*32},{130+sign*70*math.sin(i*.67):.2f}' for i in range(10));b+=f'<polyline points="{points}" fill="none" stroke="{color}" stroke-width="3.4" stroke-linejoin="round"/>'
    for i in range(10):b+=f'<circle cx="{30+i*32}" cy="{130+sign*70*math.sin(i*.67):.2f}" r="6" fill="{color}" stroke="#17384b" stroke-width="2"/>'
b+=txt(174,237,'EVOLVE  /  EVALUATE  /  ADAPT',11,'#c6e9ed',700);svg('hero-genome',350,260,b,'Decorative genetic encoding motif.')
print('Generated',len(list(OUT.glob('*.svg'))),'SVG figures; trap success:',vals)
