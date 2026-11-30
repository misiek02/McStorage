package pl.misiek.copperpipes.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;
import pl.misiek.copperpipes.client.render.FlowingItems;
import pl.misiek.copperpipes.client.screen.CardEditScreen;
import pl.misiek.copperpipes.packet.CardPresetsPayload;
import pl.misiek.copperpipes.registry.ModMenus;

public class CopperPipesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientConfig.load();
		MenuScreens.register(ModMenus.CARD_EDIT, CardEditScreen::new);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CardEditScreen.clearRegistryNames());
		ClientPlayNetworking.registerGlobalReceiver(CardPresetsPayload.TYPE, (payload, context) -> CardEditScreen.setPresets(payload.presets()));
		FlowingItems.init();
		FpsCommand.register();
		ConfigCommand.register();
	}
}
