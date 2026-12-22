package uz.visual;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class UzVisual implements ClientModInitializer {
    private static final int BG = 0xA0101018, ACCENT = 0xFFB388FF, WHITE = 0xFFFFFFFF;
    private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean wasLeft, wasRight, wasGround = true;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.uzvisual.menu",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("uzvisual", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.setScreen(new Menu());
            if (mc.player == null || mc.level == null) return;
            boolean ground = mc.player.onGround();
            if (Config.on("Jump Circle") && wasGround && !ground && mc.player.getDeltaMovement().y > 0) {
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    mc.level.addParticle(ParticleTypes.END_ROD, mc.player.getX(), mc.player.getY() + 0.05, mc.player.getZ(),
                        Math.cos(a) * 0.12, 0, Math.sin(a) * 0.12);
                }
            }
            wasGround = ground;
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && Config.on("Hit Particles")) {
                for (int i = 0; i < 20; i++)
                    level.addParticle(ParticleTypes.WITCH, entity.getRandomX(0.8), entity.getRandomY(), entity.getRandomZ(0.8), 0, 0.1, 0);
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("uzvisual", "hud"), this::render);
    }

    private void box(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BG);
        g.fill(x, y, x + w, y + 1, ACCENT);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, s, x, y, color, true);
    }

    private void panel(GuiGraphics g, String s, int x, int y) {
        box(g, x, y, Minecraft.getInstance().font.width(s) + 8, 15);
        text(g, s, x + 4, y + 4, WHITE);
    }

    private void key(GuiGraphics g, String s, int x, int y, int w, boolean down) {
        g.fill(x, y, x + w, y + 18, down ? 0xC0B388FF : BG);
        g.drawCenteredString(Minecraft.getInstance().font, s, x + w / 2, y + 5, WHITE);
    }

    private int cps(ArrayDeque<Long> q, boolean down, boolean was) {
        long now = System.currentTimeMillis();
        if (down && !was) q.add(now);
        while (!q.isEmpty() && now - q.peek() > 1000) q.poll();
        return q.size();
    }

    private void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        var p = mc.player;
        int w = g.guiWidth(), h = g.guiHeight();

        if (Config.on("Watermark")) {
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
            panel(g, "UzVisual | " + mc.getFps() + " FPS | " + (info == null ? 0 : info.getLatency()) + " ms", 5, 5);
        }
        if (Config.on("Koordinata"))
            panel(g, String.format("XYZ: %d %d %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()), 5, 24);

        if (Config.on("Keystrokes")) {
            var o = mc.options;
            boolean l = o.keyAttack.isDown(), r = o.keyUse.isDown();
            int lc = cps(left, l, wasLeft), rc = cps(right, r, wasRight);
            wasLeft = l; wasRight = r;
            key(g, "W", 25, 45, 18, o.keyUp.isDown());
            key(g, "A", 5, 65, 18, o.keyLeft.isDown());
            key(g, "S", 25, 65, 18, o.keyDown.isDown());
            key(g, "D", 45, 65, 18, o.keyRight.isDown());
            key(g, "L " + lc, 5, 85, 28, l);
            key(g, "R " + rc, 35, 85, 28, r);
            key(g, "SPACE", 5, 105, 58, o.keyJump.isDown());
        }

        if (Config.on("Armor HUD")) {
            int x = w / 2 + 100;
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack item = p.getItemBySlot(s);
                if (item.isEmpty()) continue;
                g.renderItem(item, x, h - 20);
                g.renderItemDecorations(mc.font, item, x, h - 20);
                x += 18;
            }
        }

        if (Config.on("Effektlar")) {
            int y = h / 2 - 40;
            for (MobEffectInstance e : p.getActiveEffects()) {
                int sec = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                panel(g, e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + "  " + time, 5, y + 60);
                y += 17;
            }
        }

        if (Config.on("Target HUD") && mc.crosshairPickEntity instanceof LivingEntity t) {
            int x = w / 2 + 15, y = h / 2 + 15;
            float ratio = Math.min(1f, t.getHealth() / t.getMaxHealth());
            box(g, x, y, 120, 34);
            text(g, t.getName().getString(), x + 5, y + 5, WHITE);
            text(g, String.format("%.1f HP", t.getHealth()), x + 5, y + 16, ACCENT);
            g.fill(x + 5, y + 27, x + 115, y + 30, 0xFF333340);
            g.fill(x + 5, y + 27, x + 5 + (int) (110 * ratio), y + 30, ACCENT);
        }
    }
}
