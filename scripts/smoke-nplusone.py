#!/usr/bin/env python3
"""Dependency-free smoke test mirroring the MVP detector against sample evidence."""
import json
from collections import Counter
from pathlib import Path
sample = Path(__file__).resolve().parents[1] / 'samples' / 'n-plus-one-evidence.json'
data = json.loads(sample.read_text())
selects = [e for e in data['events'] if e['operation'] == 'SELECT']
counts = Counter(e['sqlNormalized'] for e in selects)
findings = [(sql, n) for sql, n in counts.items() if n >= 20]
assert findings, 'expected at least one N+1 finding'
sql, n = findings[0]
assert n == 25, f'expected 25 repeated child selects, got {n}'
print(f'PASS smoke: detected repeated SELECT N+1 ({n}x): {sql}')
