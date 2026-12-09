#!/usr/bin/env python3
"""Launch the unmodified Phase 12 verifier; use JDK XML parser if Expat is unavailable."""
import argparse
import hashlib
import os
from pathlib import Path
import runpy
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

EXPECTED_VERIFIER = "9cfc6749eb9133b3816e7b961d07891423ee764bf6806dee3625e1e0dd369436"
JAVA = r'''
import java.io.File;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

public class JsgaReportReader {
    public static void main(String[] args) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        var builder = factory.newDocumentBuilder();
        for (int i = 0; i < args.length; i++) {
            var root = builder.parse(new File(args[i])).getDocumentElement();
            if (root.getTagName().equals("testsuite")) {
                System.out.printf("%d\ttestsuite", i);
                for (String k : new String[]{"tests", "failures", "errors", "skipped"}) {
                    System.out.print("\t" + number(root, k));
                }
                System.out.println();
            } else if (root.getTagName().equals("report")) {
                System.out.printf("%d\treport%n", i);
                for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
                    if (n instanceof Element c && c.getTagName().equals("counter")) {
                        String kind = c.getAttribute("type");
                        if (!kind.matches("[A-Z]+")) throw new IllegalArgumentException("Invalid counter type");
                        System.out.printf("%d\tcounter\t%s\t%s\t%s%n", i, kind, number(c,"covered"), number(c,"missed"));
                    }
                }
            } else throw new IllegalArgumentException("Unexpected XML root: " + root.getTagName());
        }
    }
    static String number(Element e, String name) {
        String val = e.getAttribute(name);
        if (!val.matches("[0-9]+")) throw new IllegalArgumentException("Missing or invalid " + name);
        return val;
    }
}
'''

def make_parser(work):
    src = work / 'JsgaReportReader.java'
    src.write_text(JAVA, encoding='utf-8')
    subprocess.run(['javac','-d',str(work),str(src)], check=True, timeout=60)
    original = ET.parse
    cache = {}
    def parse(source, parser=None):
        if not isinstance(source, (str, os.PathLike)) or parser is not None:
            return original(source, parser)
        path = Path(source).resolve(strict=True)
        if path not in cache:
            if path.name.startswith('TEST-') and path.suffix == '.xml':
                files = sorted(path.parent.glob('TEST-*.xml'))
            elif path.name == 'jacoco.xml':
                files = [path]
            else:
                return original(source, parser)
            output = subprocess.check_output(['java','-cp',str(work),'JsgaReportReader',*map(str,files)], text=True, timeout=120)
            roots = {}
            for line in output.splitlines():
                index, kind, *values = line.split('\t')
                i = int(index)
                if not 0 <= i < len(files):
                    raise ValueError('Invalid report index')
                if kind == 'testsuite' and len(values) == 4 and i not in roots:
                    roots[i] = ET.Element('testsuite', dict(zip(('tests','failures','errors','skipped'), values)))
                elif kind == 'report' and not values and i not in roots:
                    roots[i] = ET.Element('report')
                elif kind == 'counter' and len(values) == 3 and roots[i].tag == 'report':
                    if any(x.get('type') == values[0] for x in roots[i]):
                        raise ValueError('Duplicate report counter')
                    ET.SubElement(roots[i], 'counter', dict(zip(('type','covered','missed'),values)))
                else:
                    raise ValueError('Invalid XML report adapter output')
            if set(roots) != set(range(len(files))):
                raise ValueError('Missing XML report roots')
            for i, f in enumerate(files):
                cache[f.resolve()] = ET.ElementTree(roots[i])
        return cache[path]
    return parse

def selfcheck(parse, work):
    suite = work / 'TEST-example.xml'
    suite.write_text('<testsuite tests="4" failures="1" errors="2" skipped="0"><testcase/></testsuite>')
    report = work / 'jacoco.xml'
    report.write_text('<!DOCTYPE report SYSTEM "report.dtd"><report><package><counter type="LINE" covered="1" missed="8"/></package><counter type="LINE" covered="95" missed="5"/><counter type="BRANCH" covered="85" missed="15"/></report>')
    assert parse(suite).getroot().attrib == {'tests':'4','failures':'1','errors':'2','skipped':'0'}
    assert [(c.get('type'), c.get('covered'), c.get('missed')) for c in parse(report).getroot().findall('counter')] == [('LINE','95','5'),('BRANCH','85','15')]

def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('verifier',type=Path); ap.add_argument('repo',type=Path); ap.add_argument('output',type=Path)
    a = ap.parse_args()
    verifier = a.verifier.resolve(strict=True)
    if hashlib.sha256(verifier.read_bytes()).hexdigest() != EXPECTED_VERIFIER:
        raise SystemExit('STOP: original verifier SHA-256 mismatch')
    # Prefer existing working Python XML support; only replace parse on actual failure.
    try:
        ET.fromstring('<test/>')
        fallback = False
    except (ImportError, RuntimeError):
        fallback = True
    with tempfile.TemporaryDirectory(prefix='jsga-p12-xml-') as tmp:
        if fallback:
            ET.parse = make_parser(Path(tmp))
            selfcheck(ET.parse, Path(tmp))
            print('XML backend: Java 21 JAXP; adapter self-check passed', flush=True)
        else:
            print('XML backend: Python ElementTree; preflight passed', flush=True)
        print('Checkpoint L verifier checksum validated; all acceptance gates retained.', flush=True)
        sys.argv = [str(verifier),str(a.repo),str(a.output)]
        runpy.run_path(str(verifier),run_name='__main__')

if __name__ == '__main__':
    main()
