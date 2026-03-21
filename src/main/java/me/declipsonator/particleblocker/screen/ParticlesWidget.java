/*
 * Copyright (c) 2024  Declipsonator. All rights reserved.
 *
 * This software is licensed under the GNU Lesser General Public License version 3 (LGPL-3.0).
 * You may obtain a copy of the license at <https://www.gnu.org/licenses/lgpl-3.0.html>.
 *
 */

package me.declipsonator.particleblocker.screen;

import com.google.common.collect.ImmutableList;
import me.declipsonator.particleblocker.Config;
import me.declipsonator.particleblocker.ParticleBlocker;
import me.declipsonator.particleblocker.utils.idComparator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Environment(EnvType.CLIENT)
public class ParticlesWidget extends ElementListWidget<ParticlesWidget.ParticleEntry> {
    private static final List<String> WIND_BURST_GUST_PARTICLE_IDS = List.of(
            "minecraft:gust",
            "minecraft:small_gust",
            "minecraft:gust_emitter_large",
            "minecraft:gust_emitter_small"
    );
    private static final String WIND_BURST_OVERRIDE_KEY = "particleblocker:wind_burst_override";
    private static final Text WIND_BURST_ALIAS_NAME = Text.of("Wind Burst (All Gusts)");
    private static final String WIND_BURST_ALIAS_KEYWORDS = "wind burst gust gusts breeze";

    private static final int ROW_HEIGHT = 24;
    private static final int NAME_LEFT_PADDING = 6;
    private static final int TOGGLE_BOX_WIDTH = 76;
    private static final int TOGGLE_BOX_HEIGHT = 18;
    private static final int TOGGLE_RIGHT_PADDING = 4;
    private static final int COLOR_ROW_HOVER = 0x20FFFFFF;
    private static final int COLOR_TOGGLE_BG = 0xA03C3C3C;
    private static final int COLOR_TOGGLE_BORDER = 0xFF8A8A8A;
    private static final int COLOR_NAME_TEXT = 0xFFFFFFFF;
    private static final int COLOR_TRUE_TEXT = 0xFF55FF55;
    private static final int COLOR_FALSE_TEXT = 0xFFFF5555;

    final ParticlesScreen parent;
    private final List<ParticleEntry> allEntries = new ArrayList<>();
    int maxWidth;
    private String activeFilter = "";
    private boolean firstEntryRendered = false;

