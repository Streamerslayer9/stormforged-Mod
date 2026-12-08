package com.stormforged.network;

import com.stormforged.Stormforged;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModNetwork {
    private static final String PROTOCOL = "3";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Stormforged.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, ManaSyncPacket.class,
                ManaSyncPacket::encode, ManaSyncPacket::decode, ManaSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, PerkSyncPacket.class,
                PerkSyncPacket::encode, PerkSyncPacket::decode, PerkSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, PerkUnlockPacket.class,
                PerkUnlockPacket::encode, PerkUnlockPacket::decode, PerkUnlockPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, PerkResetPacket.class,
                PerkResetPacket::encode, PerkResetPacket::decode, PerkResetPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, OpenPerkScreenPacket.class,
                OpenPerkScreenPacket::encode, OpenPerkScreenPacket::decode, OpenPerkScreenPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
