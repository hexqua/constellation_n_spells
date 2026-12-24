package jp.aquafactory.constellationandspells.client;

import com.mojang.blaze3d.vertex.PoseStack;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.EntityRegistry;
import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerClaw;
import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerMotionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid = ConstellationnSpells.MODID, value = Dist.CLIENT)
public final class CancerPincerClient {
    private static LocalPlayer frozen;
    private static Vec3 velocity;
    private static float fallDistance;

    private CancerPincerClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> CancerPincerMotionPayload.setClientHandler(CancerPincerClient::receive));
    }

    private static void receive(CancerPincerMotionPayload.Action action) {
        var player = Minecraft.getInstance().player;
        if (action == CancerPincerMotionPayload.Action.START && player != null && player.isAlive()) {
            frozen = player;
            velocity = player.getDeltaMovement();
            fallDistance = player.fallDistance;
            travel(player);
        } else {
            if (action == CancerPincerMotionPayload.Action.RESTORE && player != null && player == frozen) {
                player.setDeltaMovement(velocity);
                player.fallDistance = fallDistance;
            }
            frozen = null;
        }
    }

    public static boolean travel(Player player) {
        if (player != frozen || !player.isAlive()) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        return true;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        frozen = null;
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.CANCER_PINCER.get(), ClawRenderer::new);
    }

    private static final class ClawRenderer extends GeoEntityRenderer<CancerPincerClaw> {
        private ClawRenderer(EntityRendererProvider.Context context) {
            super(context, new ClawModel());
            withScale(3.5f);
        }

        @Override
        protected void applyRotations(CancerPincerClaw claw, PoseStack poseStack, float ageInTicks,
                                      float rotationYaw, float partialTick, float nativeScale) {
            // GeckoLib は非生物の胴体角を常に 0 とするので、鋏自身の向きを使う。
            super.applyRotations(claw, poseStack, ageInTicks, claw.getYRot(), partialTick, nativeScale);
        }
    }

    private static final class ClawModel extends GeoModel<CancerPincerClaw> {
        private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
                ConstellationnSpells.MODID, "geo/cancer_pincer_claw.geo.json");
        private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
                ConstellationnSpells.MODID, "textures/geo/cancer_pincer_claw.png");
        private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(
                ConstellationnSpells.MODID, "animations/cancer_pincer_claw.animation.json");

        @Override
        public ResourceLocation getModelResource(CancerPincerClaw claw) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(CancerPincerClaw claw) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(CancerPincerClaw claw) {
            return ANIMATION;
        }
    }
}
