package com.example.loadouts;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoadoutsClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("loadouts");
    public static LoadoutConfig CONFIG;

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("loadouts", "main"));

    private static KeyMapping openKey;
    private static KeyMapping nextKey;
    private static int current = -1;

    @Override
    public void onInitializeClient() {
        CONFIG = LoadoutConfig.load();

        openKey = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.loadouts.open", GLFW.GLFW_KEY_K, CATEGORY));
        nextKey = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.loadouts.next", GLFW.GLFW_KEY_J, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                mc.setScreen(new LoadoutScreen());
            }
            while (nextKey.consumeClick()) {
                int n = CONFIG.loadouts.size();
                for (int tries = 0; tries < n; tries++) {       // cycle, skipping empty loadouts
                    current = (current + 1) % n;
                    Loadout l = CONFIG.loadouts.get(current);
                    if (l.isEmpty()) continue;
                    String msg = l.apply();
                    if (mc.player != null) mc.player.displayClientMessage(Component.literal(msg), true);
                    break;
                }
            }
        });
    }
}
