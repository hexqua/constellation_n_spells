package jp.aquafactory.constellationandspells.client;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import jp.aquafactory.constellationandspells.spell.taurusshell.TaurusShellState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = ConstellationnSpells.MODID, value = Dist.CLIENT)
public final class TaurusShellHud {
    private static final int SLOT_COUNT = 10;
    private static final ResourceLocation CONTAINER = texture("container");
    private static final ResourceLocation FULL = texture("full");
    private static final ResourceLocation HALF = texture("half");

    private TaurusShellHud() {}

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.ARMOR_LEVEL,
                ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "taurus_shell"), TaurusShellHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker tick) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.options.hideGui || player == null || minecraft.getCameraEntity() != player || minecraft.gameMode == null
                || !minecraft.gameMode.canHurtPlayer() || !player.hasEffect(EffectRegistry.TAURUS_SHELL)) {
            return;
        }
        var state = player.getExistingDataOrNull(TaurusShellState.TYPE);
        if (state == null) {
            return;
        }

        int filledHalves = Mth.clamp(Mth.ceil(state.remaining() / state.maximum() * (2 * SLOT_COUNT)), 0, 2 * SLOT_COUNT);
        int left = graphics.guiWidth() / 2 - 91;
        // 体力の段数や防具欄に合わせて、バニラと同じ左側の高さを使う。
        int top = graphics.guiHeight() - minecraft.gui.leftHeight;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            int x = left + slot * 8;
            drawIcon(graphics, CONTAINER, x, top);
            int halvesInSlot = filledHalves - slot * 2;
            if (halvesInSlot > 0) {
                drawIcon(graphics, halvesInSlot >= 2 ? FULL : HALF, x, top);
            }
        }
        minecraft.gui.leftHeight += 10;
    }

    private static void drawIcon(GuiGraphics graphics, ResourceLocation texture, int x, int y) {
        graphics.blit(texture, x, y, 0, 0, 9, 9, 9, 9);
    }

    private static ResourceLocation texture(String variant) {
        return ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID,
                "textures/gui/taurus_shell_durability_" + variant + ".png");
    }
}
