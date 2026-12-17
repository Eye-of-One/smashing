package com.whimbsee.smashing;

public final class SpecDetectorTest
{
    private static int checks;
    private static void expect(boolean expected, boolean actual, String name)
    {
        checks++;
        if (expected != actual) throw new AssertionError(name + ": expected " + expected + ", got " + actual);
    }
    public static void main(String[] args)
    {
        SpecDetector d = new SpecDetector();
        expect(false, d.energyChanged(1000, 10), "baseline");
        expect(false, d.overhead(true, "Smashing!", 10), "text alone");
        expect(true, d.energyChanged(0, 10), "text then energy");
        expect(false, d.overhead(true, "Smashing!", 10), "duplicate text");
        expect(false, d.energyChanged(0, 11), "duplicate energy");
        d.reset();
        d.energyChanged(1000, 20);
        expect(false, d.energyChanged(0, 20), "energy alone");
        expect(false, d.overhead(false, "Smashing!", 20), "other player");
        expect(true, d.overhead(true, "Smashing!", 21), "energy then text, next tick");
        d.reset();
        d.energyChanged(1000, 40);
        expect(false, d.energyChanged(0, 40), "unrelated drain");
        expect(false, d.overhead(true, "Chop chop!", 40), "axe");
        expect(false, d.overhead(true, "Smashing!", 43), "stale drain");
        d.reset();
        d.energyChanged(1000, 50);
        d.energyChanged(500, 50);
        expect(false, d.overhead(true, "Smashing!", 50), "partial drain");
        d.reset();
        d.energyChanged(1000, 60);
        d.overhead(true, "Smashing!", 60);
        d.reset();
        expect(false, d.energyChanged(0, 61), "logout clears state");
        d.reset();
        d.energyChanged(1000, 70);
        d.energyChanged(0, 70);
        expect(true, d.overhead(true, "Smashing!", 70), "first spec");
        d.energyChanged(1000, 300);
        d.energyChanged(0, 300);
        expect(true, d.overhead(true, "Smashing!", 300), "second spec");
        System.out.println("PASS: " + checks + " detector checks");
    }
}
