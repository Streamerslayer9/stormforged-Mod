package com.stormforged.network;

import com.stormforged.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: open the perk screen (sent by the Stormheart Altar). */
public class OpenPerkScreenPacket {
    public OpenPerkScreenPacket() {}

    public void encode(FriendlyByteBuf buf) {}

    public static OpenPerkScreenPacket decode(FriendlyByteBuf buf) {
        return new OpenPerkScreenPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::openPerkScreen));
        ctx.get().setPacketHandled(true);
    }
}
