# Sample packed configuration inventory

[Home](../README.md) · [User guide](02-user-guide.md)

The following is the active assignment inventory from the supplied frozen `jsga.properties`, not an exhaustive parser contract or universal default list. Existing comments and optional modes are explained in the user guide and archived README. Step 2 will reconcile optional keys against `InputParser` and `FlagConfigurator`.

| Property | Supplied sample value |
|---|---|
| `population.size` | `10` |
| `gene.length` | `20` |
| `seed` | `123456789` |
| `initialization.type` | `random` |
| `selection.parameter` | `1.0` |
| `selection.type` | `sus` |
| `crossover.rate` | `0.987` |
| `gap.size` | `1.0` |
| `mutation.rate` | `0.05` |
| `mutation.type` | `swap` |
| `max.generations` | `50` |
| `elitism.enabled` | `true` |
| `problem` | `com.rafaelgpq.jsga.problem.MaxOnesProblem` |
| `dpe.enabled` | `false` |
| `dpe.frequency` | `10` |
| `dpe.few.threshold` | `2` |
| `dpe.gray` | `false` |
| `dpe.log` | `dpe.log` |
| `checkpoint.enabled` | `false` |
| `checkpoint.interval` | `1` |
| `restart.enabled` | `false` |
| `report.enabled` | `false` |
| `report.interval` | `1` |
| `diversity.enabled` | `false` |
| `diversity.strategy` | `fitness_sharing` |
| `random_immigrants.count` | `2` |
| `crowding.similarity.threshold` | `0.3` |
| `fitness_sharing.niche_radius` | `3.0` |
| `schema.enabled` | `false` |
| `island.count` | `4` |
| `island.migration.interval` | `5` |
| `island.migration.size` | `2` |
| `mutation.adaptive` | `true` |
| `convergence.enabled` | `false` |
| `termination.done.enabled` | `true` |
| `termination.trial_limit` | `0` |
| `termination.stagnation.generations` | `0` |
