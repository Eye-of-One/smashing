package com.whimbsee.smashing;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.Locale;
import java.util.function.LongSupplier;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.TitleComponent;

final class SmashingOverlay extends OverlayPanel
{
    private static final long DURATION_NANOS = 5_000_000_000L;
    private final LongSupplier nanoTime;
    private volatile Popup popup;

    @Inject SmashingOverlay() { this(System::nanoTime); }

    SmashingOverlay(LongSupplier nanoTime)
    {
        this.nanoTime = nanoTime;
        setPosition(OverlayPosition.TOP_LEFT);
        panelComponent.setPreferredSize(new Dimension(78, 0));
    }

    void show(long total)
    {
        popup = new Popup(total, nanoTime.getAsLong());
    }

    void hide() { popup = null; }

    long visibleTotal()
    {
        Popup current = popup;
        return current != null && nanoTime.getAsLong() - current.started < DURATION_NANOS ? current.total : 0;
    }

    @Override public Dimension render(Graphics2D graphics)
    {
        long total = visibleTotal();
        if (total == 0) return null;
        String number = String.format(Locale.US, "%,d", total);
        int textWidth = Math.max(graphics.getFontMetrics().stringWidth("Smashing!"), graphics.getFontMetrics().stringWidth(number));
        panelComponent.setPreferredSize(new Dimension(Math.max(78, textWidth + 16), 0));
        panelComponent.getChildren().add(TitleComponent.builder().text("Smashing!").color(new Color(255, 205, 88)).build());
        panelComponent.getChildren().add(TitleComponent.builder().text(number).color(Color.WHITE).build());
        return super.render(graphics);
    }

    private static final class Popup
    {
        final long total;
        final long started;
        Popup(long total, long started) { this.total = total; this.started = started; }
    }
}

