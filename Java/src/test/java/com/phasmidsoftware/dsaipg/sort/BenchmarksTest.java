package com.phasmidsoftware.dsaipg.sort;

import com.phasmidsoftware.dsaipg.sort.elementary.InsertionSortOpt;
import com.phasmidsoftware.dsaipg.sort.elementary.ShellSort;
import com.phasmidsoftware.dsaipg.sort.generic.Sort;
import com.phasmidsoftware.dsaipg.sort.helper.Helper;
import com.phasmidsoftware.dsaipg.sort.helper.NonInstrumentingComparableHelper;
import com.phasmidsoftware.dsaipg.sort.linearithmic.IntroSort;
import com.phasmidsoftware.dsaipg.sort.linearithmic.MergeSort;
import com.phasmidsoftware.dsaipg.sort.linearithmic.QuickSort_3way;
import com.phasmidsoftware.dsaipg.sort.linearithmic.QuickSort_DualPivot;
import com.phasmidsoftware.dsaipg.util.benchmark.Benchmark;
import com.phasmidsoftware.dsaipg.util.benchmark.Benchmark_Timer;
import com.phasmidsoftware.dsaipg.util.config.Config;
import com.phasmidsoftware.dsaipg.util.general.CancelOnNotImplemented;
import com.phasmidsoftware.dsaipg.util.general.Utilities;
import com.phasmidsoftware.dsaipg.util.logging.LazyLogger;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;

import java.io.IOException;
import java.util.Arrays;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Unit tests which are in fact benchmarks of the various sort methods.
 * Keep in mind that we are sorting objects here (Integers). not primitives.
 * <p>
 * Called {@code BenchmarksTest} and not {@code Benchmarks} so that Surefire's default includes
 * -- Test*, *Test, *TestCase, *Tests -- match it. Under the old name no Maven build had ever
 * run these six tests, in either repository, and a check for test classes which looked only at
 * *Test.java files could not see them either. Those two blind spots have the same cause, and
 * together they are why the class went years without the rule below.
 */
public class BenchmarksTest {

    /**
     * Report an unwritten exercise as skipped rather than failed, as every test class here does.
     * <p>
     * These six tests reach {@code Timer.getClock}, which is a student exercise. Here, where the
     * solutions live, they run; in the generated student tree they skip until the exercise is
     * written. Without the rule they would fail there instead, which is what happened between
     * August and December 2026.
     */
    @Rule
    public final TestRule cancelOnNotImplemented = new CancelOnNotImplemented();

    @BeforeClass
    public static void setupClass() {
        try {
            config = Config.load(BenchmarksTest.class);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Test
    public void testInsertionSortOptBenchmark() {
        String description = "Optimized Insertion sort";
        Helper<Integer> helper = new NonInstrumentingComparableHelper<>(description, N, config);
        final Sort<Integer> sort = new InsertionSortOpt<>(helper);
        runBenchmark(description, sort, helper);
    }

    @Test
    public void testIntroSortBenchmark() {
        String description = "Intro sort";
        final Helper<Integer> helper = new NonInstrumentingComparableHelper<>(description, N, config);
        final Sort<Integer> sort = new IntroSort<>(helper);
        runBenchmark(description, sort, helper);
    }

    @Test
    public void testMergeSortBenchmark() {
        String description = "Merge sort";
        final Helper<Integer> helper = new NonInstrumentingComparableHelper<>(description, N, config);
        try (final Sort<Integer> sort = new MergeSort<>(helper)) {
            runBenchmark(description, sort, helper);
        }
    }

    @Test
    public void testQuickSort3WayBenchmark() {
        String description = "3-way Quick sort";
        final Helper<Integer> helper = new NonInstrumentingComparableHelper<>(description, N, config);
        final Sort<Integer> sort = new QuickSort_3way<>(helper);
        runBenchmark(description, sort, helper);
    }

    @Test
    public void testQuickSortDualPivotSortBenchmark() {
        String description = "Dual-pivot Quick sort";
        final Helper<Integer> helper = new NonInstrumentingComparableHelper<>(description, N, config);
        final Sort<Integer> sort = new QuickSort_DualPivot<>(helper);
        runBenchmark(description, sort, helper);
    }

    @Test
    public void testShellSortBenchmark() {
        String description = "3Shell sort";
        final Helper<Integer> helper = new NonInstrumentingComparableHelper<>(description, N, config);
        final Sort<Integer> sort = new ShellSort<>(5, helper);
        runBenchmark(description, sort, helper);
    }

    /**
     * NOTE private, not public. {@code NoVacuousTestsTest} reads every class Surefire would run
     * and reports a {@code public void} method with no live annotation, because that is what an
     * unannotated test looks like. Renaming this class brought it into that scope, and this
     * helper was the one thing it caught.
     */
    private void runBenchmark(String description, Sort<Integer> sort, Helper<Integer> helper) {
        sort.init(N);
        Supplier<Integer[]> supplier = () -> helper.random(Integer.class, Random::nextInt);
        final Benchmark<Integer[]> benchmark = new Benchmark_Timer<>(
                description + " for " + N + " Integers",
                config,
                (xs) -> Arrays.copyOf(xs, xs.length),
                sort::mutatingSort,
                null);
        logger.info(Utilities.formatDecimal3Places(benchmark.runFromSupplier(supplier, 100)) + " ms");
    }

    final static LazyLogger logger = new LazyLogger(BenchmarksTest.class);

    public static final int N = 2000;

    private static Config config;

}
