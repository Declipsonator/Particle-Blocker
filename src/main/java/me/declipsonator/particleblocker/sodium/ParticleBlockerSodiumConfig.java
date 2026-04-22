/*
 * Copyright (c) 2024  Declipsonator. All rights reserved.
 *
 * This software is licensed under the GNU Lesser General Public License version 3 (LGPL-3.0).
 * You may obtain a copy of the license at <https://www.gnu.org/licenses/lgpl-3.0.html>.
 *
 */

package me.declipsonator.particleblocker.sodium;

import me.declipsonator.particleblocker.screen.ParticlesScreen;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ModOptionsBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionPageBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ParticleBlockerSodiumConfig implements ConfigEntryPoint {
    private static final Identifier OPEN_PARTICLE_MENU_OPTION_ID = Identifier.of("particle-blocker", "open_particle_menu");

    @Override
    public void registerConfigLate(ConfigBuilder configBuilder) {
        ModOptionsBuilder modOptions = configBuilder
                .registerOwnModOptions()
                .setName("Particle Blocker");

        OptionPageBuilder particlesPage = configBuilder
                .createOptionPage()
                .setName(Text.of("Particles"));

        OptionGroupBuilder linksGroup = configBuilder
                .createOptionGroup()
                .setName(Text.of("Particle Controls"));

        linksGroup.addOption(configBuilder
                .createExternalButtonOption(OPEN_PARTICLE_MENU_OPTION_ID)
                .setName(Text.of("Open Particle Menu"))
                .setTooltip(Text.of("Open Particle Blocker's full particle filter screen."))
                .setEnabled(true)
                .setScreenConsumer(parent -> {
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client != null) {
                        client.setScreen(new ParticlesScreen(parent, client.options));
                    }
                }));

        particlesPage.addOptionGroup(linksGroup);
        modOptions.addPage(particlesPage);
    }
}
