package com.Blasphemeows.systems;

import com.Blasphemeows.combat.Projectile;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Menggambar sprite untuk proyektil yang punya gambar (saat ini: Shuriken).
 * Proyektil lain, atau bila file aset tidak ada, tetap digambar sebagai bentuk ShapeRenderer di GameScreen.
 */
public final class ProjectileSprites {
    // Ukuran potongan bintang di sheet (19x19) dan jarak ujung bilah terjauh dari tengah (9.85 px).
    // Gambar diskalakan supaya ujung bilah = tepi hitbox: lingkaran ujung bilah pas di dalam hitbox,
    // jadi saat berputar ke sudut mana pun ujungnya tidak pernah keluar dari kotak hitbox.
    private static final float SHURIKEN_REGION_SIZE = 19f;
    private static final float SHURIKEN_TIP_RADIUS = 9.85f;
    private static final float SHURIKEN_SPIN_DEG_PER_SEC = 900f;

    private ProjectileSprites() { }

    private static TextureRegion regionFor(Projectile p) {
        if (p.getType() == Projectile.Type.SHURIKEN) {
            return AssetManager.getInstance().getRegion("Shuriken");
        }
        return null;
    }

    /** True jika proyektil ini digambar dengan sprite (GameScreen tidak perlu menggambar bentuk placeholder). */
    public static boolean hasSprite(Projectile p) {
        if (p.getType() == Projectile.Type.MOLTEN_SLAG) {
            return AssetManager.getInstance().getFrames("slag_proj") != null;
        }
        if (p.getType() == Projectile.Type.SHOCKWAVE) {
            return AssetManager.getInstance().getFrames("vfx_wave") != null;
        }
        if (p.getType() == Projectile.Type.FROST_ORB) {
            return AssetManager.getInstance().getFrames("vfx_frostorb") != null;
        }
        if (p.getType() == Projectile.Type.IRON_CHUNK) {
            return AssetManager.getInstance().getFrames("anvil_chunk") != null;
        }
        if (p.getType() == Projectile.Type.FIREBALL && p.isHostile()) {
            return AssetManager.getInstance().getFrames("wiz_orb") != null;
        }
        return regionFor(p) != null;
    }

    /** Gelombang api: 4 frame loop, digambar menempel tanah, dibalik saat bergerak ke kiri. */
    private static void drawShockwave(SpriteBatch batch, Projectile p) {
        TextureRegion[] frames = AssetManager.getInstance().getFrames("vfx_wave");
        if (frames == null) return;
        TextureRegion frame = frames[(int) (p.getAge() / 0.08f) % frames.length];
        float w = frame.getRegionWidth() * 0.6f;
        float h = frame.getRegionHeight() * 0.6f;
        boolean right = p.getVelocityX() >= 0f;
        // api condong ke belakang: geser sedikit ke belakang supaya ujung depan api = ujung depan hitbox
        float cx = p.getX() + p.getWidth() / 2f + (right ? -8f : 8f);
        float bottom = p.getY() - 2f;
        batch.draw(frame, cx - w / 2f, bottom, w / 2f, 0f, w, h, right ? 1f : -1f, 1f, 0f);
    }

    /** Panggil di antara batch.begin() dan batch.end() dengan proyeksi kamera WORLD. */
    /** Bola lava Slag Hurler: diputar mengikuti arah terbang. Pusat bola di sel = (100, 30). */
    private static void drawMoltenSlag(SpriteBatch batch, Projectile p) {
        TextureRegion[] frames = AssetManager.getInstance().getFrames("slag_proj");
        if (frames == null) return;
        TextureRegion f = frames[(int) (p.getAge() / 0.07f) % frames.length];
        float scale = 0.9f;
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        float ox = 100f * scale;
        float oy = (f.getRegionHeight() - 30f) * scale;
        float cx = p.getX() + p.getWidth() / 2f;
        float cy = p.getY() + p.getHeight() / 2f;
        float angle = (float) Math.toDegrees(Math.atan2(p.getVelocityY(), p.getVelocityX()));
        batch.draw(f, cx - ox, cy - oy, ox, oy, w, h, 1f, 1f, angle);
    }

