package com.jheffer.armaduraenergia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

// Brilho branco passando por cima da armadura vestida.
public class BrilhoDivino extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURA =
            ResourceLocation.fromNamespaceAndPath(ArmaduraEnergia.ID, "textures/effect/brilho.png");
    private final HumanoidModel<AbstractClientPlayer> fora;
    private final HumanoidModel<AbstractClientPlayer> dentro;

    BrilhoDivino(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> pai,
                 EntityRenderersEvent.AddLayers e) {
        super(pai);
        fora = new HumanoidModel<>(e.getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        dentro = new HumanoidModel<>(e.getEntityModels().bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int luz, AbstractClientPlayer player,
                       float a, float b, float parcial, float idade, float c, float d) {
        if (player.isInvisible()) return;
        float anda = (idade * 0.008F) % 1.0F;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(player.getItemBySlot(slot).getItem() instanceof PecaArmadura)) continue;
            HumanoidModel<AbstractClientPlayer> m = slot == EquipmentSlot.LEGS ? dentro : fora;
            getParentModel().copyPropertiesTo(m);
            m.setAllVisible(false);
            switch (slot) {
                case HEAD -> m.head.visible = true;
                case CHEST -> { m.body.visible = true; m.rightArm.visible = true; m.leftArm.visible = true; }
                case LEGS -> { m.body.visible = true; m.rightLeg.visible = true; m.leftLeg.visible = true; }
                default -> { m.rightLeg.visible = true; m.leftLeg.visible = true; }
            }
            VertexConsumer v = buffer.getBuffer(RenderType.energySwirl(TEXTURA, anda, anda));
            m.renderToBuffer(pose, v, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF808080);
        }
    }

    @EventBusSubscriber(modid = ArmaduraEnergia.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class Registro {
        @SubscribeEvent
        public static void camadas(EntityRenderersEvent.AddLayers e) {
            for (PlayerSkin.Model skin : e.getSkins()) {
                EntityRenderer<? extends Player> r = e.getSkin(skin);
                if (r instanceof PlayerRenderer p) p.addLayer(new BrilhoDivino(p, e));
            }
        }
    }
}