    public ParticlesWidget(ParticlesScreen parent, MinecraftClient client, int listTop, int bottomMargin) {
        super(client, parent.width, Math.max(1, parent.height - listTop - bottomMargin), listTop, ROW_HEIGHT);
        this.parent = parent;
        ParticleBlocker.debug("Creating ParticlesWidget with width={}, height={}, top={}", parent.width, getHeight(), listTop);
        ArrayList<Identifier> particles = new ArrayList<>(Registries.PARTICLE_TYPE.getIds());
        particles.sort(new idComparator());
        ParticleBlocker.debug("Total particle ids discovered: {}", particles.size());

        List<String> presentGustParticleIds = particles.stream()
                .map(Identifier::toString)
                .filter(WIND_BURST_GUST_PARTICLE_IDS::contains)
                .toList();
        if (!presentGustParticleIds.isEmpty()) {
            updateMaxWidth(client, WIND_BURST_ALIAS_NAME);
            this.allEntries.add(new ParticleEntry(
                    presentGustParticleIds,
                    WIND_BURST_ALIAS_NAME,
                    "wind_burst_alias",
                    WIND_BURST_ALIAS_KEYWORDS,
                    true,
                    false
            ));
        }

        for (Identifier idParticle : particles) {
            Text text = Text.of(Arrays.stream(idParticle.getPath().split("_")).map(StringUtils::capitalize).collect(Collectors.joining(" ")));
            updateMaxWidth(client, text);
            this.allEntries.add(new ParticleEntry(idParticle, text));
        }

        this.allEntries.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getSortKey(), b.getSortKey()));
        applyFilterInternal();
        ParticleBlocker.debug("ParticlesWidget initialized: entries={}, rowWidth={}", this.getEntryCount(), this.getRowWidth());
        if (getHeight() <= ROW_HEIGHT) {
            ParticleBlocker.debugWarn("ParticlesWidget has suspicious height={} (rows may not render)", getHeight());
        }
    }

    @Override
    public int getRowWidth() {
        return Math.min(this.width - 20, Math.max(260, this.maxWidth + TOGGLE_BOX_WIDTH + 48));
    }

    @Override
    protected int getScrollbarX() {
        return this.getRowRight() + 6;
    }

    public int getParticleEntryCount() {
        return this.getEntryCount();
    }

    private boolean isWindBurstOverrideEnabled() {
        return Config.getValue(WIND_BURST_OVERRIDE_KEY);
    }

    private void setWindBurstOverrideEnabled(boolean enabled) {
        Config.setValue(WIND_BURST_OVERRIDE_KEY, enabled);
    }

    private void updateMaxWidth(MinecraftClient client, Text text) {
        if (client.textRenderer == null) {
            return;
        }
        int width = client.textRenderer.getWidth(text);
        if (width > this.maxWidth) {
            this.maxWidth = width;
        }
    }

    public void setFilter(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (this.activeFilter.equals(normalized)) {
            return;
        }

        this.activeFilter = normalized;
        applyFilterInternal();
        this.setScrollY(0.0);
        ParticleBlocker.debug("Applied particle filter '{}', visible entries={}", query, this.getEntryCount());
    }

    private void applyFilterInternal() {
        this.clearEntries();
        this.firstEntryRendered = false;
        for (ParticleEntry entry : this.allEntries) {
            if (entry.matchesFilter(this.activeFilter)) {
                this.addEntry(entry);
            }
        }
    }

    @Environment(EnvType.CLIENT)
    public class ParticleEntry extends ElementListWidget.Entry<ParticleEntry> {
        private final Text particleName;
        private final List<String> particleIds;
        private final String debugLabel;
        private final boolean windBurstAlias;
        private final boolean gustParticle;
        private final String searchableName;
        private final String searchableIds;
        private final String searchableKeywords;

        ParticleEntry(Identifier particle, Text particleName) {
            this(
                    List.of(particle.toString()),
                    particleName,
                    particle.toString(),
                    "",
                    false,
                    WIND_BURST_GUST_PARTICLE_IDS.contains(particle.toString())
            );
        }

        ParticleEntry(List<String> particleIds, Text particleName, String debugLabel, String extraKeywords, boolean windBurstAlias, boolean gustParticle) {
            this.particleName = particleName;
            this.particleIds = List.copyOf(particleIds);
            this.debugLabel = debugLabel;
            this.windBurstAlias = windBurstAlias;
            this.gustParticle = gustParticle;
            this.searchableName = particleName.getString().toLowerCase(Locale.ROOT);
            this.searchableIds = String.join(" ", this.particleIds).toLowerCase(Locale.ROOT);
            this.searchableKeywords = extraKeywords.toLowerCase(Locale.ROOT);
        }

        String getSortKey() {
            return particleName.getString();
        }

        boolean matchesFilter(String normalizedFilter) {
            return normalizedFilter.isEmpty()
                    || searchableName.contains(normalizedFilter)
                    || searchableIds.contains(normalizedFilter)
                    || searchableKeywords.contains(normalizedFilter);
        }

        boolean getDisplayValue() {
            if (this.windBurstAlias) {
                return isWindBurstOverrideEnabled();
            }
            if (this.gustParticle && isWindBurstOverrideEnabled()) {
                return true;
            }
            return this.areAllEnabled();
        }

        boolean areAllEnabled() {
            for (String particleId : this.particleIds) {
                if (!Config.getValue(particleId)) {
                    return false;
                }
            }
            return true;
        }

        void setAllEnabled(boolean enabled) {
            for (String particleId : this.particleIds) {
                Config.setValue(particleId, enabled);
            }
        }

        @Override
        public List<? extends Selectable> selectableChildren() {
            return ImmutableList.of();
        }

        @Override
        public List<? extends Element> children() {
            return ImmutableList.of();
        }

        @Override
        public void render(DrawContext context, int index, int y, boolean hovered, float tickDelta) {
            int x = this.getX();
            int rowY = this.getY();
            int entryWidth = this.getWidth();
            int rowHeight = this.getHeight();
            int rowRight = x + entryWidth;
            TextRenderer textRenderer = client.textRenderer;
            if (textRenderer == null) {
                return;
            }

            if (hovered) {
                context.fill(x, rowY, rowRight, rowY + rowHeight, COLOR_ROW_HOVER);
            }

            int labelY = rowY + (rowHeight - textRenderer.fontHeight) / 2;
            context.drawTextWithShadow(textRenderer, this.particleName, x + NAME_LEFT_PADDING, labelY, COLOR_NAME_TEXT);

            boolean value = this.getDisplayValue();
            int toggleRight = rowRight - TOGGLE_RIGHT_PADDING;
            int toggleLeft = toggleRight - TOGGLE_BOX_WIDTH;
            int toggleTop = rowY + (rowHeight - TOGGLE_BOX_HEIGHT) / 2;
            int toggleBottom = toggleTop + TOGGLE_BOX_HEIGHT;

            context.fill(toggleLeft, toggleTop, toggleRight, toggleBottom, COLOR_TOGGLE_BG);
            // Manual 1px border for compatibility with current DrawContext API.
            context.fill(toggleLeft, toggleTop, toggleRight, toggleTop + 1, COLOR_TOGGLE_BORDER);
            context.fill(toggleLeft, toggleBottom - 1, toggleRight, toggleBottom, COLOR_TOGGLE_BORDER);
            context.fill(toggleLeft, toggleTop, toggleLeft + 1, toggleBottom, COLOR_TOGGLE_BORDER);
            context.fill(toggleRight - 1, toggleTop, toggleRight, toggleBottom, COLOR_TOGGLE_BORDER);

            Text statusText = Text.of(value ? "true" : "false").copy().formatted(value ? Formatting.GREEN : Formatting.RED);
            int statusX = toggleLeft + (TOGGLE_BOX_WIDTH - textRenderer.getWidth(statusText)) / 2;
            int statusY = toggleTop + (TOGGLE_BOX_HEIGHT - textRenderer.fontHeight) / 2;
            context.drawTextWithShadow(textRenderer, statusText, statusX, statusY, value ? COLOR_TRUE_TEXT : COLOR_FALSE_TEXT);

            if (!firstEntryRendered && index == 0) {
                ParticleBlocker.debug("First entry render: rowX={}, rowY={}, rowW={}, rowH={}, toggleLeft={}, toggleRight={}, hovered={}",
                        x, rowY, entryWidth, rowHeight, toggleLeft, toggleRight, hovered);
                firstEntryRendered = true;
            }
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubleClick) {
            if (click.button() != 0) {
                return false;
            }

            double mouseX = click.x();
            double mouseY = click.y();
            int entryWidth = this.getWidth();
            int x = this.getX();
            int rowY = this.getY();
            int rowHeight = this.getHeight();
            int toggleRight = x + entryWidth - TOGGLE_RIGHT_PADDING;
            int toggleLeft = toggleRight - TOGGLE_BOX_WIDTH;
            int toggleTop = rowY + (rowHeight - TOGGLE_BOX_HEIGHT) / 2;
            int toggleBottom = toggleTop + TOGGLE_BOX_HEIGHT;

            if (mouseX >= toggleLeft && mouseX <= toggleRight &&
                mouseY >= toggleTop && mouseY <= toggleBottom) {
                if (this.windBurstAlias) {
                    boolean newOverrideValue = !isWindBurstOverrideEnabled();
                    setWindBurstOverrideEnabled(newOverrideValue);
                    this.setAllEnabled(newOverrideValue);
                    ParticleBlocker.debug("Toggled wind burst override -> {} (synced {} gust particles)", newOverrideValue, this.particleIds.size());
                    return true;
                }

                if (this.gustParticle && isWindBurstOverrideEnabled()) {
                    ParticleBlocker.debug("Ignored toggle for '{}' because wind burst override is active", debugLabel);
                    return true;
                }

                boolean newValue = !this.areAllEnabled();
                this.setAllEnabled(newValue);
                ParticleBlocker.debug("Toggled particle '{}' -> {} (group size={})", debugLabel, newValue, this.particleIds.size());
                return true;
            }
            return false;
        }
    }
}
