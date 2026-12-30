package com.jheffer.armaduraenergia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

// Poderes do conjunto completo: voar, nao sentir fome e regenerar devagar.
public class PoderesDivinos {
    private static final ResourceLocation VOO =
            ResourceLocation.fromNamespaceAndPath(ArmaduraEnergia.ID, "voo_divino");

    private static final String LUZ = "armaduraenergia_luz";

    // A armadura ilumina: um bloco de luz invisivel acompanha o jogador.
    private static void iluminar(Player player, boolean ligada) {
        CompoundTag dados = player.getPersistentData();
        BlockPos nova = player.blockPosition().above();
        String dimensao = player.level().dimension().location().toString();

        if (dados.contains(LUZ)) {
            BlockPos velha = BlockPos.of(dados.getLong(LUZ));
            boolean mesma = dimensao.equals(dados.getString(LUZ + "_dim"));
            if (ligada && mesma && velha.equals(nova)
                    && player.level().getBlockState(velha).is(Blocks.LIGHT)) return;
            apagar(player);
        }
        if (ligada && player.level().isLoaded(nova) && player.level().getBlockState(nova).isAir()) {
            player.level().setBlock(nova, Blocks.LIGHT.defaultBlockState(), 3);
            dados.putLong(LUZ, nova.asLong());
            dados.putString(LUZ + "_dim", dimensao);
        }
    }

    private static void apagar(Player player) {
        CompoundTag dados = player.getPersistentData();
        if (!dados.contains(LUZ) || player.getServer() == null) return;
        ResourceKey<Level> chave = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.parse(dados.getString(LUZ + "_dim")));
        ServerLevel level = player.getServer().getLevel(chave);
        BlockPos pos = BlockPos.of(dados.getLong(LUZ));
        if (level != null && level.getBlockState(pos).is(Blocks.LIGHT)) level.removeBlock(pos, false);
        dados.remove(LUZ);
        dados.remove(LUZ + "_dim");
    }

    static void aoSair(PlayerEvent.PlayerLoggedOutEvent e) {
        apagar(e.getEntity());
    }

    static void aoAtualizar(PlayerTickEvent.Post e) {
        Player player = e.getEntity();
        if (player.level().isClientSide) return;

        int pecas = 0;
        for (ItemStack s : player.getArmorSlots()) {
            if (s.getItem() instanceof PecaArmadura) pecas++;
        }
        boolean completo = pecas == 4;
        iluminar(player, pecas > 0 && player.isAlive() && !player.isSpectator());

        AttributeInstance voo = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (voo != null) {
            if (completo && !voo.hasModifier(VOO)) {
                voo.addTransientModifier(new AttributeModifier(VOO, 1.0, AttributeModifier.Operation.ADD_VALUE));
            } else if (!completo && voo.hasModifier(VOO)) {
                voo.removeModifier(VOO);
            }
        }
        if (!completo) return;

        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0F);
        // Meio coracao a cada 3 segundos.
        if (player.tickCount % 60 == 0 && player.isAlive() && player.getHealth() < player.getMaxHealth()) {
            player.heal(1.0F);
        }
    }
}
