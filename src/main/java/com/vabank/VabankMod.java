package com.vabank;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class VabankMod implements ModInitializer {
    public static final String MOD_ID = "vabank";
    /** Единственный ник, которому открывается пульт. */
    public static final String ADMIN = "R3nn1t";

    public static boolean isAdmin(ServerPlayerEntity p) {
        return ADMIN.equals(p.getGameProfile().getName());
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Packets.OpenPanel.ID, Packets.OpenPanel.CODEC);
        PayloadTypeRegistry.playC2S().register(Packets.Bet.ID, Packets.Bet.CODEC);
        PayloadTypeRegistry.playC2S().register(Packets.SetOdds.ID, Packets.SetOdds.CODEC);
        PayloadTypeRegistry.playS2C().register(Packets.Snapshot.ID, Packets.Snapshot.CODEC);

        // Ставка в сундуке (для всех)
        ServerPlayNetworking.registerGlobalReceiver(Packets.Bet.ID,
                (payload, ctx) -> Casino.bet(ctx.player()));

        // Пульт: не-админу сервер молчит, вообще ничего не происходит
        ServerPlayNetworking.registerGlobalReceiver(Packets.OpenPanel.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            if (!isAdmin(p)) return;
            ServerPlayNetworking.send(p, new Packets.Snapshot(OddsManager.snapshot(ctx.server())));
        });

        ServerPlayNetworking.registerGlobalReceiver(Packets.SetOdds.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            if (!isAdmin(p)) return;

            String[] parts = payload.value().split("\\|", 2);
            if (parts.length < 2) return;
            String target = parts[0];
            String body = parts[1];

            if ("ALL".equals(target)) {
                int[] w = OddsManager.parse(body);
                if (w == null) { p.sendMessage(Text.literal("§cСумма шансов = 0"), true); return; }
                OddsManager.global = w;
            } else {
                ServerPlayerEntity t = ctx.server().getPlayerManager().getPlayer(target);
                if (t == null) { p.sendMessage(Text.literal("§cИгрок не найден"), true); return; }
                if ("reset".equals(body)) {
                    OddsManager.personal.remove(t.getUuid());
                } else {
                    int[] w = OddsManager.parse(body);
                    if (w == null) { p.sendMessage(Text.literal("§cСумма шансов = 0"), true); return; }
                    OddsManager.personal.put(t.getUuid(), w);
                }
            }
            p.sendMessage(Text.literal("§7[ok]"), true); // видно только админу
        });

        ServerTickEvents.END_SERVER_TICK.register(Movement::tick);
    }
}
