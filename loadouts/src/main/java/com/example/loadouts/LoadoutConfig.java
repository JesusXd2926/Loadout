package com.example.loadouts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class LoadoutConfig {
    /** Hard cap: there are always exactly this many loadouts. */
    public static final int SLOTS = 3;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loadouts.json");

    public List<Loadout> loadouts = new ArrayList<>();
    /** Other mods whose settings loadouts can capture/apply. */
    public List<ModBridge.Provider> providers = ModBridge.defaultProviders();

    public static LoadoutConfig load() {
        LoadoutConfig c = null;
        if (Files.exists(FILE)) {
            try {
                c = GSON.fromJson(Files.readString(FILE), LoadoutConfig.class);
            } catch (Exception e) {
                LoadoutsClient.LOGGER.warn("Could not read loadouts.json, using defaults", e);
            }
        }
        if (c == null) c = new LoadoutConfig();
        if (c.loadouts == null) c.loadouts = new ArrayList<>();
        if (c.providers == null) c.providers = ModBridge.defaultProviders();

        // enforce exactly SLOTS loadouts (trim extras, pad missing)
        while (c.loadouts.size() > SLOTS) c.loadouts.remove(c.loadouts.size() - 1);
        while (c.loadouts.size() < SLOTS) c.loadouts.add(new Loadout("Loadout " + (c.loadouts.size() + 1)));
        for (Loadout l : c.loadouts) {
            if (l.mods == null) l.mods = new LinkedHashMap<>();
            if (l.name == null || l.name.isBlank()) l.name = "Loadout";
        }
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            LoadoutsClient.LOGGER.error("Could not save loadouts.json", e);
        }
    }
}
