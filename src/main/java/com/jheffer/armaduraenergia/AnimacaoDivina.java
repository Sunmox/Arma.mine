package com.jheffer.armaduraenergia;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

// Particulas e sons enquanto o Arco Divino junta energia.
public class AnimacaoDivina {
    static final int CHEIO = 40; // 2 segundos

    static void carregando(ServerLevel level, Player player, int t) {
        Vec3 olhar = player.getLookAngle();
        Vec3 direita = lateral(olhar);
        Vec3 baixo = olhar.cross(direita).normalize();
        Vec3 foco = player.getEyePosition().add(olhar.scale(1.5))
                .add(direita.scale(0.9)).add(baixo.scale(0.75));

        // A flecha de luz se forma, da cauda ate a ponta.
        if (t % 2 == 0) {
            Vec3 cauda = player.getEyePosition().add(olhar.scale(0.9))
                    .add(direita.scale(0.65)).add(baixo.scale(0.55));
            flecha(level, cauda, olhar, Math.min(1.0, t / (double) CHEIO));
        }

        // Luz sendo sugada para o arco.
        for (int i = 0; i < 1; i++) {
            Vec3 dir = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(),
                    level.random.nextGaussian()).normalize();
            Vec3 de = foco.add(dir.scale(0.45));
            voar(level, ParticleTypes.END_ROD, de, dir.scale(-1), 0.04);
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
                        player.getY() + (t % 20) * 0.045, player.getZ() + Math.sin(ang) * 0.9);
            }
        }

        // Carga cheia: asas de luz e aureola.
        if (t >= CHEIO && t % 4 == 0) {
            asas(level, player);
            for (int i = 0; i < 12; i++) {
                double ang = i * Math.PI / 6 + t * 0.05;
                ponto(level, ParticleTypes.END_ROD, player.getX() + Math.cos(ang) * 0.45,
                        player.getY() + player.getBbHeight() + 0.9, player.getZ() + Math.sin(ang) * 0.45);
            }
        }

        if (t == 1) som(level, player, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
        if (t < CHEIO && t % 8 == 0) som(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.6F + t * 0.025F);
        if (t == CHEIO) {
            som(level, player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.4F);
        }
    }

    private static final DustParticleOptions LUZ =
            new DustParticleOptions(new Vector3f(0.75F, 0.92F, 1.0F), 0.45F);

    private static Vec3 lateral(Vec3 olhar) {
        Vec3 cima = Math.abs(olhar.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        return olhar.cross(cima).normalize();
    }

    // Desenha a flecha: haste, ponta e penas. "parte" vai de 0 a 1.
    static void flecha(ServerLevel level, Vec3 cauda, Vec3 direcao, double parte) {
        double total = 1.5;
        Vec3 a = lateral(direcao);
        Vec3 b = direcao.cross(a).normalize();
        for (double d = 0; d <= total * parte; d += 0.1) {
            Vec3 p = cauda.add(direcao.scale(d));
            ponto(level, LUZ, p.x, p.y, p.z);
        }
        for (Vec3 eixo : new Vec3[]{a, a.scale(-1), b, b.scale(-1)}) {
            for (int i = 1; i <= 3; i++) {
                // penas na cauda
                Vec3 pena = cauda.add(direcao.scale(0.15 - i * 0.05)).add(eixo.scale(i * 0.05));
                ponto(level, LUZ, pena.x, pena.y, pena.z);
                // a ponta so aparece com a carga cheia
                if (parte >= 1.0) {
                    Vec3 bico = cauda.add(direcao.scale(total - i * 0.09)).add(eixo.scale(i * 0.05));
                    ponto(level, ParticleTypes.ELECTRIC_SPARK, bico.x, bico.y, bico.z);
                }
            }
        }
    }

    // Flechas voando depois do disparo (so visual).
    private record Voo(ServerLevel level, Vec3 pos, Vec3 direcao, double resta) {}
    private static final List<Voo> VOOS = new ArrayList<>();

    static void lancar(ServerLevel level, Vec3 de, Vec3 direcao, double distancia) {
        if (distancia <= 0) return;
        VOOS.add(new Voo(level, de, direcao, Math.min(distancia, 64.0)));
    }

    static void mover(ServerTickEvent.Post e) {
        List<Voo> agora = new ArrayList<>(VOOS);
        VOOS.clear();
        for (Voo v : agora) {
            flecha(v.level(), v.pos(), v.direcao(), 1.0);
            double passo = 3.0;
            if (v.resta() > passo) {
                VOOS.add(new Voo(v.level(), v.pos().add(v.direcao().scale(passo)), v.direcao(), v.resta() - passo));
            }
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
        for (double d = 8.0; d < Math.min(alcance, 48.0); d += 0.5) {
            double ang = d * 1.4;
            Vec3 p = inicio.add(olhar.scale(d))
                    .add(a.scale(Math.cos(ang) * 0.6)).add(b.scale(Math.sin(ang) * 0.6));
            ponto(level, ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z);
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
