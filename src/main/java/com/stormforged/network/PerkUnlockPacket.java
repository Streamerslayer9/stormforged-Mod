package com.stormforged.network;

import com.stormforged.perk.PerkHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PerkUnlockPacket {
    private final int perkId;

    public PerkUnlockPacket(int perkId) {
        this.perkId = perkId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(perkId);
    }

    public static PerkUnlockPacket decode(FriendlyByteBuf buf) {
        return new PerkUnlockPacket(buf.readByte());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (sender != null) {
                PerkHelper.tryUnlock(sender, perkId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
