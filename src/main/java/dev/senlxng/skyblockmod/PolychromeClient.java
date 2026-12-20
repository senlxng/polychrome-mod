package dev.senlxng.skyblockmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.Modules;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.HudEditScreen;
import dev.senlxng.skyblockmod.ui.MenuScreen;
import dev.senlxng.skyblockmod.visuals.GlowLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Entry point. Registers modules, loads the config, and hooks ONE listener per game event
 * that forwards to the enabled modules (see {@link ModuleManager}).
 */
public final class PolychromeClient implements ClientModInitializer {
	private static boolean welcomed;

	private static final KeyMapping.Category KEY_CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Polychrome.MOD_ID, "main"));

	/** Opens the main menu. Default Right Shift; change it in Options > Controls. */
	public static final KeyMapping MENU_KEY = new KeyMapping(
			"key.polychrome.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, KEY_CATEGORY);

	/** Opens HUD edit mode directly. Not bound by default (the menu has a button). */
	public static final KeyMapping EDIT_HUD_KEY = new KeyMapping(
			"key.polychrome.edit_hud", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);

	@Override
	public void onInitializeClient() {
		long start = System.nanoTime();

		Modules.registerAll();
		ConfigManager.load();
		ModuleManager.start();

		SkyblockContext.init();
		KeyMappingHelper.registerKeyMapping(MENU_KEY);
		KeyMappingHelper.registerKeyMapping(EDIT_HUD_KEY);
		ClientTickEvents.END_CLIENT_TICK.register(PolychromeClient::onEndTick);
		// Readers run in the ALLOW step, so they also see lines a chat filter hides
		ClientReceiveMessageEvents.ALLOW_GAME.register(ModuleManager::allowGameMessage);
		ClientReceiveMessageEvents.MODIFY_GAME.register(ModuleManager::formatGameMessage);
		ScreenEvents.AFTER_INIT.register(ModuleManager::fireScreenInit);
		LevelRenderEvents.COLLECT_SUBMITS.register(ModuleManager::fireWorldRender);
		LivingEntityRenderLayerRegistrationCallback.EVENT.register(PolychromeClient::addGlowLayer);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> PolychromeCommand.register(dispatcher));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> ModuleManager.fireTooltip(stack, lines));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Polychrome.MOD_ID, "hud"),
				ModuleManager::renderHud);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> ConfigManager.saveNow());
		// A brand-new install: say hello once, on the first world or server joined
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			if (ConfigManager.firstRun() && !welcomed) {
				welcomed = true;
				mc.execute(() -> {
					if (mc.player != null) {
						mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[Polychrome] ")
								.withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)
								.append(net.minecraft.network.chat.Component.literal("Thanks for installing! Right Shift opens the"
										+ " menu. /polychrome lists the commands; /polychrome status shows what's working.")
										.withStyle(net.minecraft.ChatFormatting.GRAY)));
					}
				});
			}
		});

		Polychrome.LOGGER.info("{} {} loaded {} modules in {} ms", Polychrome.NAME, Polychrome.VERSION,
				ModuleManager.all().size(), (System.nanoTime() - start) / 1_000_000);
	}

	/** End Visuals' glow layer goes on every living-entity renderer; it does nothing outside the End. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void addGlowLayer(net.minecraft.world.entity.EntityType<?> type,
			net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?, ?> renderer,
			LivingEntityRenderLayerRegistrationCallback.RegistrationHelper helper,
			net.minecraft.client.renderer.entity.EntityRendererProvider.Context context) {
		helper.register(new GlowLayer(renderer));
	}

	private static void onEndTick(Minecraft mc) {
		while (MENU_KEY.consumeClick()) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(new MenuScreen());
			}
		}
		while (EDIT_HUD_KEY.consumeClick()) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(new HudEditScreen(null));
			}
		}
		SkyblockContext.tick(mc); // before modules, so they see fresh data
		ModuleManager.tick(mc);
		ConfigManager.tick();
		if (DevSmokeTest.ENABLED) {
			DevSmokeTest.tick(mc);
		}
	}
}
