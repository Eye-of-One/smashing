package com.whimbsee.smashing;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class CounterAndAudioTest
{
    private static int checks;
    private static void check(boolean value, String message)
    {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args)
    {
        AtomicLong time = new AtomicLong(100);
        SmashingOverlay overlay = new SmashingOverlay(time::get);
        check(overlay.visibleTotal() == 0, "initially hidden");
        overlay.show(5);
        check(overlay.visibleTotal() == 5, "shows current count");
        time.addAndGet(4_999_999_999L);
        check(overlay.visibleTotal() == 5, "visible before five seconds");
        time.incrementAndGet();
        check(overlay.visibleTotal() == 0, "hidden at five seconds");
        overlay.show(6);
        time.addAndGet(3_000_000_000L);
        overlay.show(7);
        time.addAndGet(3_000_000_000L);
        check(overlay.visibleTotal() == 7, "new spec refreshes timer");
        BufferedImage img = new BufferedImage(260, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            overlay.render(g); // PanelComponent measures its children during the first frame.
            java.awt.Dimension compact = overlay.render(g);
            check(compact != null, "visible overlay renders");
            check(compact.width < 145 && compact.width >= g.getFontMetrics().stringWidth("Smashing!"), "compact width fits title and is narrower than before");
            overlay.show(Long.MAX_VALUE);
            overlay.render(g);
            java.awt.Dimension wide = overlay.render(g);
            check(wide.width >= g.getFontMetrics().stringWidth("9,223,372,036,854,775,807"), "wide totals do not clip");
        }
        finally { g.dispose(); }
        overlay.hide();
        check(overlay.visibleTotal() == 0, "manual hide");
        AtomicReference<String> profile = new AtomicReference<>("iron");
        Map<String,String> totals = new HashMap<>();
        SpecCounter counter = new SpecCounter(() -> profile.get() != null, () -> totals.get(profile.get()), s -> totals.put(profile.get(),s));
        check(counter.record() == 1, "first spec");
        check(counter.record() == 2, "increment");
        profile.set("main");
        check(counter.record() == 1, "separate account count");
        profile.set("iron");
        counter = new SpecCounter(() -> profile.get() != null, () -> totals.get(profile.get()), s -> totals.put(profile.get(),s));
        check(counter.record() == 3, "persists across counter instances");
        totals.put("iron", "broken");
        check(counter.record() == 1, "handles corrupted total");
        profile.set(null);
        check(counter.record() == 1 && counter.record() == 2, "unavailable profile session fallback");
        counter.resetFallback();
        check(counter.record() == 1, "logout resets fallback");
        ClipSelector selector = new ClipSelector(new Random(17));
        check(selector.choose(Collections.emptyList()) == null, "no clips");
        check("one".equals(selector.choose(Collections.singletonList("one"))), "single clip");
        check("one".equals(selector.choose(Collections.singletonList("one"))), "single clip repeats safely");
        List<String> clips = Arrays.asList("one", "two", "three");
        String previous = "one";
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i=0;i<100;i++) {
            String next = selector.choose(clips);
            check(clips.contains(next) && !next.equals(previous), "random clip belongs to set and never immediately repeats");
            previous = next;
            seen.add(next);
        }
        check(seen.size() == 3, "all variants used");
        List<String> thirty = new java.util.ArrayList<>();
        for (int i = 1; i <= 30; i++) thirty.add("clip-" + i);
        previous = null;
        for (int cycle = 0; cycle < 4; cycle++) {
            seen.clear();
            for (int i = 0; i < 30; i++) {
                String next = selector.choose(thirty);
                check(thirty.contains(next), "selection belongs to 30-clip set");
                check(seen.add(next), "each recording once per cycle");
                check(!next.equals(previous), "no repeat across shuffle boundary");
                previous = next;
            }
            check(seen.size() == 30, "complete 30-clip cycle");
        }
        List<String> reduced = Arrays.asList("clip-1", "clip-2");
        check(reduced.contains(selector.choose(reduced)), "removed clips excluded immediately");
        check(reduced.contains(selector.choose(reduced)), "reduced cycle remains valid");
        check(selector.choose(Collections.emptyList()) == null, "empty folder after changes");
        System.out.println("PASS: " + checks + " counter, five-second popup, rendering and random audio checks");
    }
}



