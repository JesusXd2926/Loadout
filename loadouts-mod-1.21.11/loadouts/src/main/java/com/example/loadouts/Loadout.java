package com.example.loadouts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.sounds.SoundSource;

import java.util.LinkedHashMap;
import java.util.Map;

/** A named set of settings. A null field means "don't touch this setting". */
public class Loadout {
    public String name;

    // vanilla settings
    public Integer renderDistance;
    public Integer simulationDistance;
    public Integer maxFps;              // 260 = unlimited
    public Integer particles;           // 0 = all, 1 = decreased, 2 = minimal
    public Double masterVolume;         // 0.0 - 1.0
    public Double brightness;           // 0.0 - 1.0
    public Double entityDistance;       // 0.5 - 5.0
    public Boolean pauseOnLostFocus;

    // settings of other mods (Sodium, Sodium Extra, ...), key = "providerId:path.to.setting"
    public Map<String, Object> mods = new LinkedHashMap<>();

    public Loadout() {}
    public Loadout(String name) { this.name = name; }

    public boolean isEmpty() {
        return renderDistance == null && simulationDistance == null && maxFps == null
                && particles == null && masterVolume == null && brightness == null
                && entityDistance == null && pauseOnLostFocus == null
                && (mods == null || mods.isEmpty());
    }

    /** Apply this loadout to the live game and save. Returns a short status line. */
    public String apply() {
        if (isEmpty()) return name + " is empty. Set your game up, then click Save.";
        Minecraft mc = Minecraft.getInstance();
        Options o = mc.options;
        if (renderDistance != null) o.renderDistance().set(renderDistance);
        if (simulationDistance != null) o.simulationDistance().set(simulationDistance);
        if (maxFps != null) o.framerateLimit().set(maxFps);
        if (particles != null) o.particles().set(ParticleStatus.byId(particles));
        if (masterVolume != null) o.getSoundSourceOptionInstance(SoundSource.MASTER).set(masterVolume);
        if (brightness != null) o.gamma().set(brightness);
        if (entityDistance != null) o.entityDistanceScaling().set(entityDistance);
        if (pauseOnLostFocus != null) o.pauseOnLostFocus = pauseOnLostFocus;
        o.save();

        String extra = "";
        if (mods != null && !mods.isEmpty()) {
            ModBridge.Result r = ModBridge.apply(mods);
            if (r.applied > 0 && mc.level != null && mc.levelRenderer != null) {
                mc.levelRenderer.allChanged(); // make renderer mods pick up the changes
            }
            if (!r.failed.isEmpty()) extra = " (" + r.failed.size() + " mod settings skipped)";
        }
        return "Applied: " + name + extra;
    }

    /** Copy the game's current settings (vanilla + supported mods) into this loadout. */
    public void captureCurrent() {
        Options o = Minecraft.getInstance().options;
        renderDistance = o.renderDistance().get();
        simulationDistance = o.simulationDistance().get();
        maxFps = o.framerateLimit().get();
        particles = o.particles().get().getId();
        masterVolume = o.getSoundSourceOptionInstance(SoundSource.MASTER).get();
        brightness = o.gamma().get();
        entityDistance = o.entityDistanceScaling().get();
        pauseOnLostFocus = o.pauseOnLostFocus;
        if (mods == null) mods = new LinkedHashMap<>();
        mods.clear();
        ModBridge.capture(mods);
    }
}
