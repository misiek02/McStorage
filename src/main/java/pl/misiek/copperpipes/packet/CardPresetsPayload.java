package pl.misiek.copperpipes.packet;

import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import pl.misiek.copperpipes.CopperPipes;
import pl.misiek.copperpipes.card.CardPreset;

/** Server -> client: all card presets from the server's datapacks, sent on join and after /reload. */
public record CardPresetsPayload(List<CardPreset> presets) implements CustomPacketPayload {
	public static final int MAX_PRESETS = 256;
	public static final Type<CardPresetsPayload> TYPE = new Type<>(CopperPipes.id("card_presets"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CardPresetsPayload> CODEC =
			CardPreset.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_PRESETS)).map(CardPresetsPayload::new, CardPresetsPayload::presets);

	@Override
	public Type<CardPresetsPayload> type() {
		return TYPE;
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}
}
