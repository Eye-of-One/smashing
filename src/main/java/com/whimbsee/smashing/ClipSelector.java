package com.whimbsee.smashing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Shuffle bag: each installed clip plays once per cycle, with no boundary repeat. */
final class ClipSelector
{
    private final Random random;
    private final List<String> bag = new ArrayList<>();
    private Set<String> membership = Collections.emptySet();
    private String previous;

    ClipSelector(Random random) { this.random = random; }

    synchronized String choose(List<String> available)
    {
        Set<String> current = new HashSet<>(available);
        if (!current.equals(membership))
        {
            // When the user adds or removes a file, start a fresh cycle.
            membership = current;
            bag.clear();
        }
        if (current.isEmpty()) return null;
        if (bag.isEmpty())
        {
            bag.addAll(available);
            Collections.shuffle(bag, random);
            if (bag.size() > 1 && bag.get(0).equals(previous))
            {
                Collections.swap(bag, 0, 1 + random.nextInt(bag.size() - 1));
            }
        }
        previous = bag.remove(0);
        return previous;
    }
}
