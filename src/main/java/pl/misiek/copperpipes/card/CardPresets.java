package pl.misiek.copperpipes.card;

import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import pl.misiek.copperpipes.CopperPipes;
import pl.misiek.copperpipes.packet.CardPresetsPayload;

/**
 * Card presets from datapacks ({@code data/<namespace>/card_presets/*.json}). The server loads them on start and
 * on {@code /reload} and sends them to every player, because the card editor runs on the client.
 */
public final class CardPresets extends SimpleJsonResourceReloadListener<CardPreset> {
	private static List<CardPreset> presets = List.of();

	private CardPresets() {
		super(CardPreset.CODEC, FileToIdConverter.json("card_presets"));
	}

	public static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(CopperPipes.id("card_presets"), new CardPresets());
		// Fired for a joining player and for everyone after /reload.
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
			if (ServerPlayNetworking.canSend(player, CardPresetsPayload.TYPE)) {
				ServerPlayNetworking.send(player, new CardPresetsPayload(presets));
			}
		});
	}

	@Override
	protected void apply(Map<Identifier, CardPreset> loaded, ResourceManager manager, ProfilerFiller profiler) {
		// Sorted by id so the order is stable; the client sorts again by translated name.
		presets = loaded.entrySet().stream()
				.sorted(Map.Entry.comparingByKey())
				.map(Map.Entry::getValue)
				.limit(CardPresetsPayload.MAX_PRESETS)
				.toList();
		CopperPipes.LOGGER.info("Loaded {} card presets", presets.size());
	}

	public static List<CardPreset> all() {
		return presets;
	}
}
