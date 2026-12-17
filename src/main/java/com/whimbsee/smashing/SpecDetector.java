package com.whimbsee.smashing;

/** Correlates the local spec message and an actual 100% special-energy spend. */
final class SpecDetector
{
    private static final long NONE = Long.MIN_VALUE;
    private int energy = -1;
    private long spentTick = NONE;
    private long textTick = NONE;
    private long playedTick = NONE;

    void reset()
    {
        energy = -1;
        spentTick = textTick = playedTick = NONE;
    }

    boolean energyChanged(int next, long tick)
    {
        if (energy == 1000 && next == 0)
        {
            spentTick = tick;
        }
        energy = next;
        return match(tick);
    }

    boolean overhead(boolean localPlayer, String text, long tick)
    {
        if (!localPlayer || text == null || !"Smashing!".equalsIgnoreCase(text.trim()))
        {
            return false;
        }
        textTick = tick;
        return match(tick);
    }

    private boolean match(long tick)
    {
        if (recent(spentTick, tick) && recent(textTick, tick) && !recent(playedTick, tick))
        {
            spentTick = textTick = NONE;
            playedTick = tick;
            return true;
        }
        return false;
    }

    private static boolean recent(long event, long now)
    {
        return event != NONE && now >= event && now - event <= 1;
    }
}
