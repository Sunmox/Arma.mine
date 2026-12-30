package com.jheffer.armaduraenergia;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

// Particulas e sons enquanto o Arco Divino junta energia.
public class AnimacaoDivina {
    static final int CHEIO = 40; // 2 segundos

    static void carregando(ServerLevel level, Player player, int t) {
        Vec3 olhar = player.getLookAngle();
        Vec3 foco = player.getEyePosition().add(olhar.scale(1.6)).add(0, -0.35, 0);

        // Luz sendo sugada para o arco.
        for (int i = 0; i < (t < CHEIO ? 3 : 2); i++) {
            Vec3 dir = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(),
                    level.random.nextGaussian()).normalize();
            Vec3 de = foco.add(dir.scale(1.4));
            voar(level, ParticleTypes.END_ROD, de, dir.scale(-1), 0.11);
        }

        // Circulo sagrado girando no chao.
        if (t >= 12 && t % 2 == 0) {
            double raio = Math.min(2.2, 0.8 + (t - 12) * 0.05);
            for (int i = 0; i < 8; i++) {
                double ang = t * 0.12 + i * Math.PI / 4;
                ponto(level, ParticleTypes.END_ROD, player.getX() + Math.cos(ang) * raio,
                        player.getY() + 0.1, player.getZ() + Math.sin(ang) * raio);
            }
        }

        // Espirais subindo em volta do corpo.
        if (t >= 24) {
            for (int i = 0; i < 2; i++) {
                double ang = t * 0.45 + i * Math.PI;
                ponto(level, ParticleTypes.ELECTRIC_SPARK, player.getX() + Math.cos(ang) * 0.9,
                        player.getY() + (t % 20) * 0.11, player.getZ() + Math.sin(ang) * 0.9);
            }
        }

        // Carga cheia: asas de luz e aureola.
        if (t >= CHEIO && t % 4 == 0) {
            asas(level, player);
            for (int i = 0; i < 12; i++) {
                double ang = i * Math.PI / 6 + t * 0.05;
                ponto(level, ParticleTypes.END_ROD, player.getX() + Math.cos(ang) * 0.45,
                        player.getY() + player.getBbHeight() + 0.55, player.getZ() + Math.sin(ang) * 0.45);
            }
        }

        if (t == 1) som(level, player, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
        if (t < CHEIO && t % 8 == 0) som(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.6F + t * 0.025F);
        if (t == CHEIO) {
            som(level, player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.4F);
            level.sendParticles(ParticleTypes.FLASH, foco.x, foco.y, foco.z, 1, 0, 0, 0, 0);
        }
    }

    private static void asas(ServerLevel level, Player player) {
        double giro = Math.toRadians(player.yBodyRot);
        Vec3 frente = new Vec3(-Math.sin(giro), 0, Math.cos(giro));
        Vec3 lado = new Vec3(-frente.z, 0, frente.x);
        Vec3 costas = player.position().add(0, 1.25, 0).subtract(frente.scale(0.45));
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 1; i <= 7; i++) {
                double fora = i * 0.27;
                double alto = Math.sin(i * 0.42) * 0.9;
                for (int pena = 0; pena < 3; pena++) {
                    Vec3 v = costas.add(lado.scale(s * fora))
                            .add(0, alto - pena * (0.18 + i * 0.03), 0)
                            .subtract(frente.scale(i * 0.05));
                    ponto(level, ParticleTypes.END_ROD, v.x, v.y, v.z);
                }
            }
        }
    }

    // Efeito extra no disparo carregado (so visual, o dano e igual).
    static void disparoCarregado(ServerLevel level, Player player) {
        Vec3 olhar = player.getLookAngle();
        Vec3 cima = Math.abs(olhar.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 a = olhar.cross(cima).normalize();
        Vec3 b = olhar.cross(a).normalize();
        Vec3 inicio = player.getEyePosition();
        double alcance = player.pick(ArcoEnergia.ALCANCE, 1.0F, false).getLocation().distanceTo(inicio);
        for (double d = 2.0; d < Math.min(alcance, 48.0); d += 0.5) {
            double ang = d * 1.4;
            Vec3 p = inicio.add(olhar.scale(d))
                    .add(a.scale(Math.cos(ang) * 0.6)).add(b.scale(Math.sin(ang) * 0.6));
            ponto(level, ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z);
        }
        for (double d = 3.0; d <= 9.0; d += 3.0) {
            for (int i = 0; i < 16; i++) {
                double ang = i * Math.PI / 8;
                Vec3 v = a.scale(Math.cos(ang)).add(b.scale(Math.sin(ang)));
                voar(level, ParticleTypes.END_ROD, inicio.add(olhar.scale(d)), v, 0.12);
            }
        }
        som(level, player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7F, 1.7F);
    }

    private static void ponto(ServerLevel level, ParticleOptions tipo, double x, double y, double z) {
        level.sendParticles(tipo, x, y, z, 1, 0, 0, 0, 0);
    }

    private static void voar(ServerLevel level, ParticleOptions tipo, Vec3 de, Vec3 direcao, double forca) {
        level.sendParticles(tipo, de.x, de.y, de.z, 0, direcao.x, direcao.y, direcao.z, forca);
    }

    private static void som(ServerLevel level, Player player, SoundEvent s, float volume, float tom) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), s, SoundSource.PLAYERS, volume, tom);
    }
}
