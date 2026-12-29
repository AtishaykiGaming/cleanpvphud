package dev.cleanhud;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CleanHud implements ClientModInitializer {
    private static final int WIDTH = 110;
    private int x = 6, y = 6;

    @Override
    public void onInitializeClient() {
        loadConfig();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("cleanpvphud", "hud"), this::draw);
    }

    // Position is set in config/cleanpvphud.properties
    private void loadConfig() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("cleanpvphud.properties");
        try {
            if (Files.notExists(file)) Files.writeString(file, "x=6\ny=6\n");
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
            x = Integer.parseInt(p.getProperty("x", "6").trim());
            y = Integer.parseInt(p.getProperty("y", "6").trim());
        } catch (IOException | NumberFormatException e) {
            System.err.println("Clean PvP HUD: bad config, using defaults");
        }
    }

    private void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return;

        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player.getUUID());
        int line = y;
        line = row(g, mc, line, "FPS " + mc.getFps() + (info == null ? "" : "  " + info.getLatency() + "ms"), 0xFFFFFFFF);

        int totems = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
        }
        line = row(g, mc, line, "Totems " + totems, totems > 1 ? 0xFFFFFF55 : 0xFFFF5555);

        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = player.getItemBySlot(slot);
            if (s.isEmpty() || !s.isDamageableItem()) continue;
            int pct = 100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage();
            g.fill(x, line, x + WIDTH, line + 18, 0x90000000);
            g.item(s, x + 2, line + 1);
            g.text(mc.font, pct + "%", x + 24, line + 5, pct > 50 ? 0xFF55FF55 : pct > 20 ? 0xFFFFAA00 : 0xFFFF5555, true);
            line += 18;
        }

        for (MobEffectInstance e : player.getActiveEffects()) {
            int sec = e.getDuration() / 20;
            String time = e.isInfiniteDuration() ? "--" : String.format("%d:%02d", sec / 60, sec % 60);
            String name = e.getEffect().value().getDisplayName().getString();
            if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
            line = row(g, mc, line, name + " " + time, 0xFFAADDFF);
        }
    }

    private int row(GuiGraphicsExtractor g, Minecraft mc, int top, String text, int color) {
        g.fill(x, top, x + Math.max(WIDTH, mc.font.width(text) + 8), top + 12, 0x90000000);
        g.text(mc.font, text, x + 4, top + 2, color, true);
        return top + 12;
    }
}
