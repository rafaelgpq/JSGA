# Native Windows instrumentation research

[Research center](09-verification-research-center.md)

Native monitoring was an engineering research stream, not part of the accepted GA production library. It attempted to characterize scheduling, process/thread identity, file operations, clock windows and monitoring overhead. The raw ETL and local machine/path evidence are kept in the original private archives, not republished here.

| Experiment / check | Method and recovered result | Interpretation |
|---|---|---|
| Historical ETL replay | Same historical input, Microsoft Tracerpt raw and standard XML, 138,989 events | Replay success, not live capture certification |
| Decoder reconciliation | TraceEvent 138,750 records matched; Tracerpt 239 additional records | Export coverage differs; not proof of capture loss |
| Context switches | 101,621 matched by identity/timestamp; 8 validated binary fields, 812,968 comparisons | Empirical schema agreement on this trace |
| Named fields | 90,211 comparisons agreed after signed/unsigned normalization | Specific compared fields only |
| CPU boundaries | 16 observed CPUs, no common nonempty bracketed interval | Complete scheduler-window accounting not qualified |
| File correlation | 13,651 completions; strict model 3,164 candidates, 10,487 unresolved | Pairing candidates are not proven file identities |
| Exploratory companion model | 193 opaque layout candidates, 16 named companion candidates; 13,651 completion candidates | Model depends on unverified schema assumptions; exact physical identity unqualified |
| Native exporter | Compiled historically; Windows Application Control blocked execution | Preserve policy; no bypass |
| Offline regression | Bridge A 114, B 150, C 175; separate R16 73 | Synthetic and historical tests, not native qualification |
| ISR/DPC, overhead, live ownership, cleanup | Implementation/diagnostic work only; no accepted qualification | Remain deferred and locked |

## Recovered regression identities

[Bridge A](../research-evidence/archives/bridge-a-test-identities.txt) · [Bridge B](../research-evidence/archives/bridge-b-test-identities.txt) · [Bridge C](../research-evidence/archives/bridge-c-test-identities.txt) · [R12 + bridges](../research-evidence/archives/r12plus-tests.log) · [R16](../research-evidence/archives/r16-tests.log). These logs preserve recovered test identities and outcomes; suites overlap.

## Evidence and continuation

[R11 method and limitations](../research-evidence/archives/R11-research-method.md) · [R12 method](../research-evidence/archives/R12-research-method.md) · [R16 method](../research-evidence/archives/R16-research-method.md) · [native roadmap](../maintainer/future/05-native-windows.md). Do not launch legacy native capture or bypass security settings. No qualified performance benefit was established; the original Phase 10 production baseline was retained.
