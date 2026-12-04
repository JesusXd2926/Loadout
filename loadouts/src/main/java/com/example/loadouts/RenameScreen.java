package com.example.loadouts;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class RenameScreen extends Screen {
    private final Screen parent;
    private final Loadout loadout;
    private EditBox box;

    public RenameScreen(Screen parent, Loadout loadout) {
        super(Component.literal("Rename loadout"));
        this.parent = parent;
        this.loadout = loadout;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        box = new EditBox(this.font, cx - 100, 70, 200, 20, Component.literal("Name"));
        box.setMaxLength(24);
        box.setValue(loadout.name);
        addRenderableWidget(box);
        setInitialFocus(box);

        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
                .bounds(cx - 100, 100, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(cx + 2, 100, 98, 20).build());
    }

    private void save() {
        String n = box.getValue().trim();
        if (!n.isEmpty()) {
            loadout.name = n;
            LoadoutsClient.CONFIG.save();
        }
        onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 257 || event.key() == 335) { save(); return true; } // Enter
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 40, 0xFFFFFFFF);
    }
}
