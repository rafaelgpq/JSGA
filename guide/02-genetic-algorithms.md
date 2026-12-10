# Genetic algorithms explained

[Overview](../README.md) | [Getting started & examples](01-getting-started.md) | [Architecture & API](03-architecture-and-api.md) | [Research & results](04-research-and-results.md) | [Verification & reference](05-verification-and-reference.md)

## First understand the problem

An **optimization problem** asks for a better answer among many possible answers. A possible answer is a **candidate solution**, also called an **individual**. A collection of individuals is a **population**. The **objective** is a number measuring how good an answer is: a shorter route has a smaller cost, while a higher game score is better. An answer is **feasible** when it obeys the problem's rules. The best possible answer is the **global optimum**; a good answer that is only best in its immediate surroundings is a **local optimum**.

The way an answer is stored is its **representation**. A binary representation stores a sequence of zeros and ones, called bits. A **chromosome** is the encoded answer; a **gene** is one position, and an **allele** is the value at that position. The sequence itself is also called the **genome** here. These biological terms are analogies: JSGA manipulates computer data, not biological organisms.

## A five-bit example

Imagine a game that gives one point for each `1` in a five-bit answer. We want five points. Start with three imperfect answers:

| Individual | Points (more is better) |
|---|---:|
| `10110` | 3 |
| `11001` | 3 |
| `01010` | 2 |

**Evaluation** computes the objective score. **Selection** chooses individuals to become parents, usually favoring promising answers. **Crossover** combines parts of parents to produce a child (offspring). **Mutation** makes a small random change. **Replacement** decides which individuals remain in the population. A complete update is a **generation** in a generational algorithm. Repeating these steps is evolutionary search. Fitness means the score used for selection; it may differ from the original objective when the algorithm adjusts it.

Choose `11001` and `10110` as parents. Take the first three bits of the first and the last two of the second: `11010`, worth three points. Flip the third bit: `11110`, worth four. Another favorable change could produce `11111`, worth five. This is an invented teaching example, not a recorded run. JSGA's OneMax problem represents this score as a negative count, so −5 is better than −3 when minimizing.

![Parents, crossover and mutation in an eight-bit example](../site/assets/learning/crossover-mutation.svg)

**How to read this figure.** Blue and green show the origin of each part of the child's chromosome; orange marks the mutated bit. This separate eight-bit example illustrates how a change can also make an answer worse. Replacement decides whether it stays.

![Evolutionary cycle](../site/assets/evolution-cycle.svg)

**How to read this figure.** Follow the arrows clockwise: candidates are scored, parents are selected, children are created and scored, and a survivor policy forms the next population. Stop when the configured condition is met.
*Initialize, evaluate, select parents, create offspring, evaluate and decide survival. Repeat until a stopping criterion is satisfied.*

## Representations and valid changes

| Representation | Worked illustration | JSGA capabilities |
|---|---|---|
| Packed binary / Boolean list | `1100` crossed with `0011` at position 2 can produce `1111` and `0000` | Packed one-point, two-point and uniform; bit-flip, adaptive mutation, other configured bit operators; Boolean problem operators |
| Permutation | Swapping positions 1 and 3 in `[0,1,2,3]` produces `[0,3,2,1]` | Ordered crossover (OX), partially mapped crossover (PMX), swap mutation for compatible typed permutations |
| Real vector | A perturbation of 2.0 by −0.1 gives 1.9 before any bound handling | Bounded coordinates, problem-specific blend and Gaussian variation |
| Integer assignment | `[0,0,2,1]` may be valid when two jobs share a machine | Bounded repeated integers; uniform crossover and reassignment where supported |
| Expression tree | `x*x+1` represents a mathematical expression | Problem-specific symbolic regression subtree operations, not a general tree-genome library |

