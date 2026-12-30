package com.jheffer.armaduraenergia;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;

public class ArcoEnergia extends Item {
    static final int MAXIMO = 1000;
    static final int CUSTO = 100;
    static final float DANO = 10000.0F;
    static final double ALCANCE = 128.0;

    public ArcoEnergia(Properties props) {
        super(props);
    }

    static int energia(ItemStack s) {
        return s.getOrDefault(ArmaduraEnergia.ENERGIA.get(), MAXIMO);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack arco = player.getItemInHand(hand);
        boolean criativo = player.getAbilities().instabuild;
        if (!criativo && energia(arco) < CUSTO) return InteractionResultHolder.fail(arco);

        if (level instanceof ServerLevel server) {
            atirar(server, player);
            if (!criativo) arco.set(ArmaduraEnergia.ENERGIA.get(), energia(arco) - CUSTO);
        }
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(arco, level.isClientSide);
    }

    private void atirar(ServerLevel level, Player player) {
        Vec3 inicio = player.getEyePosition();
        Vec3 direcao = player.getLookAngle();
        Vec3 fim = inicio.add(direcao.scale(ALCANCE));

        HitResult bloco = level.clip(new ClipContext(inicio, fim,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (bloco.getType() != HitResult.Type.MISS) fim = bloco.getLocation();

        EntityHitResult alvo = ProjectileUtil.getEntityHitResult(level, player, inicio, fim,
                player.getBoundingBox().expandTowards(fim.subtract(inicio)).inflate(1.0),
                e -> !e.isSpectator() && e.isPickable() && e != player.getVehicle()
                        && (e instanceof LivingEntity || e instanceof PartEntity<?>),
                0.3F);
        if (alvo != null) {
            fim = alvo.getLocation();
            alvo.getEntity().hurt(level.damageSources().playerAttack(player), DANO);
        }
        if (alvo != null || bloco.getType() != HitResult.Type.MISS) {
            danoEmArea(level, player, fim);
        }

        double distancia = fim.distanceTo(inicio);
        for (double d = 1.0; d < distancia; d += 0.7) {
            Vec3 p = inicio.add(direcao.scale(d));
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y - 0.15, p.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    // Dano numa area de 3x3x3 em volta do ponto atingido.
    private static void danoEmArea(ServerLevel level, Player player, Vec3 centro) {
        AABB area = AABB.ofSize(centro, 3.0, 3.0, 3.0);
        for (Entity e : level.getEntities(player, area, x -> podeAcertar(player, x))) {
            e.hurt(level.damageSources().playerAttack(player), DANO);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, centro.x, centro.y, centro.z, 1, 0, 0, 0, 0);
    }

    // A area poupa seus animais domados e os aldeoes.
    private static boolean podeAcertar(Player player, Entity e) {
        if (e.isSpectator() || e == player.getVehicle() || e instanceof AbstractVillager) return false;
        if (e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) return false;
        return e instanceof LivingEntity || e instanceof PartEntity<?> || e instanceof EndCrystal;
    }

    // Botao de atacar: mesmo dano do disparo, tambem em area.
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level() instanceof ServerLevel server) {
            entity.hurt(server.damageSources().playerAttack(player), DANO);
            danoEmArea(server, player, entity.getBoundingBox().getCenter());
        }
        return true;
    }

    // Vale como picareta, machado, pa e enxada.
    static Tool ferramenta() {
        return new Tool(List.of(
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 30.0F),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, 30.0F),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_SHOVEL, 30.0F),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_HOE, 30.0F)), 10.0F, 0);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility acao) {
        return ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(acao)
                || ItemAbilities.DEFAULT_AXE_ACTIONS.contains(acao)
                || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(acao)
                || ItemAbilities.DEFAULT_HOE_ACTIONS.contains(acao);
    }

    // Agachado + usar num bloco: arar, descascar tronco ou fazer caminho.
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState atual = level.getBlockState(pos);
        for (ItemAbility acao : List.of(ItemAbilities.AXE_STRIP, ItemAbilities.HOE_TILL, ItemAbilities.SHOVEL_FLATTEN)) {
            BlockState novo = atual.getToolModifiedState(ctx, acao, false);
            if (novo != null) {
                level.setBlock(pos, novo, 11);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    // Recarrega sozinho: 20 de energia por segundo.
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && level.getGameTime() % 20 == 0 && energia(stack) < MAXIMO) {
            stack.set(ArmaduraEnergia.ENERGIA.get(), Math.min(MAXIMO, energia(stack) + 20));
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack antes, ItemStack depois, boolean trocouSlot) {
        return trocouSlot || antes.getItem() != depois.getItem();
    }

    @Override
    public boolean isBarVisible(ItemStack s) { return true; }

    @Override
    public int getBarWidth(ItemStack s) { return Math.round(13.0F * energia(s) / MAXIMO); }

    @Override
    public int getBarColor(ItemStack s) { return 0x33DDFF; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> linhas, TooltipFlag flag) {
        linhas.add(Component.literal("Energia: " + energia(s) + "/" + MAXIMO));
    }
}
