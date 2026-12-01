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
 * Coin change from Module 10.1, slide 18 — in pre-decimal British money, where greedy really
 * does fail.
 * <p>
 * Slide 18 makes the point with the invented denominations {1, 3, 4}, and warns that US coins
 * are a <em>canonical</em> system, where greedy is always optimal, so they would hide the need
 * for dynamic programming. Pounds, shillings and pence are the historical example: the
 * half-crown at 30d sits awkwardly between the florin at 24d and the crown at 60d, and that is
 * exactly the kind of gap that breaks greedy. This program does not assume so — it searches for
 * the smallest amount on which greedy is beaten, for each of the three systems in turn.
 * <p>
 * The sub-problem graph is the one from slide 18 read as a graph: a vertex per amount, and an
 * edge {@code x-d -> x} of weight 1 for each denomination d, meaning "pay d as the last coin".
 * A path from 0 to x is a way of making x, its length is the number of coins, so the fewest
 * coins is a shortest path and the whole table comes from one call: a single run from vertex 0
 * returns the tree for every amount at once.
 * <p>
 * Note what is <em>not</em> needed here. Knapsack had to maximize, which the façade can only be
 * asked for by reversing a comparator (#204); this is a minimization, so the plain three-argument
 * call does it.
 * <p>
 * <b>The search is a proof, not a sample.</b> Kozen and Zaks (1994) showed that if greedy is ever
 * beaten on a coin system, the smallest amount on which it is beaten is less than the sum of the
 * two largest denominations. So scanning that far settles canonicality outright: for US coins
 * that is 25 + 10 = 35, and finding nothing below it proves greedy optimal for every amount,
 * however large. Sterling's bound is 30 + 24 = 54, and the counterexample turns up at 48.
 */
public class CoinChangeLSD {

    public static void main(String[] args) {
        System.out.println("=== Slide 18's example: denominations {1, 3, 4} ===");
        report(new int[]{1, 3, 4}, null, 20, 6);

        System.out.println("\n=== Pre-decimal sterling: 1d, 3d, 6d, 1s, 2s, 2s6d ===");
        report(LSD, LSD_NAMES, 240, 48);

        System.out.println("\n=== US coins: 1, 5, 10, 25 (canonical) ===");
        report(new int[]{1, 5, 10, 25}, null, 240, -1);
    }

    /** The everyday coins of pre-decimal Britain, in pence. */
    private static final int[] LSD = {1, 3, 6, 12, 24, 30};
    private static final String[] LSD_NAMES =
            {"penny", "threepence", "sixpence", "shilling", "florin", "half-crown"};

    /**
     * Solves every amount up to {@code max} at once, then hunts for the smallest amount where
     * greedy needs more coins than the optimum.
     *
     * @param show an amount to work through in detail, or -1 for none.
     */
    private static void report(int[] coins, String[] names, int max, int show) {
        WeightedGraph<Integer, Double> g = WeightedGraph.directedWeighted();
        for (int x = 1; x <= max; x++)
            for (int d : coins)
                if (d <= x) g.addEdge(WeightedEdge.of(x - d, x, 1.0));

        // The vertices are the integers 0..max, and the edges all run upwards, so counting up IS
        // a topological order. We pass it rather than let the library memoize one: the costs are
        // the same either way, but WHICH coin is recorded for a tie then becomes ours to fix.
        List<Integer> order = new ArrayList<>();
        for (int x = 0; x <= max; x++) order.add(x);
        if (!TopologicalSort.isDAG(g)) throw new IllegalStateException("not a DAG");

        Map<Integer, WeightedEdge<Integer, Double>> tree = ShortestPaths.acyclic(g, 0, order);
        Map<Integer, Integer> fewest = coinCounts(tree, order);

        if (show > 0) {
            List<Integer> optimal = coinsFor(tree, show);
            List<Integer> greedy = greedyCoins(coins, show);
            System.out.printf("  %s: greedy %s = %d coins; best %s = %d coins%n",
                    amount(show, names != null), describe(greedy, coins, names), greedy.size(),
                    describe(optimal, coins, names), optimal.size());
        }

        int witness = -1;
        for (int x = 1; x <= max && witness < 0; x++)
            if (greedyCoins(coins, x).size() > fewest.get(x)) witness = x;

        if (witness < 0) {
            int[] sorted = coins.clone();
            java.util.Arrays.sort(sorted);
            int bound = sorted[sorted.length - 1] + sorted[sorted.length - 2];
            System.out.printf("  no counterexample up to %s, and the Kozen-Zaks bound is %d,%n"
                            + "  so this system is canonical: greedy is optimal for EVERY amount%n",
                    amount(max, names != null), bound);
        }
        else {
            List<Integer> greedy = greedyCoins(coins, witness);
            List<Integer> optimal = coinsFor(tree, witness);
            System.out.printf("  smallest amount where greedy LOSES: %s%n", amount(witness, names != null));
            System.out.printf("    greedy: %s  (%d coins)%n",
                    describe(greedy, coins, names), greedy.size());
            System.out.printf("    best:   %s  (%d coins)%n",
                    describe(optimal, coins, names), optimal.size());
        }
    }

    // -------------------------------------------------------------------------
    // Reading the shortest-path tree
    // -------------------------------------------------------------------------

    /** The fewest coins for every amount: path lengths, summed in topological order. */
    private static Map<Integer, Integer> coinCounts(
            Map<Integer, WeightedEdge<Integer, Double>> tree, List<Integer> order) {
        Map<Integer, Integer> n = new HashMap<>();
        n.put(0, 0);
        for (int x : order) {
            WeightedEdge<Integer, Double> e = tree.get(x);
            if (e != null) n.put(x, n.get(e.from()) + 1);
        }
        return n;
    }

    /**
     * The coins themselves, by walking up the tree. Each edge's drop in amount is the coin paid —
     * the "last coin" row of slide 18, which is what the parent map already records.
     */
    private static List<Integer> coinsFor(Map<Integer, WeightedEdge<Integer, Double>> tree, int x) {
        List<Integer> used = new ArrayList<>();
        for (int v = x; v != 0; ) {
            WeightedEdge<Integer, Double> e = tree.get(v);
            used.add(v - e.from());
            v = e.from();
        }
        Collections.sort(used);
        Collections.reverse(used);
        return used;
    }

    /** Always pay the largest coin that fits. */
    private static List<Integer> greedyCoins(int[] coins, int x) {
        List<Integer> used = new ArrayList<>();
        int[] descending = coins.clone();
        for (int i = 0; i < descending.length / 2; i++) {
            int t = descending[i];
            descending[i] = descending[descending.length - 1 - i];
            descending[descending.length - 1 - i] = t;
        }
        while (x > 0)
            for (int d : descending)
                if (d <= x) {
                    used.add(d);
                    x -= d;
                    break;
                }
        return used;
    }

    // -------------------------------------------------------------------------
    // Money, written the old way
    // -------------------------------------------------------------------------

    /** Pence as pounds, shillings and pence: 48 becomes "4s", 266 becomes "£1 2s 2d". */
    private static String amount(int pence, boolean sterling) {
        if (!sterling) return String.valueOf(pence);
        int pounds = pence / 240, shillings = (pence % 240) / 12, d = pence % 12;
        StringBuilder sb = new StringBuilder();
        if (pounds > 0) sb.append("£").append(pounds).append(" ");
        if (shillings > 0) sb.append(shillings).append("s ");
        if (d > 0 || sb.isEmpty()) sb.append(d).append("d");
        return sb.toString().trim();
    }

    private static String describe(List<Integer> used, int[] coins, String[] names) {
        if (names == null) return used.toString();
        List<String> parts = new ArrayList<>();
        for (int c : used)
            for (int i = 0; i < coins.length; i++)
                if (coins[i] == c) parts.add(names[i]);
        return String.join(" + ", parts);
    }
}
