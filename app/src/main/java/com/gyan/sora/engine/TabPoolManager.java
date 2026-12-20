package com.gyan.sora.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

/**
 * Keeps at most {@link #MAX_HOT} live WebViews in RAM. Older inactive
 * tabs are frozen (state + scroll + thumbnail saved, WebView destroyed)
 * and restored on demand. The active tab and the split-screen tab are
 * never frozen.
 */
public class TabPoolManager {
    public static final int MAX_HOT = 4;

    /** Oldest-first list of tabs to freeze so hot count returns to MAX_HOT. */
    public static <T> List<T> freezeCandidates(List<T> tabs,
                                               Predicate<T> isHot,
                                               Predicate<T> isProtected,
                                               ToLongFunction<T> lastActive) {
        List<T> hot = new ArrayList<>();
        for (T t : tabs) if (isHot.test(t)) hot.add(t);
        List<T> out = new ArrayList<>();
        if (hot.size() <= MAX_HOT) return out;
        List<T> freezable = new ArrayList<>();
        for (T t : hot) if (!isProtected.test(t)) freezable.add(t);
        freezable.sort(Comparator.comparingLong(lastActive));
        int excess = hot.size() - MAX_HOT;
        for (int i = 0; i < freezable.size() && out.size() < excess; i++)
            out.add(freezable.get(i));
        return out;
    }

    /** Rough per-WebView footprint used only for the diagnostics estimate. */
    public static long ramSavedEstimateMb(int frozenTabs) {
        return frozenTabs * 35L;
    }
}
