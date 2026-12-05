package com.Blasphemeows.systems;

import com.Blasphemeows.combat.Projectile;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Menggambar sprite untuk proyektil yang punya gambar (saat ini: Shuriken).
 * Proyektil lain, atau bila file aset tidak ada, tetap digambar sebagai bentuk ShapeRenderer di GameScreen.
 */
public final class ProjectileSprites {
    private static final float SHURIKEN_DRAW_SIZE = 26f;       // hitbox 14x14, ujung bintang sedikit keluar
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
        if (p.getType() == Projectile.Type.SHOCKWAVE) {
            return AssetManager.getInstance().getFrames("vfx_wave") != null;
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
    public static void draw(SpriteBatch batch, Projectile p) {
        if (p.getType() == Projectile.Type.SHOCKWAVE) {
            drawShockwave(batch, p);
            return;
        }
        TextureRegion region = regionFor(p);
        if (region == null) return;

        float size = SHURIKEN_DRAW_SIZE;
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
