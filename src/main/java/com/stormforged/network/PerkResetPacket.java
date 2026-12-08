package com.stormforged.network;

import com.stormforged.perk.PerkHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PerkResetPacket {
    public PerkResetPacket() {}

    public void encode(FriendlyByteBuf buf) {}

    public static PerkResetPacket decode(FriendlyByteBuf buf) {
        return new PerkResetPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (sender != null) {
                PerkHelper.reset(sender);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
