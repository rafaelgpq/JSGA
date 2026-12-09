#!/usr/bin/env python3
"""Private Phase 12 verification. Never mutate the original Git repository."""
import argparse, hashlib, json, os, pathlib, shutil, subprocess, sys, tempfile, zipfile
import xml.etree.ElementTree as ET
P=pathlib.Path
ROOT=P(__file__).resolve().parents[2]
def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()
def require(ok,msg):
    if not ok: raise RuntimeError(msg)
def run(cmd,cwd):
    return subprocess.check_output(cmd,cwd=cwd,stderr=subprocess.STDOUT,timeout=60)
def git(repo,*args):
    return run(['git','--no-optional-locks',*args],repo)
def logged(cmd,cwd,log,timeout=600):
    with log.open('wb') as f:
        rc=subprocess.run([str(x) for x in cmd],cwd=cwd,stdout=f,stderr=subprocess.STDOUT,timeout=timeout).returncode
    require(rc==0,f'command failed ({rc}); inspect {log.name}')
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('repo',type=P);p.add_argument('output',type=P);a=p.parse_args()
    repo=a.repo.resolve(strict=True);out=a.output.resolve();require(not out.is_relative_to(repo) and not out.is_relative_to(ROOT),'output must be outside repository and package');archive=P(str(out)+'.zip');require(not archive.exists(),'archive already exists');out.mkdir(parents=True,exist_ok=False)
    status={'accepted':False,'scope':'private documentation verification only','native_qualification':'locked','public_distribution':'not authorized'}
    try:
        manifest=(ROOT/'SHA256SUMS').read_text().splitlines()
        for line in manifest:
            h,rel=line.split('  ',1); target=(ROOT/rel).resolve();require(target.is_relative_to(ROOT) and target.is_file() and digest(target)==h,f'package hash mismatch: {rel}')
        status['manifest_entries']=len(manifest)
        expected=json.loads((ROOT/'documentation/evidence/step3/checkpoint-document-hashes.json').read_text())
        require(git(repo,'rev-parse','HEAD').decode().strip()==expected['commit'],'wrong live commit')
        require(git(repo,'rev-parse',expected['tag']+'^{commit}').decode().strip()==expected['commit'],'wrong peeled tag')
        require(git(repo,'rev-parse',expected['tag']).decode().strip()==expected['tag_object'],'wrong tag object')
        require(not git(repo,'status','--porcelain','--untracked-files=normal').strip(),'live repository is not clean')
        docs=out/'checkpoint-documents'
        for rel,h in expected['documents'].items():
            data=git(repo,'show',expected['commit']+':'+rel);require(hashlib.sha256(data).hexdigest()==h,f'checkpoint document mismatch: {rel}');f=docs/rel;f.parent.mkdir(parents=True,exist_ok=True);f.write_bytes(data)
        status['checkpoint_documents_verified']=len(expected['documents'])
        with tempfile.TemporaryDirectory(prefix='jsga-p12-') as tmp:
            work=P(tmp)/'JSGA';shutil.copytree(ROOT/'JSGA',work);wrapper=work/'mvnw';wrapper.chmod(wrapper.stat().st_mode|0o100)
            if os.name=='nt': raise RuntimeError('This verification recipe is for macOS/Linux, not Windows.')
            logged(['java','-version'],work,out/'java-version.log',60)
            require('version "21.' in (out/'java-version.log').read_text(errors='replace'),'JDK 21 required for this verification')
            # Do not invoke a wrapper bootstrap that may fetch Maven before -o takes effect.
            candidates=sorted((P.home()/'.m2/wrapper/dists').glob('apache-maven-3.9.6/**/bin/mvn'))
            installed=shutil.which('mvn')
            if installed: candidates.append(P(installed))
            maven=None
            for candidate in candidates:
                if candidate.is_file() and os.access(candidate,os.X_OK):
                    try:
                        version=run([str(candidate),'-version'],work).decode(errors='replace')
                        if 'Apache Maven 3.9.6 ' in version:
                            maven=candidate;(out/'maven-version.log').write_text(version);break
                    except (OSError,subprocess.SubprocessError): pass
            require(maven is not None,'cached or installed Maven 3.9.6 not found; no bootstrap attempted')
            logged([maven,'-o','-B','clean','verify'],work,out/'maven-verify.log',900)
            suites=[ET.parse(f).getroot() for f in sorted((work/'target/surefire-reports').glob('TEST-*.xml'))];counts={k:sum(int(x.get(k,'0')) for x in suites) for k in ('tests','failures','errors','skipped')};counts['suites']=len(suites);status['test_counts']=counts
            require(counts=={'tests':1022,'failures':0,'errors':0,'skipped':0,'suites':104},'unexpected test totals')
            report=ET.parse(work/'target/site/jacoco/jacoco.xml').getroot();cov={x.get('type'):{'covered':int(x.get('covered')),'missed':int(x.get('missed'))} for x in report.findall('counter')};status['coverage']=cov
            for kind,minimum in [('LINE',.95),('BRANCH',.85)]:
                c=cov[kind];require(c['covered']/(c['covered']+c['missed'])>=minimum,f'{kind} coverage below floor')
            shutil.copytree(work/'target/surefire-reports',out/'surefire-reports');shutil.copy2(work/'target/site/jacoco/jacoco.xml',out/'jacoco.xml')
            jar=work/'target/jsga-1.0-SNAPSHOT.jar';status['maven_jar_sha256']=digest(jar)
            for tool,name in [('run_examples.py','examples'),('run_restart_example.py','restart')]: logged([sys.executable,ROOT/'documentation/tools'/tool,jar,out/name],work,out/(name+'.log'),600)
            # Maven dependency plugin may not be cached: fail explicitly if unavailable.
            logged([maven,'-o','-B','dependency:build-classpath','-Dmdep.includeScope=test','-Dmdep.outputFile='+str(P(tmp)/'test-cp.txt')],work,out/'test-classpath.log',300)
            cp=os.pathsep.join([str(work/'target/classes'),str(work/'target/test-classes'),(P(tmp)/'test-cp.txt').read_text().strip()])
            argfile=P(tmp)/'test-sources.txt';argfile.write_text('\n'.join('"'+str(f)+'"' for f in sorted((work/'src/test/java').rglob('*.java')))+'\n')
            logged(['javadoc','-quiet','-private','-Xdoclint:all','-Xmaxwarns','10000','-encoding','UTF-8','-classpath',cp,'-d',out/'test-api','@'+str(argfile)],work,out/'test-doclint.log',600)
            status['test_javadoc_generated']=True
            warnings=[line for line in (out/'test-doclint.log').read_text(errors='replace').splitlines() if 'warning:' in line]
            status['test_javadoc_warnings']=len(warnings)
            status['test_javadoc_other_warnings']=[line for line in warnings if 'use of default constructor, which does not provide a comment' not in line]
            require(not status['test_javadoc_other_warnings'],'actionable test JavaDoc warnings; inspect test-doclint.log')
        require(git(repo,'rev-parse','HEAD').decode().strip()==expected['commit'] and not git(repo,'status','--porcelain','--untracked-files=normal').strip(),'live repository changed during verification')
        status['local_checks_passed']=True
    except Exception as e:
        status['error']=str(e);status['local_checks_passed']=False
    finally:
        (out/'status.json').write_text(json.dumps(status,indent=2)+'\n');shutil.make_archive(str(out),'zip',out);print(json.dumps(status,indent=2));print('EVIDENCE ZIP:',archive);print('SHA256:',digest(archive))
    return 0 if status.get('local_checks_passed') else 1
if __name__=='__main__': sys.exit(main())
