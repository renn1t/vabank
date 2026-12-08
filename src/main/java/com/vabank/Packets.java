package com.vabank;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public final class Packets {
    private Packets() {}

    /** Клиент -> сервер: "хочу открыть пульт" (сервер сам решает, можно ли). */
    public record OpenPanel() implements CustomPayload {
        public static final CustomPayload.Id<OpenPanel> ID =
                new CustomPayload.Id<>(Identifier.of(VabankMod.MOD_ID, "open_panel"));
        public static final PacketCodec<ByteBuf, OpenPanel> CODEC = PacketCodec.unit(new OpenPanel());
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Клиент -> сервер: поставить всё из открытого сундука. */
    public record Bet() implements CustomPayload {
        public static final CustomPayload.Id<Bet> ID =
                new CustomPayload.Id<>(Identifier.of(VabankMod.MOD_ID, "bet"));
        public static final PacketCodec<ByteBuf, Bet> CODEC = PacketCodec.unit(new Bet());
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Клиент -> сервер: "цель|1,2,3..." или "цель|reset". */
    public record SetOdds(String value) implements CustomPayload {
        public static final CustomPayload.Id<SetOdds> ID =
                new CustomPayload.Id<>(Identifier.of(VabankMod.MOD_ID, "set_odds"));
        public static final PacketCodec<ByteBuf, SetOdds> CODEC =
                PacketCodecs.STRING.xmap(SetOdds::new, SetOdds::value);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Сервер -> клиент (только админу): "ALL=..;Ник=..". */
    public record Snapshot(String data) implements CustomPayload {
        public static final CustomPayload.Id<Snapshot> ID =
                new CustomPayload.Id<>(Identifier.of(VabankMod.MOD_ID, "snapshot"));
        public static final PacketCodec<ByteBuf, Snapshot> CODEC =
                PacketCodecs.STRING.xmap(Snapshot::new, Snapshot::data);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }
}
