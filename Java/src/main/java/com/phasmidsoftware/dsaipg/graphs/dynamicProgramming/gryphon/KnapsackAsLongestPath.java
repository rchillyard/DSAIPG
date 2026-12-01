package com.phasmidsoftware.dsaipg.graphs.dynamicProgramming.gryphon;

import com.phasmidsoftware.gryphon.java.ShortestPaths;
import com.phasmidsoftware.gryphon.java.TopologicalSort;
import com.phasmidsoftware.gryphon.java.WeightedEdge;
import com.phasmidsoftware.gryphon.java.WeightedGraph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 0-1 knapsack from Module 10.1, slides 19 to 21, solved as a longest path in a DAG -- with no
 * table, and by a routine that has never heard of knapsack.
 * <p>
 * Slide 16 says knapsack is "a longest path in a DAG". This is that sentence, executed. The
 * sub-problem m(i, w) of slide 19 becomes a vertex; the recurrence's two cases become the two
 * edges into it:
 * <pre>
 *     (i-1, w)          --  0  --&gt;  (i, w)        item i is left out
 *     (i-1, w - w_i)    -- v_i --&gt;  (i, w)        item i is taken, if it fits
 * </pre>
 * Every edge goes from row i-1 to row i, so the graph is acyclic and row order is a topological
 * order: slide 19's step 3, now a property of the graph rather than a choice of loop. A path from
 * (0, 0) to (i, w) is a selection of items from the first i weighing exactly w, and its length is
 * their total value -- so the heaviest path is the best selection, and the longest path to the
 * sink is the answer.
 * <p>
 * The trace-back of slide 20 is the walk up the returned parent map. Reading which item was taken
 * is reading which of the two edges arrived.
 */
public class KnapsackAsLongestPath {

    public static void main(String[] args) {
        int[] wt = {10, 3, 5};        // slide 20's instance
        int[] val = {40, 20, 30};
        int W = 10;
        int n = wt.length;

        WeightedGraph<State, Double> g = WeightedGraph.directedWeighted();
        for (int i = 1; i <= n; i++)
            for (int w = 0; w <= W; w++) {
                g.addEdge(WeightedEdge.of(new State(i - 1, w), new State(i, w), 0.0));
                if (wt[i - 1] <= w)
                    g.addEdge(WeightedEdge.of(
                            new State(i - 1, w - wt[i - 1]), new State(i, w), (double) val[i - 1]));
            }
        for (int w = 0; w <= W; w++)
            g.addEdge(WeightedEdge.of(new State(n, w), SINK, 0.0));

        System.out.printf("sub-problem graph: %d vertices, %d edges, DAG = %s%n",
                g.weightedEdges().stream().flatMap(e -> java.util.stream.Stream.of(e.from(), e.to()))
                        .distinct().count(),
                g.weightedEdges().size(),
                TopologicalSort.isDAG(g));

        // ---------------------------------------------------------------------
        // The longest path. There is no `longestAcyclic` in this facade (#204), so the maximum
        // has to be asked for by reversing the comparator that the shortest-path routine orders
        // candidates with. It is correct -- longest and shortest differ by exactly that
        // reversal -- but notice what the call now says: nothing. A reader has to know that a
        // reversed comparator turns "keep the cheaper" into "keep the dearer" before this line
        // means "longest path", and a reader who reverses it for any other reason gets longest
        // paths without being told.
        // ---------------------------------------------------------------------
        List<State> order = TopologicalSort.sort(g).orElseThrow();
        Map<State, WeightedEdge<State, Double>> tree = ShortestPaths.acyclic(
                g, new State(0, 0), order,
                Double::sum, 0.0,
                Comparator.<Double>naturalOrder().reversed());

        Map<State, Double> best = values(tree, new State(0, 0), order);
        System.out.printf("%nbest value = %.0f   (slide 20 says 50)%n", best.get(SINK));

        List<State> path = pathTo(tree, new State(0, 0), SINK);
        List<Integer> taken = new ArrayList<>();
        int weight = 0;
        for (int k = 0; k + 1 < path.size(); k++) {
            State from = path.get(k), to = path.get(k + 1);
            if (to.equals(SINK)) continue;
            if (to.w() != from.w()) {             // the "item in" edge: capacity was consumed
                taken.add(to.i());
                weight += wt[to.i() - 1];
            }
        }
        System.out.println("items taken = " + taken + "   (slide 20 says [2, 3])");
        System.out.println("weight      = " + weight + "   (slide 20 says 8, within capacity " + W + ")");
        System.out.println("path        = " + path);

        System.out.println("""

                The table on slide 20 and this graph are the same object. The cells are the
                vertices, the two reads per cell are the two edges, row order is the topological
                order, and the trace-back is a walk up the parent map. What the graph version
                costs is space: the table keeps (n+1)(W+1) numbers -- 44 here -- while the graph
                keeps those as vertex objects plus one edge object per table read, 45 and 59 for
                this instance. Write the table when you want the algorithm; build the graph when
                you want to show that the algorithm was a graph algorithm all along.""");
    }

    /** A sub-problem: the best value using only items 1..i within capacity w. */
    record State(int i, int w) {
        @Override
        public String toString() {
            return i < 0 ? "T" : "(" + i + "," + w + ")";
        }
    }

    /** The sink: "stop choosing". Every state in the last row has a 0-weight edge to it. */
    private static final State SINK = new State(-1, -1);

    /** Walks the tree in topological order, summing the value accumulated to each vertex. */
    private static Map<State, Double> values(
            Map<State, WeightedEdge<State, Double>> tree, State start, List<State> order) {
        Map<State, Double> d = new HashMap<>();
        d.put(start, 0.0);
        for (State v : order) {
            WeightedEdge<State, Double> e = tree.get(v);
            if (e != null && d.containsKey(e.from())) d.put(v, d.get(e.from()) + e.attribute());
        }
        return d;
    }

    private static List<State> pathTo(
            Map<State, WeightedEdge<State, Double>> tree, State start, State target) {
        List<State> path = new ArrayList<>();
        for (State v = target; !v.equals(start); v = tree.get(v).from()) path.add(v);
        path.add(start);
        Collections.reverse(path);
        return path;
    }
}
