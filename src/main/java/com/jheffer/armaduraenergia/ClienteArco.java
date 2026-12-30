package com.jheffer.armaduraenergia;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

// Troca a imagem do arco conforme o tempo segurando.
@EventBusSubscriber(modid = ArmaduraEnergia.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClienteArco {
    @SubscribeEvent
    public static void preparar(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ItemProperties.register(ArmaduraEnergia.ARCO.get(),
                    ResourceLocation.fromNamespaceAndPath(ArmaduraEnergia.ID, "puxando"),
                    (stack, level, quem, seed) ->
                            quem != null && quem.isUsingItem() && quem.getUseItem() == stack ? 1.0F : 0.0F);
            ItemProperties.register(ArmaduraEnergia.ARCO.get(),
                    ResourceLocation.fromNamespaceAndPath(ArmaduraEnergia.ID, "carga"),
                    (stack, level, quem, seed) -> {
                        if (quem == null || quem.getUseItem() != stack) return 0.0F;
                        int t = stack.getUseDuration(quem) - quem.getUseItemRemainingTicks();
                        return Math.min(1.0F, t / (float) AnimacaoDivina.CHEIO);
                    });
        });
    }
}
