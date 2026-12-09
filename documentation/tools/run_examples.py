#!/usr/bin/env python3
"""Compile and run the documentation examples against a supplied JAR, in a new directory."""
import argparse
import os
from pathlib import Path
import subprocess
import shutil


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    jar = args.jar.resolve(strict=True)
    output = args.output.resolve()
    if not jar.is_file():
        parser.error('JAR must be a file')
    output.mkdir(parents=True, exist_ok=False)
    classes = output / 'classes'
    classes.mkdir()
    examples = Path(__file__).resolve().parents[1] / 'examples'
    java_sources = sorted(examples.glob('*.java'))
    # Use the actual JAR, not a repository source-tree classpath.
    def run(name, cmd):
        with (output / (name + '.txt')).open('wb') as stdout, (output / (name + '.stderr')).open('wb') as stderr:
            subprocess.run(cmd, cwd=output, stdout=stdout, stderr=stderr, check=True, timeout=180)
        print(name + ': PASS')
    run('compile', ['javac', '--release', '17', '-encoding', 'UTF-8', '-cp', str(jar), '-d', str(classes), *map(str, java_sources)])
    for src in java_sources:
        run(src.stem, ['java', '-cp', os.pathsep.join([str(jar), str(classes)]), src.stem])
    run('catalog-all', ['java', '-cp', str(jar), 'com.rafaelgpq.jsga.optimization.ProblemDemoMain', 'all', '--generations', '150', '--seed', '12345'])
    shutil.copy2(examples / 'schema-example.txt', output / 'schema-example.txt')
    for prop in sorted(examples.glob('*.properties')):
        run(prop.stem, ['java', '-cp', str(jar), 'com.rafaelgpq.jsga.MainSimulator', str(prop)])


if __name__ == '__main__':
    main()
