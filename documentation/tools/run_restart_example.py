#!/usr/bin/env python3
"""Verify the documented persistent-island restart fixture against a library JAR."""
import argparse
from pathlib import Path
import subprocess
import re
import hashlib
import json

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar',type=Path)
    parser.add_argument('output',type=Path)
    args=parser.parse_args()
    jar=args.jar.resolve(strict=True)
    output=args.output.resolve(); output.mkdir(parents=True,exist_ok=False)
    fixture=Path(__file__).resolve().parents[1]/'examples'/'persistent-islands.properties'
    base=fixture.read_text(encoding='utf-8')
    def run(label,target,restore=None):
        props=dict(line.split('=',1) for line in base.splitlines() if line and not line.startswith('#'))
        props.update({'max.generations':str(target),'checkpoint.enabled':'true','checkpoint.file':label+'.chk','checkpoint.interval':'1','restart.enabled':'true' if restore else 'false'})
        if restore: props['restart.file']=restore+'.chk'
        config=output/(label+'.properties');config.write_text('\n'.join(k+'='+v for k,v in props.items())+'\n',encoding='utf-8')
        with (output/(label+'.txt')).open('wb') as f,(output/(label+'.stderr')).open('wb') as err:
            subprocess.run(['java','-Dfile.encoding=UTF-8','-cp',str(jar),'com.rafaelgpq.jsga.MainSimulator',str(config)],cwd=output,stdout=f,stderr=err,check=True,timeout=90)
    run('full',4);run('part',2)
    before=hashlib.sha256((output/'part.chk').read_bytes()).hexdigest();run('resumed',4,'part')
    after=hashlib.sha256((output/'part.chk').read_bytes()).hexdigest()
    def lines(label):return [line for line in (output/(label+'.txt')).read_text(encoding='utf-8').splitlines() if line.startswith('Persistent islands boundary')]
    full=lines('full');part=lines('part');resumed=lines('resumed')
    assert len(full)==15 and part+resumed==full,'Boundary trace mismatch'
    assert (output/'full.chk').read_bytes()==(output/'resumed.chk').read_bytes(),'Checkpoint mismatch'
    assert before==after,'Incoming checkpoint changed'
    result={'boundaries':len(full),'part_boundaries':len(part),'resumed_boundaries':len(resumed),'exact_final_checkpoint_match':True,'input_checkpoint_unchanged':True,'sha256':hashlib.sha256((output/'full.chk').read_bytes()).hexdigest()}
    (output/'verification.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps(result,indent=2))
if __name__=='__main__':main()
