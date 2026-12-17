package com.whimbsee.smashing;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Filepath;
import net.runelite.client.ui.overlay.OverlayManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
    name = "Smashing!",
    description = "Play a random Smashing! sound and briefly show your pickaxe special attack count.",
    tags = {"mining", "pickaxe", "sound", "meme"},
    internalName = "smashing",
    enabledByDefault = false
)
public class SmashingPlugin extends Plugin
{
    private static final Logger log = LoggerFactory.getLogger(SmashingPlugin.class);
    private static final int SPECIAL_ATTACK_ENERGY = 300;
    private static final long MAX_AUDIO_BYTES = 2 * 1024 * 1024;
    private static final String BUNDLED_AUDIO = "/com/whimbsee/smashing/audio/";
    @Inject private Client client;
    @Inject private AudioPlayer audioPlayer;
    @Inject private ScheduledExecutorService executor;
    @Inject private OverlayManager overlayManager;
    @Inject private SmashingOverlay overlay;
    @Inject private SpecCounter counter;
    private final SpecDetector detector = new SpecDetector();
    private final ClipSelector selector = new ClipSelector(new Random());
    private volatile Filepath audio;

    @Override protected void startUp() throws IOException
    {
        detector.reset();
        audio = getPluginDirectory();
        overlay.hide();
        counter.resetFallback();
        overlayManager.add(overlay);
        log.info("Smashing! enabled; audio folder: {}", audio);
    }

    @Override protected void shutDown()
    {
        audio = null;
        overlay.hide();
        if (overlayManager != null) overlayManager.remove(overlay);
        detector.reset();
    }

    @Subscribe public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN)
        {
            detector.reset();
            if (event.getGameState() != GameState.LOADING) { overlay.hide(); counter.resetFallback(); }
        }
    }

    @Subscribe public void onGameTick(GameTick event)
    {
        if (client.getGameState() == GameState.LOGGED_IN)
        {
            // Keep a baseline even if the plugin was enabled after logging in.
            handleMatch(detector.energyChanged(client.getVarpValue(SPECIAL_ATTACK_ENERGY), client.getTickCount()));
        }
    }

    @Subscribe public void onVarbitChanged(VarbitChanged event)
    {
        if (client.getGameState() == GameState.LOGGED_IN && event.getVarpId() == SPECIAL_ATTACK_ENERGY)
        {
            handleMatch(detector.energyChanged(event.getValue(), client.getTickCount()));
        }
    }

    @Subscribe public void onOverheadTextChanged(OverheadTextChanged event)
    {
        if (client.getGameState() == GameState.LOGGED_IN && client.getLocalPlayer() != null)
        {
            handleMatch(detector.overhead(event.getActor() == client.getLocalPlayer(), event.getOverheadText(), client.getTickCount()));
        }
    }

    private void handleMatch(boolean matched)
    {
        final Filepath folder = audio;
        if (!matched || folder == null) return;
        overlay.show(counter.record());
        log.debug("Smashing! confirmed local pickaxe special.");
        executor.execute(() -> {
            if (audio != folder) return;
            try
            {
                List<String> available = new ArrayList<>();
                // Only expected local filenames are examined; arbitrary paths are never accepted.
                for (int i = 1; i <= 30; i++)
                {
                    String name = i == 1 ? "smashing.wav" : "smashing-" + i + ".wav";
                    Filepath file = folder.join(name);
                    if (file.exists() && file.size() <= MAX_AUDIO_BYTES) available.add(name);
                }
                boolean useLocal = !available.isEmpty();
                if (!useLocal)
                {
                    for (int i = 1; i <= 30; i++)
                    {
                        String name = i == 1 ? "smashing.wav" : "smashing-" + i + ".wav";
                        if (SmashingPlugin.class.getResource(BUNDLED_AUDIO + name) != null) available.add(name);
                    }
                }
                String selected = selector.choose(available);
                if (selected == null)
                {
                    log.warn("Smashing! has no bundled WAVs or local WAVs under 2 MiB in {}", folder);
                    return;
                }
                if (audio == folder)
                {
                    if (useLocal) audioPlayer.play(folder.join(selected), 0f);
                    else audioPlayer.play(SmashingPlugin.class, BUNDLED_AUDIO + selected, 0f);
                }
            }
            catch (Exception e)
            {
                log.warn("Could not play Smashing! audio", e);
            }
        });
    }
}


