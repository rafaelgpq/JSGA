# JSGA — Java Simple Genetic Algorithm

**By Rafael Padron** · Java software engineering and artificial intelligence

**In two minutes:** JSGA is software that helps a computer look for better solutions when there are many possible choices. It borrows an idea from nature: keep useful characteristics, combine promising solutions, introduce small changes and repeat. You do not need to know programming or genetics to understand the idea.

## A familiar problem: finding a shorter route

Imagine a delivery driver who must visit four locations and return to the starting point. Two possible routes can visit exactly the same locations but have different lengths. The goal is to find a shorter route.

![Crossing route versus shorter square route](site/assets/learning/route-comparison.svg)

**How to read this figure.** Each dot is a location. Both routes visit all four locations and return to the start. Follow the lines on each side of the comparison. Each side is one distance unit, so the total is 4. A route that crosses both diagonals would cost about 4.83 units. The shorter route is approximately 17% shorter than that crossing route. JSGA reproduced the known optimum of 4 in this small, verified demonstration.

This is an educational example of the Traveling Salesman Problem, not a claim about savings in a real delivery business. With many more stops, trying every possible route becomes impractical; evolutionary algorithms offer a way to search for good routes without enumerating every possibility. They do not always find the best possible answer.

## What is a genetic algorithm?

A genetic algorithm tries several candidate solutions rather than just one. It scores them, uses promising candidates to create new ones, and repeats the process until it reaches a stopping condition.

| Plain-language idea | Technical term |
|---|---|
| One possible answer | Individual / candidate |
| A collection of possible answers | Population |
| How good an answer is | Objective or fitness |
| Choosing promising candidates | Selection |
| Combining parts of two answers | Crossover |
| Making a small change | Mutation |
| Repeating the process | Evolution / generations |

![The genetic algorithm cycle from candidates through selection, variation and replacement](site/assets/evolution-cycle.svg)

**How to read this figure.** Follow the arrows: begin with possible solutions, score them, choose parents, produce new solutions, and decide which survive. Repeat the cycle. The diagram explains the concept; it is not an experimental performance result.

## Why keeping different answers matters

A search can settle on a reasonable answer too soon and miss a better one. JSGA includes methods that keep different possible answers in play. The [concept guide](guide/02-genetic-algorithms.md#convergence-and-premature-convergence) explains why this matters, with pictures and a small numerical example.

## Why this project matters

JSGA is a reusable Java framework (reusable software tools), not just one algorithm for one problem. It demonstrates how scientific ideas can be turned into software with configurable behavior, clear interfaces, automated tests and repeatable experiments. The library supports illustrative routing, packing, scheduling, graph coloring, numerical optimization and neural-network weight-fitting problems.

| Evidence | What it means |
|---|---|
| **1,022 passing automated tests** | The recorded regression suite passed, with zero failures, errors or skips. |
| **98.49% line coverage** and **90.92% branch coverage** | Tests exercised a large proportion of the measured Java implementation and its decision paths. Coverage is not proof of correctness. |
| **826 documented experimental configurations** | Nine exploratory study families record settings and results, with evidence available for review. |
| **Two complementary Java engines** | A packed-binary simulator and a typed optimization API support different ways of modeling a problem. |

For recruiters and hiring managers: the project demonstrates Java programming, modular software design, automated testing, Maven builds, repeatable execution, data analysis and the ability to explain complex technical work. It is an independent portfolio and research-oriented project, not a claim of commercial deployment or peer-reviewed results.

## Choose your next step

| If you are… | Start here |
|---|---|
| New to genetic algorithms | [Genetic algorithms explained](guide/02-genetic-algorithms.md) — simple examples, then mathematics and diagrams. |
| Evaluating my engineering skills | [Verification & reference](guide/05-verification-and-reference.md) — a single test table, coverage and links to actual Java tests. |
| A Java developer | [Getting started & examples](guide/01-getting-started.md) — build and run a complete example, then [Architecture & API](guide/03-architecture-and-api.md). |
| A researcher or student | [Research & results](guide/04-research-and-results.md) — plots, interpretation, experiment data and limits. |

You can also [browse the Java source](https://github.com/rafaelgpq/JSGA/tree/main/src/main/java). The [hosted documentation website](https://rafaelgpq.github.io/JSGA/) becomes available after successful GitHub Pages deployment. The five guides above are readable directly on GitHub even before deployment.

## Attribution and availability

JSGA draws on the GENESIS/GAucsd lineage and ideas from GAlib. See the [license and attribution notice](LICENSE). Original-C equivalence, redistribution rights and final native Windows qualification have not been established. The documented Java validation and exploratory experiments do not establish universal performance superiority or legal publication clearance.
