package com.example.loadouts;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class LoadoutScreen extends Screen {
    private String status = "";

    public LoadoutScreen() {
        super(Component.literal("Loadouts"));
    }

    @Override
    protected void init() {
        List<Loadout> list = LoadoutsClient.CONFIG.loadouts;
        int cx = this.width / 2;
        int x0 = cx - 130;
        int y = 50;

        for (Loadout l : list) {
            String label = l.isEmpty() ? l.name + " (empty)" : l.name;

            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                status = l.apply();
            }).bounds(x0, y, 150, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
                l.captureCurrent();
                LoadoutsClient.CONFIG.save();
                status = "Saved current settings into: " + l.name;
                rebuildWidgets();
            }).bounds(x0 + 154, y, 50, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Rename"), b -> {
                minecraft.setScreen(new RenameScreen(this, l));
            }).bounds(x0 + 208, y, 52, 20).build());

            y += 26;
        }

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx - 50, y + 14, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
        if (!status.isEmpty()) {
            g.drawCenteredString(this.font, status, this.width / 2, this.height - 25, 0xFF55FF55);
        }
    }
}