One-point crossover exchanges segments. Uniform crossover chooses genes from parents locus by locus. OX preserves a segment and fills unused identifiers in relative order; PMX uses correspondence between parent segments to resolve duplicates. Both require compatible identifier sets. A mutation may change one bit, swap two positions, reassign an integer or perturb a real coordinate. If independent bit flips have probability p across L bits, the expected count is Lp: 100 bits at 0.01 means one expected flip, not exactly one. Typed swap is a per-invocation probability of one swap, not a per-position probability.

**Example: follow the chromosomes.** The vertical bar marks the crossover boundary. The last row flips the third bit of the first child. These are illustrative operations, not a measured run.

```text
Parent A    11 | 00
Parent B    00 | 11
                 ↓ crossover
Child A     11 | 11
Child B     00 | 00
                 ↓ bit flip (third bit of A)
Mutated A   11 | 01
```

## Selecting parents

Selection decides which individuals reproduce. It does not decide which individuals survive.

- **Tournament:** sample candidates and choose the better one. With ten candidates, one unique best and three independent draws, the chance of sampling that best at least once is 1 − 0.9³ = 0.271. Three distinct draws give 0.3 instead. The typed tournament samples with replacement; the packed tournament uses distinct indices and a fraction-based size.
- **Roulette:** select in proportion to prepared nonnegative weights. For minimization scores 2, 4, 6, approximate normalized weights are 2/3, 1/3, 0 (ignoring the actual small positive floor).
- **Rank:** use ordering rather than raw score magnitudes; tie rules matter.
- **Stochastic universal sampling (SUS):** use one random offset and equally spaced pointers. For the preceding weights, three pointers at 0.10, 0.433, 0.767 select the first candidate twice and the second once.

![Selection weights with three equally spaced pointers](../site/assets/learning/selection-pointers.svg)

**How to read this figure.** The widths are approximate selection probabilities; the orange pointers select A twice and B once. These illustrative probabilities are not a performance result.

A simple way to interpret roulette and SUS is to lay out a probability interval from 0 to 1: the first candidate occupies approximately the first two-thirds, the second the remaining third. A pointer at 0.10 selects candidate 1; a pointer at 0.767 selects candidate 2. The real implementation uses its prepared weights, not hard-coded proportions.

## Replacement and evaluation budgets

An **elite** is a good individual deliberately retained. **Elitism** is the rule that keeps it. An **evaluation budget** limits how many times the runner may score an answer. A **seed** is a starting value for the random-number generator; using the same seed and settings helps reproduce an execution.

In typed generational replacement, E elites survive and N−E children are admitted. In steady-state replacement, one evaluated child replaces the first worst parent only on strict improvement. With minimization scores `[3,8,8,5]`, a child of 7 replaces the first 8; a child of 8 is rejected, but its evaluation still counts.

![Evaluation ledger](../site/assets/evaluation-ledger.svg)

**How to read this figure.** Read the horizontal axis as actual objective calls and the vertical axis as raw best score (lower is better in this example). The last point is at 28, below the cap of 30; a full next generation would exceed the cap.
*Recorded example: initialization costs 10 direct objective calls, followed by 9 and 9 calls. The next complete generation would exceed 30, so the runner stops at 28.*

A packed generation gap of 0.35 on 10 individuals selects floor(3.5)=3 replacement slots. This is not the typed runner's elite count. A typed evaluation cap bounds direct runner calls, not objective evaluations inside arbitrary callbacks; the packed trial limit is checked at observation boundaries and can be crossed by a completed batch.

![Comparison of survivor policies](../site/assets/policy-comparison.svg)

**How to read this figure.** Each seed has a pair of bars; higher means more one bits, with 64 the maximum. Both strategies use the same direct evaluation budget, so the bars compare solution quality at matched work, not speed.
*Recorded three-seed OneMax exercise: 254 calls per run; generational replacement completes 10 cycles, steady state 230. Different cycle counts are not equal computational work.*

## Population diversity

**Diversity** is how different the individuals are. For example, both populations below contain six individuals, but the second contains only two distinct answers. A genetic algorithm can lose variety without reducing its population size.

