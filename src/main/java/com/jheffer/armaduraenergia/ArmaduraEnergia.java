package com.jheffer.armaduraenergia;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

@Mod(ArmaduraEnergia.ID)
public class ArmaduraEnergia {
    public static final String ID = "armaduraenergia";

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<ArmorMaterial> MATERIAIS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ID);
    static final DeferredRegister<DataComponentType<?>> COMPONENTES = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGIA =
            COMPONENTES.register("energia", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    // Netherite: 3, 8, 6, 3. Aqui o dobro. O jogo so conta ate 30 pontos,
    // por isso existe tambem a reducao de dano em reduzirDano().
    static final Holder<ArmorMaterial> FERRO_ENERGIA = MATERIAIS.register("ferro_energia", () -> new ArmorMaterial(
            Map.of(ArmorItem.Type.HELMET, 6, ArmorItem.Type.CHESTPLATE, 16,
                    ArmorItem.Type.LEGGINGS, 12, ArmorItem.Type.BOOTS, 6, ArmorItem.Type.BODY, 22),
            25, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(Items.IRON_INGOT),
            List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(ID, "ferro_energia"))),
            6.0F, 0.2F));

    static final DeferredItem<Item> CAPACETE = peca("capacete_energia", ArmorItem.Type.HELMET);
    static final DeferredItem<Item> PEITORAL = peca("peitoral_energia", ArmorItem.Type.CHESTPLATE);
    static final DeferredItem<Item> CALCA = peca("calca_energia", ArmorItem.Type.LEGGINGS);
    static final DeferredItem<Item> BOTAS = peca("botas_energia", ArmorItem.Type.BOOTS);
    static final DeferredItem<Item> ARCO = ITEMS.register("arco_energia",
            () -> new ArcoEnergia(new Item.Properties().stacksTo(1).component(DataComponents.TOOL, ArcoEnergia.ferramenta()).fireResistant().rarity(Rarity.EPIC)));

    private static DeferredItem<Item> peca(String nome, ArmorItem.Type tipo) {
        return ITEMS.register(nome, () -> new PecaArmadura(FERRO_ENERGIA, tipo, new Item.Properties()
                .stacksTo(1)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false).fireResistant().rarity(Rarity.EPIC)));
    }

    public ArmaduraEnergia(IEventBus bus) {
        MATERIAIS.register(bus);
        COMPONENTES.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::abaCriativa);
        NeoForge.EVENT_BUS.addListener(this::reduzirDano);
        NeoForge.EVENT_BUS.addListener(PoderesDivinos::aoAtualizar);
        NeoForge.EVENT_BUS.addListener(PoderesDivinos::aoSair);
        NeoForge.EVENT_BUS.addListener(AnimacaoDivina::mover);
    }

    private void abaCriativa(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(CAPACETE.get());
            e.accept(PEITORAL.get());
            e.accept(CALCA.get());
            e.accept(BOTAS.get());
            e.accept(ARCO.get());
        }
    }

    // Cada peca tira 12,5% do dano; o conjunto completo tira metade.
    private void reduzirDano(LivingIncomingDamageEvent e) {
        if (e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        int pecas = 0;
        for (ItemStack s : e.getEntity().getArmorSlots()) {
            if (s.getItem() instanceof PecaArmadura) pecas++;
        }
        if (pecas > 0) e.setAmount(e.getAmount() * (1.0F - 0.125F * pecas));
    }
}
