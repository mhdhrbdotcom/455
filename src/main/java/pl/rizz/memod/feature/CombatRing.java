package pl.rizz.memod.feature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Okrąg wokół celu w trakcie walki. */
public final class CombatRing implements ClientModInitializer {
    private static final String[] STYLES = {"Wyłączony", "Latający okrąg", "Podwójny okrąg", "Spirala"};
    private static final String[] COLOR_NAMES = {"Fiolet", "Róż", "Lód", "Lawa", "Tęcza"};
    private static final int[][] COLORS = {{0x8A2BFF, 0xE0A0FF}, {0xFF3CA6, 0xFFD0F0}, {0x30B8FF, 0xE0FAFF}, {0xFF3000, 0xFFD23C}};
    private static final int COMBAT_TICKS = 100; // 5 sekund po ostatnim ciosie

    private static int style = 0; // domyślnie wyłączony
    private static int color = 0;

    private static Entity target;
    private static ClientLevel targetWorld;
    private static int ticksLeft;
    private static int burstAge = -1;
    private static int time;

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping styleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Okrąg w walce: styl", 74, "RizzmeVisuals")); // J
        KeyMapping colorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Okrąg w walce: kolor", 75, "RizzmeVisuals")); // K

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide && entity instanceof LivingEntity && style != 0) {
                target = entity;
                targetWorld = (ClientLevel) world;
                ticksLeft = COMBAT_TICKS;
                burstAge = 0;
            }
            return InteractionResult.PASS; // nie zmieniamy samego ataku
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (styleKey.consumeClick()) {
                style = (style + 1) % STYLES.length;
                announce(mc, "Okrąg w walce: " + STYLES[style]);
            }
            while (colorKey.consumeClick()) {
                color = (color + 1) % COLOR_NAMES.length;
                announce(mc, "Kolor okręgu: " + COLOR_NAMES[color]);
            }
            tick(mc);
        });
    }

    private static void tick(Minecraft mc) {
        if (target == null || mc.isPaused()) return;
        if (style == 0 || mc.level != targetWorld || !target.isAlive() || --ticksLeft <= 0) {
            target = null;
            return;
        }
        time++;
        double x = target.getX(), y = target.getY(), z = target.getZ();
        double height = target.getBbHeight();
        double radius = target.getBbWidth() * 0.8 + 0.2;

        if (style == 3) {
            for (int i = 0; i < 6; i++) {
                double t = (time * 6 + i) / 90.0;
                dot(mc, x, y + (t % 1.0) * height, z, radius, t * 12.0, 0.55f, i / 6.0);
                dot(mc, x, y + (t % 1.0) * height, z, radius, t * 12.0 + Math.PI, 0.55f, i / 6.0);
            }
        } else {
            double wave = (Math.sin(time * 0.18) + 1) / 2;
            circle(mc, x, y + wave * height, z, radius, 0.6f);
            if (style == 2) circle(mc, x, y + (1 - wave) * height, z, radius, 0.45f);
        }

        // rozchodzący się okrąg pod nogami po każdym ciosie
        if (burstAge >= 0) {
            circle(mc, x, y + 0.1, z, radius + burstAge * 0.22, 0.8f);
            if (++burstAge > 5) burstAge = -1;
        }
    }

    private static void circle(Minecraft mc, double x, double y, double z, double radius, float size) {
        int points = 28;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points + time * 0.08;
            dot(mc, x, y, z, radius, angle, size, (double) i / points);
        }
    }

    private static void dot(Minecraft mc, double x, double y, double z, double radius, double angle, float size, double part) {
        mc.level.addParticle(new DustParticleOptions(colorAt(part), size),
                x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius, 0, 0, 0);
    }

    private static int colorAt(double part) {
        if (color == 4) return rainbow((part + time * 0.02) % 1.0);
        double t = 1 - Math.abs(part * 2 - 1); // płynnie tam i z powrotem
        int a = COLORS[color][0], b = COLORS[color][1];
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (a >> shift) & 255, to = (b >> shift) & 255;
            result |= (int) (from + (to - from) * t) << shift;
        }
        return result;
    }

    private static int rainbow(double h) {
        int result = 0;
        for (int i = 0; i < 3; i++) {
            double k = (h * 6 + 5 - i * 2) % 6;
            double v = 1 - Math.max(0, Math.min(1, Math.min(k, 4 - k)));
            result = (result << 8) | (int) (v * 255);
        }
        return result;
    }

    private static void announce(Minecraft mc, String text) {
        save();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("rizzmevisuals-krag.txt");
    }

    private static void load() {
        try {
            if (!Files.exists(file())) return;
            String[] parts = Files.readString(file()).trim().split(",");
            style = Math.floorMod(Integer.parseInt(parts[0]), STYLES.length);
            color = Math.floorMod(Integer.parseInt(parts[1]), COLOR_NAMES.length);
        } catch (IOException | RuntimeException e) {
            style = 0;
            color = 0;
        }
    }

    private static void save() {
        try {
            Files.writeString(file(), style + "," + color);
        } catch (IOException e) {
            System.err.println("[RizzmeVisuals] Nie można zapisać ustawień okręgu: " + e.getMessage());
        }
    }
}
