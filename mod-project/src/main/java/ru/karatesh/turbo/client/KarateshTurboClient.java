package ru.karatesh.turbo.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import ru.karatesh.turbo.ui.TurboHudOverlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import ru.karatesh.turbo.KarateshTurboMod;
import ru.karatesh.turbo.config.TurboConfig;
import ru.karatesh.turbo.turbo.TurboBudget;
import ru.karatesh.turbo.ui.Material3TurboScreen;

import java.util.Locale;

public class KarateshTurboClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (KarateshTurboMod.CONFIG == null) KarateshTurboMod.CONFIG = TurboConfig.load();

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> TurboHudOverlay.render(ctx, tickCounter.getTickProgress(true)));

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String trimmed = message.trim();
            if (!trimmed.equals(".turbo") && !trimmed.startsWith(".turbo ")) return true;
            MinecraftClient client = MinecraftClient.getInstance();
            String[] parts = trimmed.split("\\s+");
            if (parts.length == 1 || parts[1].equalsIgnoreCase("menu")) {
                if (client != null) client.execute(() -> client.setScreen(new Material3TurboScreen(client.currentScreen)));
                return false;
            }
            var cfg = KarateshTurboMod.CONFIG;
            if (cfg == null) {
                cfg = TurboConfig.load();
                KarateshTurboMod.CONFIG = cfg;
            }
            String sub = parts[1].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "status" -> sendLocal(client, String.format(Locale.ROOT,
                    "[Turbo M3] %s | ~%.0f FPS (%.1f ms) | спайки=%d | рез=%d",
                    cfg.profile, TurboBudget.getEstimatedFps(), TurboBudget.getSmoothedFrameMs(),
                    TurboBudget.getSpikeFrames(), TurboBudget.getDroppedParticles()));
                case "preset" -> {
                    if (parts.length >= 3 && cfg.applyPreset(parts[2])) {
                        cfg.save(); sendLocal(client, "[Turbo M3] профиль: " + cfg.profile);
                    } else sendLocal(client, "[Turbo M3] пресеты: performance, pvp, balanced, quality");
                }
                case "hud" -> {
                    cfg.showHud = !cfg.showHud; cfg.save();
                    sendLocal(client, "[Turbo M3] HUD: " + (cfg.showHud ? "ВКЛ" : "ВЫКЛ"));
                }
                case "resetstats" -> { TurboBudget.resetStats(); sendLocal(client, "[Turbo M3] счётчики сброшены"); }
                default -> { if (client != null) client.execute(() -> client.setScreen(new Material3TurboScreen(client.currentScreen))); }
            }
            return false;
        });
    }

    private static void sendLocal(MinecraftClient client, String message) {
        if (client != null && client.player != null) client.player.sendMessage(Text.literal(message), false);
    }
}