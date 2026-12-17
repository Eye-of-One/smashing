package com.whimbsee.smashing;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Filepath;

/** Exercises the actual plugin event handlers against the installed RuneLite API. */
public final class PluginEventTest
{
    private static void inject(Object instance, String name, Object value) throws Exception
    {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }
    public static void main(String[] args) throws Exception
    {
        Player local = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (p,m,a) -> null);
        Player other = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (p,m,a) -> null);
        AtomicInteger tick = new AtomicInteger(100), energy = new AtomicInteger(1000);
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class}, (p,m,a) -> {
            switch (m.getName())
            {
                case "getGameState": return GameState.LOGGED_IN;
                case "getLocalPlayer": return local;
                case "getTickCount": return tick.get();
                case "getVarpValue": return energy.get();
                default: throw new AssertionError("Unexpected client call: " + m.getName());
            }
        });
        AtomicInteger plays = new AtomicInteger();
        java.util.List<String> filenames = new java.util.ArrayList<>();
        AudioPlayer audio = new AudioPlayer() {
            @Override public void play(Filepath file, float gain) { plays.incrementAndGet(); filenames.add(file.toString()); }
            @Override public void play(Class<?> owner, String resource, float gain)
            {
                if (owner.getResource(resource) == null) throw new AssertionError("Missing resource " + resource);
                plays.incrementAndGet();
                filenames.add(resource);
            }
        };
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        Path temp = Files.createTempDirectory("smashing-test-");
        Files.copy(Path.of(args[0]), temp.resolve("smashing.wav"));
        Files.copy(Path.of(args[0]), temp.resolve("smashing-2.wav"));
        try
        {
            SmashingPlugin p = new SmashingPlugin();
            inject(p, "client", client);
            inject(p, "audioPlayer", audio);
            inject(p, "executor", executor);
            SmashingOverlay overlay = new SmashingOverlay();
            AtomicReference<String> stored = new AtomicReference<>();
            inject(p, "overlay", overlay);
            inject(p, "counter", new SpecCounter(() -> true, stored::get, stored::set));
            inject(p, "audio", Filepath.Unchecked.getRooted(temp));
            if (!"Smashing!".equals(p.getClass().getAnnotation(PluginDescriptor.class).name())) throw new AssertionError("Wrong plugin name");
            p.onGameTick(new GameTick());
            p.onOverheadTextChanged(new OverheadTextChanged(other, "Smashing!"));
            p.onOverheadTextChanged(new OverheadTextChanged(local, "Smashing!"));
            VarbitChanged v = new VarbitChanged(); v.setVarpId(300); v.setValue(0);
            p.onVarbitChanged(v);
            energy.set(0);
            p.onGameTick(new GameTick());
            p.onOverheadTextChanged(new OverheadTextChanged(local, "Smashing!"));
            executor.submit(() -> {}).get(5, TimeUnit.SECONDS);
            if (plays.get() != 1) throw new AssertionError("Expected one audio call, got " + plays.get());
            if (overlay.visibleTotal() != 1 || !"1".equals(stored.get())) throw new AssertionError("First counter increment");
            tick.set(300); energy.set(1000); p.onGameTick(new GameTick());
            p.onOverheadTextChanged(new OverheadTextChanged(local, "Smashing!"));
            p.onVarbitChanged(v); energy.set(0); p.onGameTick(new GameTick());
            executor.submit(() -> {}).get(5, TimeUnit.SECONDS);
            if (plays.get() != 2 || overlay.visibleTotal() != 2 || !"2".equals(stored.get())) throw new AssertionError("Second spec result");
            if (filenames.get(0).equals(filenames.get(1))) throw new AssertionError("Repeated audio variant");
            Files.delete(temp.resolve("smashing.wav"));
            Files.delete(temp.resolve("smashing-2.wav"));
            tick.set(500); energy.set(1000); p.onGameTick(new GameTick());
            p.onOverheadTextChanged(new OverheadTextChanged(local, "Smashing!"));
            p.onVarbitChanged(v); energy.set(0); p.onGameTick(new GameTick());
            executor.submit(() -> {}).get(5, TimeUnit.SECONDS);
            if (plays.get() != 3 || overlay.visibleTotal() != 3 || !"3".equals(stored.get())) throw new AssertionError("Bundled spec result");
            if (!filenames.get(2).startsWith("/com/whimbsee/smashing/audio/")) throw new AssertionError("Expected bundled WAV");
            for (int i = 1; i <= 30; i++)
            {
                String name = i == 1 ? "smashing.wav" : "smashing-" + i + ".wav";
                java.net.URL url = SmashingPlugin.class.getResource("/com/whimbsee/smashing/audio/" + name);
                if (url == null) throw new AssertionError("Missing bundled WAV " + name);
                try (javax.sound.sampled.AudioInputStream clip = javax.sound.sampled.AudioSystem.getAudioInputStream(url))
                {
                    if (clip.getFormat().getSampleRate() != 22050 || clip.getFormat().getSampleSizeInBits() != 16 || clip.getFormat().getChannels() != 1 || clip.getFrameLength() <= 0)
                        throw new AssertionError("Invalid WAV format " + name);
                }
            }
            p.shutDown();
            if (overlay.visibleTotal() != 0) throw new AssertionError("Counter remains after shutdown");
            System.out.println("PASS: real RuneLite event classes + local-player filtering + local override + bundled fallback, 30 valid packaged WAVs, exactly three counter increments");
        }
        finally { executor.shutdownNow(); Files.deleteIfExists(temp.resolve("smashing.wav")); Files.deleteIfExists(temp.resolve("smashing-2.wav")); Files.deleteIfExists(temp); }
    }
}




