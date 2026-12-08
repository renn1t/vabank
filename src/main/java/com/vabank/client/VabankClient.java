package com.vabank.client;

import com.vabank.Packets;
import com.vabank.VabankMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class VabankClient implements ClientModInitializer {
    private boolean hWasDown = false;

    @Override
    public void onInitializeClient() {
        // Пульт по H. Клавиша НЕ регистрируется в настройках управления, поэтому там её не видно.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long handle = client.getWindow().getHandle();
            boolean down = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_H)
                    && !InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_F3);
            boolean pressedNow = down && !hWasDown;
            hWasDown = down;

            if (!pressedNow || client.player == null || client.currentScreen != null) return;
            if (!VabankMod.ADMIN.equals(client.getSession().getUsername())) return; // у остальных H просто ничего не делает
            ClientPlayNetworking.send(new Packets.OpenPanel());
        });

        // Админу прилетает снимок шансов -> открываем меню
        ClientPlayNetworking.registerGlobalReceiver(Packets.Snapshot.ID,
                (payload, ctx) -> ctx.client().setScreen(new AdminScreen(payload.data())));

        // Кнопка "Сделать ставку" в любом сундуке
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof GenericContainerScreen) {
                ButtonWidget b = ButtonWidget.builder(Text.literal("Сделать ставку"),
                                btn -> ClientPlayNetworking.send(new Packets.Bet()))
                        .dimensions(w / 2 - 55, 4, 110, 20).build();
                Screens.getButtons(screen).add(b);
            }
        });
    }
}
