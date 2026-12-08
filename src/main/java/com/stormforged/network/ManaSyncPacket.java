package com.stormforged.network;

import com.stormforged.mana.ClientMana;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ManaSyncPacket {
    private final float mana;
    private final float max;

    public ManaSyncPacket(float mana, float max) {
        this.mana = mana;
        this.max = max;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(mana);
        buf.writeFloat(max);
    }

    public static ManaSyncPacket decode(FriendlyByteBuf buf) {
        return new ManaSyncPacket(buf.readFloat(), buf.readFloat());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientMana.set(mana, max));
        ctx.get().setPacketHandled(true);
    }
}
