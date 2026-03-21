/*
 * Copyright (c) 2024  Declipsonator. All rights reserved.
 *
 * This software is licensed under the GNU Lesser General Public License version 3 (LGPL-3.0).
 * You may obtain a copy of the license at <https://www.gnu.org/licenses/lgpl-3.0.html>.
 *
 */

package me.declipsonator.particleblocker.screen;

import me.declipsonator.particleblocker.ParticleBlocker;
import me.declipsonator.particleblocker.Config;
import net.minecraft.client.gui.Click;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.util.InputUtil;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.Set;

@Environment(EnvType.CLIENT)
public class ParticlesScreen extends GameOptionsScreen {
    private static final int TITLE_Y = 7;
    private static final int SEARCH_TOP = 18;
    private static final int SEARCH_HEIGHT = 20;
    private static final int SEARCH_WIDTH = 220;
    private static final int LIST_TOP = 42;
    private static final int FOOTER_HEIGHT = 36;
    private ParticlesWidget particleWidget;
    private TextFieldWidget searchField;
    private ButtonWidget changeAllButton;
    private boolean allOn = true;
    private boolean loggedFirstRender = false;

    public ParticlesScreen(Screen parent, GameOptions gameOptions) {
        super(parent, gameOptions, Text.of("Particles"));
    }

    @Override
    protected void init() {
        particleWidget = new ParticlesWidget(this, client, LIST_TOP, FOOTER_HEIGHT);
        particleWidget.position(width, Math.max(1, height - LIST_TOP - FOOTER_HEIGHT), LIST_TOP);
        addDrawableChild(particleWidget);
        ParticleBlocker.debug("ParticlesScreen init: width={}, height={}, listX={}, listY={}, listW={}, listH={}, entries={}",
                width, height, particleWidget.getX(), particleWidget.getY(), particleWidget.getWidth(), particleWidget.getHeight(), particleWidget.getParticleEntryCount());

        int searchWidth = Math.min(SEARCH_WIDTH, Math.max(120, width - 40));
        int searchX = (width - searchWidth) / 2;
        searchField = addDrawableChild(new TextFieldWidget(textRenderer, searchX, SEARCH_TOP, searchWidth, SEARCH_HEIGHT, Text.of("Search particles")));
        searchField.setPlaceholder(Text.of("Search particles..."));
        searchField.setMaxLength(128);
        searchField.setChangedListener(value -> particleWidget.setFilter(value));
        searchField.setFocused(false);
        searchField.setText("");

        changeAllButton = addDrawableChild(new ButtonWidget.Builder(Text.of("Toggle All On").copy().formatted(Formatting.GREEN), (button) -> {
            Set<Identifier> particles = Registries.PARTICLE_TYPE.getIds();
            for(Identifier particle: particles) {
                Config.setValue(particle.toString(), !allOn);
            }
            ParticleBlocker.debug("Toggled all particles to {}", !allOn);
        })
                .size(150, 20)
                .position(width / 2 -155, height - 29)
                .build());

        addDrawableChild(new ButtonWidget.Builder(ScreenTexts.DONE, (button) -> client.setScreen(parent))
                .position(width / 2 - 155 + 160, height - 29)
                .size(150, 20)
                .build());

        setFocused(particleWidget);
    }

    @Override
    protected void addOptions() {

    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, TITLE_Y, 0xFFFFFFFF);
        if (!loggedFirstRender) {
            ParticleBlocker.debug("First ParticlesScreen render: mouseX={}, mouseY={}, listX={}, listY={}, listW={}, listH={}",
                    mouseX, mouseY, particleWidget.getX(), particleWidget.getY(), particleWidget.getWidth(), particleWidget.getHeight());
            loggedFirstRender = true;
        }

        boolean allTrue = true;
        Set<Identifier> particles = Registries.PARTICLE_TYPE.getIds();

        for (Identifier particle : particles) {
            if (!Config.getValue(particle.toString())) {
                allTrue = false;
                break;
            }
        }

        allOn = allTrue;

        if(allOn) changeAllButton.setMessage(Text.of("Toggle All Off").copy().formatted(Formatting.RED));
        else changeAllButton.setMessage(Text.of("Toggle All On").copy().formatted(Formatting.GREEN));

    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        boolean handled = super.mouseClicked(click, doubleClick);
        if (searchField == null) {
            return handled;
        }

        boolean clickedSearch = searchField.isMouseOver(click.x(), click.y());
        if (clickedSearch) {
            focusSearchField("mouse");
        } else if (searchField.isFocused()) {
            unfocusSearchField("mouse");
        }

        return handled;
    }

    @Override
    public boolean keyPressed(KeyInput keyInput) {
        if (searchField != null) {
            boolean ctrlPressed = (keyInput.modifiers() & InputUtil.GLFW_MOD_CONTROL) != 0;
            if (ctrlPressed && keyInput.key() == InputUtil.GLFW_KEY_F) {
                focusSearchField("hotkey");
                return true;
            }
        }
        return super.keyPressed(keyInput);
    }

    private void focusSearchField(String source) {
        searchField.setFocused(true);
        setFocused(searchField);
        searchField.setCursorToEnd(false);
        searchField.setSelectionStart(searchField.getCursor());
        ParticleBlocker.debug("Search field focused by {}", source);
    }

    private void unfocusSearchField(String source) {
        searchField.setFocused(false);
        if (getFocused() == searchField) {
            setFocused(particleWidget);
        }
        ParticleBlocker.debug("Search field unfocused by {}", source);
    }

    @Override
    public void close() {
        ParticleBlocker.debug("Closing ParticlesScreen and saving config");
        Config.saveConfig();
        this.client.setScreen(this.parent);
    }
}
