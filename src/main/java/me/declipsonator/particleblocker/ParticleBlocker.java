/*
 * Copyright (c) 2024  Declipsonator. All rights reserved.
 *
 * This software is licensed under the GNU Lesser General Public License version 3 (LGPL-3.0).
 * You may obtain a copy of the license at <https://www.gnu.org/licenses/lgpl-3.0.html>.
 *
 */

package me.declipsonator.particleblocker;

import net.fabricmc.api.ModInitializer;
import net.minecraft.client.option.SimpleOption;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ParticleBlocker implements ModInitializer {
    public static final Logger LOG = LogManager.getLogger();
    private static final String DEBUG_PROPERTY = "particleblocker.debug";
    private static final boolean DEBUG_LOGS_ENABLED = Boolean.getBoolean(DEBUG_PROPERTY);
    public static SimpleOption<Boolean> particleButton;

    public static boolean isDebugLogsEnabled() {
        return DEBUG_LOGS_ENABLED;
    }

    public static void debug(String message, Object... args) {
        if (DEBUG_LOGS_ENABLED) {
            LOG.info("[ParticleBlocker][debug] " + message, args);
        }
    }

    public static void debugWarn(String message, Object... args) {
        if (DEBUG_LOGS_ENABLED) {
            LOG.warn("[ParticleBlocker][debug] " + message, args);
        }
    }

    @Override
    public void onInitialize() {
        LOG.info("Initializing Particle Blocker");
        if (isDebugLogsEnabled()) {
            LOG.info("[ParticleBlocker][debug] Debug logging enabled (set -D{}=true to force enable)", DEBUG_PROPERTY);
        }
        Config.loadConfig();
        Runtime.getRuntime().addShutdownHook(new Thread(Config::saveConfig));
        particleButton = SimpleOption.ofBoolean("here.is.a.fake.key", false);
    }

}
