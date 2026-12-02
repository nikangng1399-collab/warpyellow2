package com.example.warpyellow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** All the particle choreography. Runs on the client so it can be staggered tick by tick. */
public final class WarpAnimation {
    private static final int DURATION = 40;     // ticks
    private static final int TRAIL_TICKS = 6;   // how fast the lightning bolt "shoots" along the path
    private static final Random RNG = new Random();

    // yellow -> orange glowing dust
    private static final ParticleOptions GOLD = new DustColorTransitionOptions(0xFFE600, 0xFF9A00, 1.6f);
    private static final ParticleOptions PALE = new DustColorTransitionOptions(0xFFFFB0, 0xFFD400, 1.1f);

    private static final List<Anim> ACTIVE = new ArrayList<>();

    private static final class Anim {
        final Vec3 from, to; final boolean self; int age = 0;
        Anim(Vec3 from, Vec3 to, boolean self) { this.from = from; this.to = to; this.self = self; }
    }

    private WarpAnimation() {}

    public static void start(Vec3 from, Vec3 to, boolean self) {
        ACTIVE.add(new Anim(from, to, self));
    }

    public static void tick(Minecraft mc) {
        ClientLevel w = mc.level;
        if (w == null) { ACTIVE.clear(); return; }
        Iterator<Anim> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Anim a = it.next();
            step(mc, w, a);
            if (++a.age >= DURATION) it.remove();
        }
    }

    private static void step(Minecraft mc, ClientLevel w, Anim a) {
        // 1) Huge sphere explosions at both ends on the first tick
        if (a.age == 0) {
            burst(w, a.from.add(0, 1, 0), 180, 0.7);
            burst(w, a.to.add(0, 1, 0), 260, 0.9);
        }

        // 2) Lightning bolt shooting from origin to destination
        Vec3 s = a.from.add(0, 1, 0), e = a.to.add(0, 1, 0);
        int points = Math.max(2, (int) (s.distanceTo(e) / 0.5));
        int lo = a.age * points / TRAIL_TICKS;
        int hi = Math.min(points, (a.age + 1) * points / TRAIL_TICKS);
        for (int i = lo; i < hi && a.age < TRAIL_TICKS; i++) {
            double f = i / (double) points;
            Vec3 p = s.lerp(e, f).add(jitter(0.15), jitter(0.15), jitter(0.15));
            w.addParticle(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, jitter(0.1), jitter(0.1), jitter(0.1));
            w.addParticle(GOLD, p.x, p.y, p.z, 0, 0.01, 0);
            if (i % 3 == 0) w.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, jitter(0.03), 0.03, jitter(0.03));
        }

        // 3) Expanding shock-rings at both ends
        if (a.age <= 22) {
            double radius = 0.4 + a.age * 0.28;
            ring(w, a.from, radius, a.age);
            ring(w, a.to, radius, a.age);
        }

        // 4) Rising golden pillar at the arrival point
        if (a.age < 30) {
            for (int k = 0; k < 5; k++) {
                double ang = RNG.nextDouble() * Math.PI * 2, r = 0.2 + RNG.nextDouble() * 0.6;
                w.addParticle(GOLD, a.to.x + Math.cos(ang) * r, a.to.y + RNG.nextDouble() * 0.3,
                        a.to.z + Math.sin(ang) * r, 0, 0.18 + RNG.nextDouble() * 0.12, 0);
            }
            if (a.age % 2 == 0) {
                w.addParticle(ParticleTypes.FIREWORK, a.to.x, a.to.y + 0.2, a.to.z,
                        jitter(0.05), 0.25, jitter(0.05));
            }
        }

        // 5) Double helix spiralling around the warper
        Vec3 c = (a.self && mc.player != null) ? mc.player.position() : a.to;
        double yBase = (a.age % 20) * 0.1;
        for (int strand = 0; strand < 2; strand++) {
            double ang = a.age * 0.6 + strand * Math.PI;
            double r = 1.2 - a.age * 0.015;
            w.addParticle(ParticleTypes.END_ROD, c.x + Math.cos(ang) * r, c.y + yBase, c.z + Math.sin(ang) * r, 0, 0.04, 0);
            w.addParticle(PALE, c.x + Math.cos(ang) * r, c.y + yBase + 0.9, c.z + Math.sin(ang) * r, 0, 0.02, 0);
        }

        // 6) Yellow aura: the whole area around you glows & sparkles
        int auraCount = a.age < 25 ? 14 : 6;
        for (int k = 0; k < auraCount; k++) {
            double ang = RNG.nextDouble() * Math.PI * 2;
            double r = 0.5 + RNG.nextDouble() * 3.5;
            double y = RNG.nextDouble() * 3.0;
            double px = c.x + Math.cos(ang) * r, py = c.y + y, pz = c.z + Math.sin(ang) * r;
            w.addParticle(GOLD, px, py, pz, 0, 0.03 + RNG.nextDouble() * 0.05, 0);
            if (k % 3 == 0) w.addParticle(ParticleTypes.GLOW, px, py, pz, 0, 0.02, 0);
            if (k % 4 == 0) w.addParticle(ParticleTypes.WAX_ON, px, py, pz, 0, 0, 0);
        }

        // 7) Strobing mini-bursts of light around the warper
        if (a.age > 2 && a.age < 28 && a.age % 5 == 0) {
            Vec3 at = c.add(jitter(2.5), 0.5 + RNG.nextDouble() * 2, jitter(2.5));
            for (int k = 0; k < 14; k++) {
                w.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, jitter(0.25), jitter(0.25), jitter(0.25));
            }
            w.addParticle(ParticleTypes.FIREWORK, at.x, at.y, at.z, jitter(0.2), jitter(0.2), jitter(0.2));
        }
    }

    private static void burst(ClientLevel w, Vec3 at, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double x = RNG.nextGaussian(), y = RNG.nextGaussian(), z = RNG.nextGaussian();
            double len = Math.sqrt(x * x + y * y + z * z);
            if (len < 1.0E-4) continue;
            x /= len; y /= len; z /= len;
            double sp = speed * (0.4 + RNG.nextDouble() * 0.6);
            w.addParticle(i % 2 == 0 ? GOLD : PALE, at.x, at.y, at.z, x * sp, y * sp, z * sp);
            if (i % 4 == 0) w.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, x * sp, y * sp, z * sp);
            if (i % 3 == 0) w.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, x * sp * 0.5, y * sp * 0.5, z * sp * 0.5);
        }
    }

    private static void ring(ClientLevel w, Vec3 center, double radius, int age) {
        int n = 36;
        double y = center.y + 0.1 + age * 0.03;
        for (int i = 0; i < n; i++) {
            double ang = i * (Math.PI * 2 / n) + age * 0.1;
            double cx = Math.cos(ang), cz = Math.sin(ang);
            w.addParticle(ParticleTypes.END_ROD, center.x + cx * radius, y, center.z + cz * radius, cx * 0.02, 0.03, cz * 0.02);
            if (i % 2 == 0) w.addParticle(GOLD, center.x + cx * radius, y, center.z + cz * radius, cx * 0.03, 0.05, cz * 0.03);
        }
    }

    private static double jitter(double amount) { return (RNG.nextDouble() - 0.5) * 2 * amount; }
}
