# JSGA Phase 11 — R11 consolidated offline engineering checkpoint

## Custody and scope

R10 upload SHA-256 `15303f96867380d944fcb95fcb5908aab313ceedbce357e3c5326926f8033ae1`, 58 manifest entries verified, 50 tests rerun. Original R10 bytes, archived Java baseline (ZIP commit comment 20fe84e7d86add813af17c6e6d8922b074b65df9), prior final-preparation Java candidate regression snapshot and historical Windows ETW evidence are preserved under `inputs/`. The candidate regression snapshot is not asserted to be the exact historical C4 compiled candidate. The historic trace contains private machine/process/path data: **private review only; do not publish this ZIP or its evidence.**

## Batch A changes

* `window_accounting.py`: explicit 16-core ETW-relative window, clipped context-switch intervals, uncovered duration, continuity failures, process/thread lifetime candidates and separate rundown-only candidate categories. Scheduler residency is NOT actual CPU execution attribution.
* `file_lifetimes.py`: successful create + operation completion + subsequent key binding + uninterrupted lifetime across disk request; invalidates close, cleanup, reuse, conflicting binding, and potentially identity-changing operations. Emits witnesses, NOT proven physical identities. Hard faults remain unresolved. Path mappings are candidates only.
* `interrupt_accounting.py`: pinned TraceEvent 3.1.21 schema contract for version 2 PerfInfo ISR/DPC/timer DPC. Computes clipped union without double-counting nested intervals; crossing/equal spans are ambiguous; threaded DPC requires additional scheduler correlation. Never claims coverage or removes IRQ time from process CPU attribution.
* `qpc_alignment.py`, `native_acquire.py`, `traceevent-qpc-candidate/`: raw QPC frequency/ticks captured around independent counters; source-reviewed C# raw tick export; explicit inner and outer windows, clock-origin consistency, and boundary uncertainty. The new C# exporter is NOT compiled or run; Linux lacks .NET SDK and cannot execute Windows ETW acquisition. Historic trace has no raw ticks. Runner's old decoder hash binding must be updated only after new decoder build and review. A raw-clock consistency result is not native validation.
* `runner.py`, `lifecycle.py`, `integration.py`: independent unseeded GUID query, compare StartTrace handle with queried handle, double-query before guardian stop, journal/handle checks, distinct capture/off/emergency modes and bounded guardian waits. Receipt failures reject; query/stop race and simultaneous loss of controller and guardian remain native risks.
* `paired_monitoring.py`: future native four balanced pairs using identical fixture acquisition, own ETW session enabled vs absent; validates session/cleanup, zero-loss receipt, unique trial identity, data hash, geometry, bytes and positive timing. Measures fixture wall and process CPU, not total calibration overhead. Native on/off and emergency tests have NOT run. Synthetic tests cannot establish Windows API behavior.

Historical trace replay: 138750 events, 44 schemas, no reported decoder loss; full event span 20150.5976 ms; uncovered sum across cores 83346.3229 ms; unresolved covered residency 37.3933 ms; rundown candidates 5757.4082 ms. No ISR/DPC evidence. Six disk lifetime/path witnesses among 586 disk requests, but all 588 disk and hard-fault records remain physically unclassified. This is diagnostic evidence, not readiness.

## Batch C and D results

JDK 21.0.12.1 with `--release 17`: 129 archived baseline and 132 candidate-regression Java production source files compiled. Both source trees independently execute the same Java audit harnesses. No Java production modification.

* `EqualAudit.java`: replay of historical MaxOnes island/crowding protocol. 50 configurations per source tree, 2596 population observations per tree, identical CSV histories. Actual evaluation counts under 1024 cap vary; not an exact-budget comparative effect estimate. Islands use actual `PersistentIslandRunner` and MaxOnes; not a deceptive trap island implementation.
* `TrapAudit.java`: new exploratory minimization audit: 5-bit block cost `[1,2,3,4,5,0]`, lengths 20/40/80, populations 32/64, seeds 1–10, tournament size 2 and 8 versus random-mating deterministic crowding. Shared initialization, one-point crossover .8, bit flip .01. Exactly 4096 actual objective evaluations per configuration (including initial population); audit-only forced dirty offspring in generational arms. Independent string oracle checks cached fitness at every observed boundary. Best-ever tracks actual objective calls, including rejected offspring; best-survivor is separate. 180 configurations and 17280 observations per tree, 737280 search evaluations per tree. All histories byte-identical across trees. Exploratory descriptive outcomes only, not proof of superiority, no statistical confirmation, no timing conclusion. Persistent islands currently hardcode MaxOnes; do not claim a trap island result.
* No Maven unit-test or coverage acceptance: wrapper attempt `mvnw -o verify` failed fetching Maven 3.9.6 distribution (exit 1). Do not relax original JaCoCo gates (95% line, 85% branch) or replace with compilation. Formal performance and final Java acceptance remain incomplete.

## Reproducibility

`python reproduce_r11.py /absolute/new/output-directory` from an extracted package on Linux with Python 3.11+ and JDK 21. The script checks package hashes, runs offline regression, compiles the embedded archived Java source trees, reproduces the two histories per tree and replays the historical trace. Output must be outside the package. No Windows native capture, Java qualification workload, Maven fetch or formal benchmark is launched. Historical modules are retained for custody; do NOT invoke legacy native CLI modes. The only intended executable procedure is the offline reproducer.

## Gates and remaining work

No authorization gates changed. `runner.py` native CLI and direct run remain locked. MQ3/MQ4, six-JVM calibration and formal 60-JVM benchmark remain locked. `audit_gate.py` unchanged. Independent compilation, offline regression, exploratory evolutionary experiments and robustness work remain permissible. Next required engineering: independently build and seal the raw-QPC TraceEvent decoder, bind its reviewed hashes, validate native acquisition/handle and cleanup semantics and file-identity witness, verify clock and ISR/DPC attribution against independent counters, perform actual paired monitoring on/off, and complete Maven regression/coverage. Formal scientific thresholds, workload durations, scope and no-selective-rerun rules remain unchanged. No native authorization should issue solely from passing Python tests.

Source references for new code (reviewed, not runtime verification):
- Microsoft ControlTraceW: https://learn.microsoft.com/en-us/windows/win32/api/evntrace/nf-evntrace-controltracew
- Microsoft WNODE_HEADER: https://learn.microsoft.com/en-us/windows/win32/etw/wnode-header
- Microsoft Windows CPU analysis: https://learn.microsoft.com/en-us/windows-hardware/test/wpt/cpu-analysis
- TraceEvent pinned parser source: https://raw.githubusercontent.com/microsoft/perfview/v3.1.21/src/TraceEvent/Parsers/KernelTraceEventParser.cs
- TraceEvent pinned raw-clock property: https://raw.githubusercontent.com/microsoft/perfview/v3.1.21/src/TraceEvent/TraceEvent.cs