![Two populations with equal size but different numbers of unique answers](../site/assets/learning/population-diversity.svg)

**How to read this figure.** Count different strings rather than total boxes. The left population has six distinct answers; the right has six individuals but only two distinct answers. More diversity can preserve opportunities for exploration; diversity alone is not a measure of solution quality.

## Convergence and premature convergence

**Convergence** is the tendency of a population or its scores to stabilize during a search. It can be useful when a good answer has been found. **Premature convergence** occurs when the search loses useful exploration too early, before it has sufficiently investigated alternatives. Traditional genetic algorithms can, under some conditions, concentrate on one or a few distinct answers, even if better or equally valuable alternatives exist. This is a risk, not an inevitable outcome.

![Early concentration near a local optimum compared with exploration of multiple regions](../site/assets/learning/premature-convergence.svg)

**How to read this figure.** Horizontal position represents possible answers; higher peaks mean better quality. On the left the candidates concentrate around a lower peak, while on the right candidates explore several regions including the highest peak. The picture illustrates the motivation for diversity preservation, not recorded experimental results.

JSGA's diversity-preserving methods seek to retain different promising individuals, improving the opportunity to find a diverse set of high-quality alternatives or a better answer. They do not guarantee finding every optimum, or that a particular run returns all alternatives. See the [measured comparisons](04-research-and-results.md#can-diversity-help-find-a-better-answer) for evidence and limitations.

## Measuring diversity

We can count unique answers or measure how different two answers are. Two useful measurements for binary strings are distance and entropy (uncertainty).

- Hamming distance between `10110` and `10001` is 3, or 0.6 normalized over five positions.
- Binary marginal entropy is −p log₂ p − (1−p) log₂(1−p). It is 1 bit at p=0.5 and 0 at p=0 or 1. Average marginal entropy is not joint genome entropy.
- A schema `1#1##` specifies two positions (order 2, defining length 2). `10110` matches; `10010` does not. A schema report describes the observed population, not proof of the schema theorem or a universal increase in instances.

![Mathematical entropy curve](../site/assets/binary-entropy.svg)

**How to read this figure.** Horizontal axis: fraction of one bits at a single position. Vertical axis: uncertainty in bits. A mixed population at that position (50% ones) has maximum uncertainty; identical alleles give zero. This is not the fitness of the population.

## Diversity-preserving strategies

![Fitness sharing, crowding and islands](../site/assets/learning/diversity-strategies.svg)

**How to read this figure.** Each dot is an individual. Sharing reduces the advantage of crowded groups; crowding compares similar parents and children; islands maintain separate groups with occasional exchange. Colors distinguish groups, not quality.

**Fitness sharing** adjusts selection fitness to reduce crowd dominance. **Deterministic crowding** pairs parents and offspring by distance and compares their fitness within pairs. **Random immigrants** introduce candidates. **Persistent islands** evolve separate populations/RNG state and optionally exchange migrants. The older transient island strategy is a distinct mechanism.

## Additional concepts and references

Dynamic parameter encoding (DPE) adjusts the range/encoding of selected continuous parameters in the packed engine; it is not the same as using a typed real vector. Seeded reproducibility depends on the exact algorithm, random-stream usage and inputs. A supported persistent-island checkpoint restores state; arbitrary custom typed problems cannot assume checkpoint support.

**Statistics example.** In minimization, cached raw scores 1, 3, 5 have best=1, worst=5, mean=3 and sample standard deviation=2. Raw objective, selection-adjusted fitness, best-ever candidate and current-population best are not interchangeable. A typed observer reports completed population boundaries; it does not add objective calls or store history automatically. See [evaluation and statistics semantics](https://github.com/rafaelgpq/JSGA/blob/592562f8346369e583a857870423b5566c005d73/docs/STATISTICS_SEMANTICS.md).

For observations, experimental graphs and limitations, read [Research & results](04-research-and-results.md).
