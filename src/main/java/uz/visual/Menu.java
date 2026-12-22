package uz.visual;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    public Menu() { super(Component.literal("UzVisual")); }

    @Override
    protected void init() {
        int i = 0;
        for (String k : Config.ON.keySet()) {
            int x = width / 2 - 155 + (i % 2) * 160, y = height / 2 - 50 + (i / 2) * 25;
            addRenderableWidget(Button.builder(label(k), b -> {
                Config.ON.put(k, !Config.on(k));
                b.setMessage(label(k));
                Config.save();
            }).bounds(x, y, 150, 20).build());
            i++;
        }
    }

    private Component label(String k) { return Component.literal(k + (Config.on(k) ? ": §aON" : ": §cOFF")); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, "UzVisual", width / 2, height / 2 - 70, 0xFFB388FF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
