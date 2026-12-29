package com.jheffer.armaduraenergia;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public class PecaArmadura extends ArmorItem {
    public PecaArmadura(Holder<ArmorMaterial> material, Type tipo, Properties props) {
        super(material, tipo, props);
    }

    // Coloca os encantamentos de protecao assim que a peca esta no inventario.
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) return;
        encantar(stack, level, Enchantments.PROTECTION, 4);
        encantar(stack, level, Enchantments.FIRE_PROTECTION, 4);
        encantar(stack, level, Enchantments.BLAST_PROTECTION, 4);
        encantar(stack, level, Enchantments.PROJECTILE_PROTECTION, 4);
        if (getType() == Type.BOOTS) encantar(stack, level, Enchantments.FEATHER_FALLING, 4);
    }

    private static void encantar(ItemStack stack, Level level, ResourceKey<Enchantment> chave, int nivel) {
        Holder<Enchantment> enc = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(chave);
        if (stack.getTagEnchantments().getLevel(enc) < nivel) stack.enchant(enc, nivel);
    }
}
