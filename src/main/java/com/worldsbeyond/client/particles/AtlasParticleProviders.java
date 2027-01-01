package com.worldsbeyond.client.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Sprite-backed particle implementations for the three Atlas effects. */
public final class AtlasParticleProviders {
    private AtlasParticleProviders() {}

    public static final class Dust extends TextureSheetParticle {
        private final SpriteSet sprites;

        private Dust(ClientLevel level, double x, double y, double z,
                     double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
            this.setSpriteFromAge(sprites);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.gravity = -0.015F;
            this.friction = 0.96F;
            this.quadSize = 0.045F + this.random.nextFloat() * 0.045F;
            this.lifetime = 26 + this.random.nextInt(19);
            this.rCol = 1.0F;
            this.gCol = 0.76F + this.random.nextFloat() * 0.16F;
            this.bCol = 0.34F + this.random.nextFloat() * 0.12F;
            this.hasPhysics = false;
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
            float life = this.age / (float) this.lifetime;
            this.alpha = life < 0.68F ? 0.9F : Math.max(0.0F, (1.0F - life) / 0.32F * 0.9F);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                           double x, double y, double z,
                                           double xd, double yd, double zd) {
                return new Dust(level, x, y, z, xd, yd, zd, sprites);
            }
        }
    }

    public static final class Page extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float spin;

        private Page(ClientLevel level, double x, double y, double z,
                     double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
            this.setSpriteFromAge(sprites);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.gravity = 0.035F;
            this.friction = 0.91F;
            this.quadSize = 0.075F + this.random.nextFloat() * 0.045F;
            this.lifetime = 24 + this.random.nextInt(15);
            this.rCol = 0.94F;
            this.gCol = 0.86F;
            this.bCol = 0.68F;
            this.spin = (this.random.nextBoolean() ? 1.0F : -1.0F)
                * (0.055F + this.random.nextFloat() * 0.075F);
            this.roll = this.random.nextFloat() * (float) (Math.PI * 2.0D);
            this.oRoll = this.roll;
            this.hasPhysics = false;
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
            this.roll += this.spin;
            float life = this.age / (float) this.lifetime;
            this.alpha = life < 0.72F ? 0.92F : Math.max(0.0F, (1.0F - life) / 0.28F * 0.92F);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                           double x, double y, double z,
                                           double xd, double yd, double zd) {
                return new Page(level, x, y, z, xd, yd, zd, sprites);
            }
        }
    }

    public static final class Sparkle extends TextureSheetParticle {
        private final SpriteSet sprites;

        private Sparkle(ClientLevel level, double x, double y, double z,
                        double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
            this.setSpriteFromAge(sprites);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.gravity = -0.006F;
            this.friction = 0.86F;
            this.quadSize = 0.055F + this.random.nextFloat() * 0.055F;
            this.lifetime = 12 + this.random.nextInt(9);
            this.rCol = 1.0F;
            this.gCol = 0.82F + this.random.nextFloat() * 0.14F;
            this.bCol = 0.42F;
            this.hasPhysics = false;
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
            float life = this.age / (float) this.lifetime;
            this.alpha = life < 0.35F ? Math.min(1.0F, life * 2.8F)
                : Math.max(0.0F, (1.0F - life) / 0.65F);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                           double x, double y, double z,
                                           double xd, double yd, double zd) {
                return new Sparkle(level, x, y, z, xd, yd, zd, sprites);
            }
        }
    }
}
