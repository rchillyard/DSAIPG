# Dynamic programming, as graphs

Three Java examples for Module 10.1, each one taking the lecture's claim — that a dynamic
program is the evaluation of a recurrence over an acyclic graph of sub-problems, in topological
order — and handing the sub-problem graph to a graph library that knows nothing about the
problem. The answers come back matching the slides.

They are built against the published Gryphon 1.16.0 from Maven Central, exactly as a student's
project would see it. No file declares a package, so each drops into whatever package directory
you put it in with one line added.

| Example | Slides | What it shows |
|---|---|---|
| `MultistageShortestPath` | 13–14 | The sub-problem graph *is* the input graph. Shortest path 9, greedy 23 |
| `CoinChangeLSD` | 18 | One call solves every amount. Finds where greedy fails, and proves when it cannot |
| `KnapsackAsLongestPath` | 16, 19–21 | The table of slide 20, built as a DAG and solved as a longest path |

## Running them

```bash
sbt "runMain MultistageShortestPath"
sbt "runMain CoinChangeLSD"
sbt "runMain KnapsackAsLongestPath"
```

## What each one is for

**`MultistageShortestPath`** is the cheapest of the three, because slide 13's figure already
*is* a weighted DAG: nothing has to be encoded. It prints d(v) for all eight vertices, matching
slide 14 cell for cell, and contrasts the greedy walk. Watch the topological order it reports —
`[S, C, B, A, D, F, E, T]`, not S, A, B, C — which is a live demonstration of why the example
passes an explicit order rather than trusting the one the library memoizes.

**`CoinChangeLSD`** does slide 18 in pre-decimal sterling, where greedy genuinely fails: a
vertex per amount, an edge `x-d -> x` of weight 1 per denomination, so a path from 0 to x is a
way of making x and its length is the number of coins. One shortest-path call from vertex 0
returns the whole table at once. Rather than asserting that sterling is non-canonical it
searches, and finds the smallest amount where greedy loses: four shillings, where greedy pays a
half-crown, a shilling and a sixpence while two florins do it in two coins. The search is a
decision procedure, not a sample: by Kozen and Zaks (1994) the smallest counterexample, if there
is one, is below the sum of the two largest denominations, so the same scan *proves* the US
system canonical.

**`KnapsackAsLongestPath`** is the one that earns the library. Slide 16 says knapsack is "a
longest path in a DAG"; this is that sentence executed. Each cell m(i, w) of slide 20 becomes a
vertex, the recurrence's two cases become the two edges into it, and row order is a topological
order — step 3 of slide 19 stops being a choice of loop and becomes a property of the graph. The
trace-back of slide 20 is the walk up the parent map the library already returns.

## One rough edge, and why it is there

Knapsack maximizes, and the Java façade has no `longestAcyclic`. The maximum has to be asked for
by reversing the comparator the relaxation orders candidates with, which is correct — longest
and shortest differ by exactly that reversal — but reads as nothing at the call site. That is
[Gryphon #204](https://github.com/rchillyard/Gryphon/issues/204). Coin change minimizes, so it
needs no such trick, and the contrast between the two call sites is itself worth a minute in
class: "shortest" and "longest" differ only in which way you compare.

## What these do not replace

The table versions. Slides 20 and 23 make the trace-back the payoff, and a student has to be
able to write the nested loops of slide 21 before the graph framing means anything. These are
the companion piece — evidence for the claim the module opens with, not a substitute for the
recurrence.
