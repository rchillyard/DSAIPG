package com.phasmidsoftware.dsaipg.graphs.dynamicProgramming.gryphon;

import com.phasmidsoftware.gryphon.java.ShortestPaths;
import com.phasmidsoftware.gryphon.java.TopologicalSort;
import com.phasmidsoftware.gryphon.java.WeightedEdge;
import com.phasmidsoftware.gryphon.java.WeightedGraph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The multistage graph from Module 10.1, slides 13 and 14, as a program.
 * <p>
 * The lecture claims that a dynamic program is an evaluation of a recurrence over an acyclic
 * graph of sub-problems, in topological order. On this example the claim is immediate, because
 * the sub-problem graph <em>is</em> the input graph: the sub-problem at vertex v is "the cheapest
 * way to reach v", and the recurrence
 * <pre>
 *     d(S) = 0
 *     d(v) = min over edges u-&gt;v of d(u) + w(u, v)
 * </pre>
 * is read off the edges. Nothing here knows the word "knapsack" or "memo table": we hand the
 * graph to a shortest-paths routine and it relaxes each edge exactly once, in topological order,
 * which is the Acyclic SP algorithm of Chapter 9 and step 3 of the five steps on slide 9.
 * <p>
 * The point to make to a class: {@code d(T)} comes back as 9, the greedy walk costs 23, and the
 * two answers differ on the very first edge out of S.
 */
public class MultistageShortestPath {

    public static void main(String[] args) {
        WeightedGraph<String, Double> g = slide13();

        // Step 0 of slide 9's checklist: is the sub-problem graph acyclic? If it were not there
        // would be no topological order, and no dynamic program.
        if (!TopologicalSort.isDAG(g)) throw new IllegalStateException("not a DAG");

        // Taking the order explicitly and passing it in is the reproducible form. Without it the
        // costs are still exact, but WHICH of several equal-cost paths is reported can differ
        // between runs -- and this graph has a tie: d(T) = 9 is unique here, but E and F both
        // reach 7, so a tie-sensitive assertion in a test would be a trap.
        List<String> order = TopologicalSort.sort(g).orElseThrow();
        System.out.println("topological order: " + order);

        // The answer. The map is the shortest-path TREE, keyed by vertex: each entry is the edge
        // by which that vertex was reached -- the "last edge" the min on slide 14 chooses.
        Map<String, WeightedEdge<String, Double>> spt = ShortestPaths.acyclic(g, "S", order);

        Map<String, Double> d = distances(spt, "S", order);
        System.out.println("\nd(v), as on slide 14:");
        for (String v : order) System.out.printf("  d(%s) = %.0f%n", v, d.get(v));

        System.out.println("\nbest path:   " + String.join(" -> ", pathTo(spt, "S", "T"))
                + "  costs " + fmt(d.get("T")));

        List<String> greedy = greedyPath(g, "S", "T");
        System.out.println("greedy path: " + String.join(" -> ", greedy)
                + "  costs " + fmt(costOf(g, greedy)));

        System.out.println("\nThe greedy walk takes the cheapest edge out of S (weight 1); the best"
                + " path takes the dearest (weight 5). A cheap choice now can force an expensive"
                + " one later, which is why we evaluate every sub-problem instead of choosing.");
    }

    /**
     * Builds the graph of slide 13. Every edge runs from one stage to the next, so the graph is
     * a DAG already written in topological order: S | A B C | D E F | T.
     */
    private static WeightedGraph<String, Double> slide13() {
        WeightedGraph<String, Double> g = WeightedGraph.directedWeighted();
        // stage 1: out of the source
        g.addEdge(WeightedEdge.of("S", "A", 1.0));
        g.addEdge(WeightedEdge.of("S", "B", 2.0));
        g.addEdge(WeightedEdge.of("S", "C", 5.0));
        // stage 2
        g.addEdge(WeightedEdge.of("A", "D", 4.0));
        g.addEdge(WeightedEdge.of("A", "E", 11.0));
        g.addEdge(WeightedEdge.of("B", "D", 9.0));
        g.addEdge(WeightedEdge.of("B", "E", 5.0));
        g.addEdge(WeightedEdge.of("B", "F", 16.0));
        g.addEdge(WeightedEdge.of("C", "F", 2.0));
        // stage 3: into the sink
        g.addEdge(WeightedEdge.of("D", "T", 18.0));
        g.addEdge(WeightedEdge.of("E", "T", 13.0));
        g.addEdge(WeightedEdge.of("F", "T", 2.0));
        return g;
    }

    // -------------------------------------------------------------------------
    // Reading the result
    // -------------------------------------------------------------------------

    /**
     * Recovers d(v) for every vertex by walking up the tree. The library returns predecessors,
     * not distances, so the costs are summed here -- which is no loss, since walking the parent
     * map is exactly the trace-back of slides 20 and 23, done on a graph instead of a table.
     */
    private static Map<String, Double> distances(
            Map<String, WeightedEdge<String, Double>> spt, String start, List<String> order) {
        Map<String, Double> d = new HashMap<>();
        d.put(start, 0.0);
        for (String v : order) {           // topological order again: predecessors come first
            WeightedEdge<String, Double> e = spt.get(v);
            if (e != null) d.put(v, d.get(e.from()) + e.attribute());
        }
        return d;
    }

    /** The path from {@code start} to {@code target}, read backwards off the tree. */
    private static List<String> pathTo(
            Map<String, WeightedEdge<String, Double>> spt, String start, String target) {
        List<String> path = new ArrayList<>();
        for (String v = target; !v.equals(start); v = spt.get(v).from()) path.add(v);
        path.add(start);
        Collections.reverse(path);
        return path;
    }

    // -------------------------------------------------------------------------
    // The greedy walk, for contrast
    // -------------------------------------------------------------------------

    /** Always takes the cheapest edge out of the current vertex. Slide 13's dashed path. */
    private static List<String> greedyPath(WeightedGraph<String, Double> g, String start, String target) {
        List<String> path = new ArrayList<>(List.of(start));
        String v = start;
        while (!v.equals(target)) {
            final String current = v;
            WeightedEdge<String, Double> cheapest = g.weightedEdges().stream()
                    .filter(e -> e.from().equals(current))
                    .min((x, y) -> Double.compare(x.attribute(), y.attribute()))
                    .orElseThrow(() -> new IllegalStateException("stuck at " + current));
            v = cheapest.to();
            path.add(v);
        }
        return path;
    }

    private static double costOf(WeightedGraph<String, Double> g, List<String> path) {
        double total = 0.0;
        for (int i = 0; i + 1 < path.size(); i++) {
            final String from = path.get(i), to = path.get(i + 1);
            total += g.weightedEdges().stream()
                    .filter(e -> e.from().equals(from) && e.to().equals(to))
                    .findFirst().orElseThrow().attribute();
        }
        return total;
    }

    private static String fmt(double x) {
        return String.format("%.0f", x);
    }
}
