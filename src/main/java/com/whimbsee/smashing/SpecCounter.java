package com.whimbsee.smashing;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;

/** Persists the lifetime count separately for each RuneScape profile. */
final class SpecCounter
{
    private final BooleanSupplier available;
    private final Supplier<String> read;
    private final Consumer<String> write;
    private long sessionFallback;

    @Inject SpecCounter(ConfigManager config)
    {
        this(() -> config.getRSProfileKey() != null,
            () -> config.getRSProfileConfiguration("smashing", "totalSpecs"),
            value -> config.setRSProfileConfiguration("smashing", "totalSpecs", value));
    }

    SpecCounter(BooleanSupplier available, Supplier<String> read, Consumer<String> write)
    {
        this.available = available;
        this.read = read;
        this.write = write;
    }

    long record()
    {
        if (!available.getAsBoolean()) return ++sessionFallback;
        long value = 0;
        try { value = Math.max(0, Long.parseLong(read.get())); }
        catch (NumberFormatException ignored) { /* No previous count. */ }
        if (value < Long.MAX_VALUE) value++;
        write.accept(Long.toString(value));
        return value;
    }

    void resetFallback() { sessionFallback = 0; }
}
