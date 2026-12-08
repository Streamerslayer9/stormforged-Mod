package com.stormforged.network;

import com.stormforged.perk.ClientPerks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PerkSyncPacket {
    private final int mask;
    private final int event;
    private final int perkId;

    public PerkSyncPacket(int mask, int event, int perkId) {
        this.mask = mask;
        this.event = event;
        this.perkId = perkId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(mask);
        buf.writeByte(event);
        buf.writeByte(perkId);
    }

    public static PerkSyncPacket decode(FriendlyByteBuf buf) {
        return new PerkSyncPacket(buf.readInt(), buf.readByte(), buf.readByte());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientPerks.update(mask, event, perkId));
        ctx.get().setPacketHandled(true);
    }
}
