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
import java.util.stream.Collectors;

@Environment(EnvType.CLIENT)
public class ParticlesWidget extends ElementListWidget<ParticlesWidget.ParticleEntry> {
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

        for (Identifier idParticle : particles) {
            Text text = Text.of(Arrays.stream(idParticle.getPath().split("_")).map(StringUtils::capitalize).collect(Collectors.joining(" ")));
            int width = client.textRenderer.getWidth(text);
            if (width > this.maxWidth) {
                this.maxWidth = width;
            }

            this.allEntries.add(new ParticleEntry(idParticle, text));
        }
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

    public void setFilter(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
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
        private final Identifier particle;
        private final Text particleName;
        private final String searchableName;
        private final String searchableId;

        ParticleEntry(Identifier particle, Text particleName) {
            this.particle = particle;
            this.particleName = particleName;
            this.searchableName = particleName.getString().toLowerCase(java.util.Locale.ROOT);
            this.searchableId = particle.toString().toLowerCase(java.util.Locale.ROOT);
        }

        boolean matchesFilter(String normalizedFilter) {
            return normalizedFilter.isEmpty()
                    || searchableName.contains(normalizedFilter)
                    || searchableId.contains(normalizedFilter);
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

            boolean value = Config.getValue(particle.toString());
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
                Config.changeValue(particle.toString());
                ParticleBlocker.debug("Toggled particle '{}' -> {}", particle, Config.getValue(particle.toString()));
                return true;
            }
            return false;
        }
    }
}