    /** Bola es Rootwarden: bola + jejak serpihan es, diputar mengikuti arah terbang. Pusat bola di sel = (72, 36). */
    private static void drawFrostOrb(SpriteBatch batch, Projectile p) {
        TextureRegion[] frames = AssetManager.getInstance().getFrames("vfx_frostorb");
        if (frames == null) return;
        TextureRegion f = frames[(int) (p.getAge() / 0.07f) % frames.length];
        float scale = 0.5f;
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        float ox = 72f * scale;
        float oy = (f.getRegionHeight() - 36f) * scale;
        float cx = p.getX() + p.getWidth() / 2f;
        float cy = p.getY() + p.getHeight() / 2f;
        float angle = (float) Math.toDegrees(Math.atan2(p.getVelocityY(), p.getVelocityX()));
        batch.draw(f, cx - ox, cy - oy, ox, oy, w, h, 1f, 1f, angle);
    }

    /** Orb energi Nature Wizard: diputar mengikuti arah terbang. Pusat bola di sel = (40, 33). */
    private static void drawWizardOrb(SpriteBatch batch, Projectile p) {
        TextureRegion[] frames = AssetManager.getInstance().getFrames("wiz_orb");
        if (frames == null) return;
        TextureRegion f = frames[(int) (p.getAge() / 0.07f) % frames.length];
        float scale = 0.7f;
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        float ox = 40f * scale;
        float oy = (f.getRegionHeight() - 33f) * scale;
        float cx = p.getX() + p.getWidth() / 2f;
        float cy = p.getY() + p.getHeight() / 2f;
        float angle = (float) Math.toDegrees(Math.atan2(p.getVelocityY(), p.getVelocityX()));
        batch.draw(f, cx - ox, cy - oy, ox, oy, w, h, 1f, 1f, angle);
    }

    /** Bongkah besi pijar Anvil Warden: diputar mengikuti arah terbang. Pusat bongkah di sel = (78, 35). */
    private static void drawIronChunk(SpriteBatch batch, Projectile p) {
        TextureRegion[] frames = AssetManager.getInstance().getFrames("anvil_chunk");
        if (frames == null) return;
        TextureRegion f = frames[(int) (p.getAge() / 0.07f) % frames.length];
        float scale = 0.45f;
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        float ox = 78f * scale;
        float oy = (f.getRegionHeight() - 35f) * scale;
        float cx = p.getX() + p.getWidth() / 2f;
        float cy = p.getY() + p.getHeight() / 2f;
        float angle = (float) Math.toDegrees(Math.atan2(p.getVelocityY(), p.getVelocityX()));
        batch.draw(f, cx - ox, cy - oy, ox, oy, w, h, 1f, 1f, angle);
    }

    public static void draw(SpriteBatch batch, Projectile p) {
        if (p.getType() == Projectile.Type.IRON_CHUNK) {
            drawIronChunk(batch, p);
            return;
        }
        if (p.getType() == Projectile.Type.FIREBALL && p.isHostile()) {
            drawWizardOrb(batch, p);
            return;
        }
        if (p.getType() == Projectile.Type.FROST_ORB) {
            drawFrostOrb(batch, p);
            return;
        }
        if (p.getType() == Projectile.Type.MOLTEN_SLAG) {
            drawMoltenSlag(batch, p);
            return;
        }
        if (p.getType() == Projectile.Type.SHOCKWAVE) {
            drawShockwave(batch, p);
            return;
        }
        TextureRegion region = regionFor(p);
        if (region == null) return;

        float size = Math.min(p.getWidth(), p.getHeight()) / 2f * SHURIKEN_REGION_SIZE / SHURIKEN_TIP_RADIUS;
        float centerX = p.getX() + p.getWidth() / 2f;
        float centerY = p.getY() + p.getHeight() / 2f;

        // Berputar searah jarum jam saat terbang ke kanan, berlawanan saat ke kiri.
        float direction = p.getVelocityX() >= 0f ? -1f : 1f;
        float angle = direction * p.getAge() * SHURIKEN_SPIN_DEG_PER_SEC;

        batch.draw(region,
                centerX - size / 2f, centerY - size / 2f,
                size / 2f, size / 2f,
                size, size,
                1f, 1f,
                angle);
    }
}
