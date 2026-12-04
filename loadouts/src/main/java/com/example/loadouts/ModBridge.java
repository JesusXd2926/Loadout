package com.example.loadouts;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

/**
 * Reads/writes the live config objects of other mods (Sodium, Sodium Extra, ...) through
 * reflection, so this mod has no hard dependency on them. If a mod isn't installed (or renamed
 * something), that provider is simply skipped.
 */
public final class ModBridge {
    /** Where to find a mod's live config object: a static method or static field. */
    public static class Provider {
        public String id;         // short prefix used in the loadout, e.g. "sodium"
        public String className;  // class that exposes the config
        public String member;     // static method (no args) or static field returning the config

        public Provider() {}
        public Provider(String id, String className, String member) {
            this.id = id; this.className = className; this.member = member;
        }
    }

    public static List<Provider> defaultProviders() {
        List<Provider> l = new ArrayList<>();
        l.add(new Provider("sodium", "net.caffeinemc.mods.sodium.client.SodiumClientMod", "options"));
        l.add(new Provider("sodium-extra", "me.flashyreese.mods.sodiumextra.client.SodiumExtraClientMod", "options"));
        return l;
    }

    private static Object resolve(Provider p) {
        try {
            Class<?> c = Class.forName(p.className, false, ModBridge.class.getClassLoader());
            try {
                Method m = c.getMethod(p.member);
                return m.invoke(null);
            } catch (NoSuchMethodException e) {
                Field f = c.getField(p.member);
                return f.get(null);
            }
        } catch (Throwable t) {
            return null; // mod not installed or API changed
        }
    }

    /** Snapshot every simple setting (bool/number/string/enum) of every available provider. */
    public static void capture(Map<String, Object> out) {
        for (Provider p : LoadoutsClient.CONFIG.providers) {
            Object root = resolve(p);
            if (root == null) continue;
            walk(root, p.id + ":", "", out, 0);
        }
    }

    private static void walk(Object obj, String idPrefix, String path, Map<String, Object> out, int depth) {
        if (depth > 4) return;
        for (Field f : obj.getClass().getDeclaredFields()) {
            int mod = f.getModifiers();
            if (Modifier.isStatic(mod) || Modifier.isTransient(mod) || f.isSynthetic()) continue;
            try {
                f.setAccessible(true);
                Object v = f.get(obj);
                if (v == null) continue;
                Class<?> t = f.getType();
                String key = path + f.getName();
                if (t.isPrimitive() || v instanceof Number || v instanceof Boolean || v instanceof String) {
                    out.put(idPrefix + key, v);
                } else if (t.isEnum()) {
                    out.put(idPrefix + key, ((Enum<?>) v).name());
                } else if (!(v instanceof Collection) && !(v instanceof Map) && !t.isArray()
                        && !t.getName().startsWith("java.")) {
                    walk(v, idPrefix, key + ".", out, depth + 1);
                }
            } catch (Throwable ignored) {}
        }
    }

    /** Result of applying: how many settings were set and which ones failed. */
    public static class Result {
        public int applied;
        public final List<String> failed = new ArrayList<>();
    }

    public static Result apply(Map<String, Object> settings) {
        Result r = new Result();
        Map<String, Object> roots = new HashMap<>();
        Set<String> touched = new LinkedHashSet<>();

        for (Map.Entry<String, Object> e : settings.entrySet()) {
            String key = e.getKey();
            int colon = key.indexOf(':');
            if (colon < 0) continue;
            String id = key.substring(0, colon);
            String[] path = key.substring(colon + 1).split("\\.");
            Provider prov = null;
            for (Provider p : LoadoutsClient.CONFIG.providers) if (p.id.equals(id)) prov = p;
            if (prov == null) continue;
            Object root = roots.computeIfAbsent(id, k -> resolve(LoadoutsClient.CONFIG.providers
                    .stream().filter(p -> p.id.equals(k)).findFirst().get()));
            if (root == null) continue; // mod not installed: skip silently
            try {
                Object cur = root;
                for (int i = 0; i < path.length - 1; i++) {
                    Field f = cur.getClass().getDeclaredField(path[i]);
                    f.setAccessible(true);
                    cur = f.get(cur);
                }
                Field f = cur.getClass().getDeclaredField(path[path.length - 1]);
                f.setAccessible(true);
                f.set(cur, convert(f.getType(), e.getValue()));
                r.applied++;
                touched.add(id);
            } catch (Throwable t) {
                r.failed.add(key);
            }
        }
        for (String id : touched) persist(roots.get(id));
        return r;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Class<?> t, Object v) {
        if (t == boolean.class || t == Boolean.class)
            return v instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(v));
        if (t == int.class || t == Integer.class) return ((Number) v).intValue();
        if (t == long.class || t == Long.class) return ((Number) v).longValue();
        if (t == float.class || t == Float.class) return ((Number) v).floatValue();
        if (t == double.class || t == Double.class) return ((Number) v).doubleValue();
        if (t == String.class) return String.valueOf(v);
        if (t.isEnum()) return Enum.valueOf((Class<Enum>) t, String.valueOf(v));
        throw new IllegalArgumentException("unsupported type " + t);
    }

    /** Ask the other mod to write its config file (so the change survives a restart). */
    private static void persist(Object root) {
        try {
            Method m = root.getClass().getMethod("writeChanges");
            m.invoke(root);
            return;
        } catch (Throwable ignored) {}
        try {
            for (Method m : root.getClass().getMethods()) {
                if (m.getName().equals("writeToDisk") && Modifier.isStatic(m.getModifiers())
                        && m.getParameterCount() == 1) {
                    m.invoke(null, root);
                    return;
                }
            }
        } catch (Throwable ignored) {}
    }
}
