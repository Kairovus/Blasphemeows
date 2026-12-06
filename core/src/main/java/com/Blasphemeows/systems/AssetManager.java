package com.Blasphemeows.systems;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.HashMap;
import java.util.Map;

public class AssetManager {
    private static AssetManager instance;

    private final Map<String, TextureRegion> textureRegionMap;
    private final Map<String, Animation<TextureRegion>> animationMap;
    private final Map<String, TextureRegion[]> frameMap;
    private final Map<String, Texture> textureMap;

    private AssetManager() {
        textureRegionMap = new HashMap<>();
        animationMap = new HashMap<>();
        frameMap = new HashMap<>();
        textureMap = new HashMap<>();
    }

    public static AssetManager getInstance() {
        if (instance == null) instance = new AssetManager();
        return instance;
    }

    // ---------- Texture (Auto hapus background putih PNG & background hitam JPG) ----------

    private static final int SOLID_ALPHA = 240; // di atas ini = pixel solid, bukan tepi

    public Texture loadTexture(String filename) {
        if (textureMap.containsKey(filename)) return textureMap.get(filename);
        if (Gdx.files == null) return null;
        FileHandle handle = Gdx.files.internal(filename);
        if (handle != null && handle.exists()) {
            if (Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL) {
                try {
                    Texture texture = new Texture(handle);
                    texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                    textureMap.put(filename, texture);
                    return texture;
                } catch (Throwable t) {
                    Gdx.app.error("AssetManager", "Failed to load WebGL texture: " + filename, t);
                    return null;
                }
            }
            Pixmap raw = new Pixmap(handle);
            Pixmap clean = new Pixmap(raw.getWidth(), raw.getHeight(), Pixmap.Format.RGBA8888);
            clean.setBlending(Pixmap.Blending.None); // salin pixel apa adanya, jangan di-blend

            String lower = filename.toLowerCase();
            boolean isBlackBg = lower.endsWith(".jpg") || lower.endsWith(".jpeg");
            int w = raw.getWidth(), h = raw.getHeight();

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int pixel = raw.getPixel(x, y);
                    int r = (pixel >>> 24) & 0xff;
                    int g = (pixel >>> 16) & 0xff;
                    int b = (pixel >>> 8) & 0xff;
                    int a = pixel & 0xff;

                    if (isBlackBg) {
                        clean.drawPixel(x, y, (r < 24 && g < 24 && b < 24) ? 0 : pixel);
                        continue;
                    }

                    if (a == 0) { clean.drawPixel(x, y, 0); continue; }

                    // Alpha >= SOLID_ALPHA dianggap solid (sheet Meong alpha-nya 250-254, bukan 255)
                    if (a >= SOLID_ALPHA) {
                        // PNG lama tanpa alpha yang background-nya putih
                        if (r > 240 && g > 240 && b > 240) { clean.drawPixel(x, y, 0); continue; }
                        clean.drawPixel(x, y, pixel);
                        continue;
                    }

                    // ---- Tepi semi-transparan: hilangkan fringe putih/abu terang ----
                    if (a < 40) { clean.drawPixel(x, y, 0); continue; } // terlalu tipis, buang

                    // Efek cyan (speed line dash) jangan diwarnai ulang, biar nggak jadi gelap
                    if (b > r + 60 && g > r + 30) { clean.drawPixel(x, y, pixel); continue; }

                    // Warnai ulang pakai rata-rata warna pixel opaque di sekitarnya (radius 2)
                    int sr = 0, sg = 0, sb = 0, n = 0;
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            int nx = x + dx, ny = y + dy;
                            if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                            int p = raw.getPixel(nx, ny);
                            if ((p & 0xff) >= SOLID_ALPHA) {
                                sr += (p >>> 24) & 0xff;
                                sg += (p >>> 16) & 0xff;
                                sb += (p >>> 8) & 0xff;
                                n++;
                            }
                        }
                    }
                    if (n > 0) {
                        r = sr / n; g = sg / n; b = sb / n;
                    } else {
                        // Tepi tipis tanpa tetangga opaque (mis. gagang gada): gelapkan saja
                        r = (int) (r * 0.45f); g = (int) (g * 0.45f); b = (int) (b * 0.45f);
                    }
                    clean.drawPixel(x, y, (r << 24) | (g << 16) | (b << 8) | a);
                }
            }
            raw.dispose();

            Texture texture = new Texture(clean);
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            clean.dispose();
            textureMap.put(filename, texture);
            return texture;
        }
        return null;
    }

    private Texture loadFirstExisting(String... candidates) {
        for (String path : candidates) {
            Texture tex = loadTexture(path);
            if (tex != null) return tex;
        }
        return null;
    }

    // ---------- Region & Animation Helpers ----------

    public void registerRegion(String key, TextureRegion region) {
        if (region != null) {
            textureRegionMap.put(key, region);
        }
    }

    public void registerRegionFromSheet(String key, String filename, int tileWidth, int tileHeight, int row, int col) {
        Texture tex = loadTexture(filename);
        if (tex != null) {
            TextureRegion[][] grid = TextureRegion.split(tex, tileWidth, tileHeight);
            if (row < grid.length && col < grid[row].length) {
                textureRegionMap.put(key, grid[row][col]);
            }
        }
    }

    public void registerAnimationFromSheet(String key, String filename, int tileWidth, int tileHeight,
                                           int row, int startCol, int frameCount, float frameDuration,
                                           Animation.PlayMode playMode) {
        Texture tex = loadTexture(filename);
        if (tex != null) {
            TextureRegion[][] grid = TextureRegion.split(tex, tileWidth, tileHeight);
            if (row < grid.length) {
                TextureRegion[] frames = new TextureRegion[frameCount];
                for (int i = 0; i < frameCount; i++) {
                    frames[i] = grid[row][startCol + i];
                }
                Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
                anim.setPlayMode(playMode);
                animationMap.put(key, anim);
                frameMap.put(key, frames);
                textureRegionMap.put(key, frames[0]);
            }
        }
    }

    public void registerMultiRowAnimation(String key, String filename, int rows, int cols,
                                          int startRow, int endRow, float frameDuration, Animation.PlayMode playMode) {
        Texture tex = loadTexture(filename);
        if (tex != null) {
            int tileWidth = tex.getWidth() / cols;
            int tileHeight = tex.getHeight() / rows;
            TextureRegion[][] grid = TextureRegion.split(tex, tileWidth, tileHeight);

            int totalFrames = (endRow - startRow + 1) * cols;
            TextureRegion[] frames = new TextureRegion[totalFrames];
            int index = 0;
            for (int r = startRow; r <= endRow; r++) {
                for (int c = 0; c < cols; c++) {
                    frames[index++] = grid[r][c];
                }
            }
            Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
            anim.setPlayMode(playMode);
            animationMap.put(key, anim);
            frameMap.put(key, frames);
            textureRegionMap.put(key, frames[0]);
        }
    }

    /**
     * Daftarkan animasi dari sheet yang frame-nya TIDAK sama lebar (dipakai apa adanya, tanpa diubah).
     * rects[i] = {x, y, lebar, tinggi} dalam px sheet, dari kiri-atas.
     */
    public void registerRegionAnimation(String key, String filename, int[][] rects,
                                        float frameDuration, Animation.PlayMode playMode) {
        Texture tex = loadTexture(filename);
        if (tex != null) {
            TextureRegion[] frames = new TextureRegion[rects.length];
            for (int i = 0; i < rects.length; i++) {
                frames[i] = new TextureRegion(tex, rects[i][0], rects[i][1], rects[i][2], rects[i][3]);
            }
            Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
            anim.setPlayMode(playMode);
            animationMap.put(key, anim);
            frameMap.put(key, frames);
            textureRegionMap.put(key, frames[0]);
        }
    }

    public void registerGridRowAnimation(String key, String filename, int totalRows, int totalCols,
                                         int targetRow, int frameCount, float frameDuration,
                                         Animation.PlayMode playMode) {
        Texture tex = loadTexture(filename);
        if (tex != null) {
            int tileWidth = tex.getWidth() / totalCols;
            int tileHeight = tex.getHeight() / totalRows;
            TextureRegion[][] grid = TextureRegion.split(tex, tileWidth, tileHeight);

            if (targetRow < grid.length) {
                TextureRegion[] frames = new TextureRegion[frameCount];
                for (int c = 0; c < frameCount; c++) {
                    frames[c] = grid[targetRow][c];
                }
                Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
                anim.setPlayMode(playMode);
                animationMap.put(key, anim);
                frameMap.put(key, frames);
                textureRegionMap.put(key, frames[0]);
            }
        }
    }

    public void registerCoordAnimation(String key, String filename, int totalRows, int totalCols,
                                       int[][] coords, float frameDuration,
                                       Animation.PlayMode playMode) {
        Texture tex = loadTexture(filename);
        if (tex != null) {
            int tileWidth = tex.getWidth() / totalCols;
            int tileHeight = tex.getHeight() / totalRows;
            TextureRegion[][] grid = TextureRegion.split(tex, tileWidth, tileHeight);

            TextureRegion[] frames = new TextureRegion[coords.length];
            for (int i = 0; i < coords.length; i++) {
                int r = coords[i][0];
                int c = coords[i][1];
                frames[i] = grid[r][c];
            }

            Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
            anim.setPlayMode(playMode);
            animationMap.put(key, anim);
            frameMap.put(key, frames);
            textureRegionMap.put(key, frames[0]);
        }
    }

    private TextureRegion[] extract5FrameLompatSheet(Texture tex) {
        int w = tex.getWidth();
        int h = tex.getHeight();

        int row1Y = 0;
        int row1H = (int) (h * 0.46f);
        int topColW = w / 3;

        int row2Y = (int) (h * 0.50f);
        int row2H = (int) (h * 0.48f);

        return new TextureRegion[] {
            new TextureRegion(tex, 0,                row1Y, topColW,           row1H),
            new TextureRegion(tex, topColW,          row1Y, topColW,           row1H),
            new TextureRegion(tex, topColW * 2,      row1Y, w - (topColW * 2), row1H),
            new TextureRegion(tex, (int)(w * 0.04f), row2Y, (int)(w * 0.46f),  row2H),
            new TextureRegion(tex, (int)(w * 0.50f), row2Y, (int)(w * 0.48f),  row2H)
        };
    }

    private void registerLompatPair(String prefix, String mauPath, String lompatPath) {
        Texture texMauLompat = loadFirstExisting(mauPath);
        Texture texLompat = loadFirstExisting(lompatPath);

        if (texMauLompat != null) {
            TextureRegion[] allFrames = extract5FrameLompatSheet(texMauLompat);
            TextureRegion[] activeFrames = new TextureRegion[] {
                allFrames[1], allFrames[2], allFrames[3], allFrames[4]
            };
            Animation<TextureRegion> anim = new Animation<>(0.055f, activeFrames);
            anim.setPlayMode(Animation.PlayMode.NORMAL);
            animationMap.put(prefix + "MauLompat", anim);
            frameMap.put(prefix + "MauLompat", activeFrames);
        } else if ("Meong_".equals(prefix)) {
            Gdx.app.error("AssetManager", "File Meong_MauLompat tidak ditemukan di folder assets/Si Meong/!");
        }

        if (texLompat != null) {
            TextureRegion[] frames = extract5FrameLompatSheet(texLompat);
            Animation<TextureRegion> anim = new Animation<>(0.08f, frames);
            anim.setPlayMode(Animation.PlayMode.NORMAL);
            animationMap.put(prefix + "Lompat", anim);
            frameMap.put(prefix + "Lompat", frames);
        } else if ("Meong_".equals(prefix)) {
            Gdx.app.error("AssetManager", "File Meong_Lompat tidak ditemukan di folder assets/Si Meong/!");
        }
    }

    public void registerLompatAnimations() {
        registerLompatPair("Meong_",    "Si Meong/Meong_MauLompat.png",               "Si Meong/Meong_Lompat.png");
        registerLompatPair("Meong_GS_", "Si Meong/Greatsword/Meong_GS_MauLompat.png", "Si Meong/Greatsword/Meong_GS_Lompat.png");
        registerLompatPair("Meong_SP_", "Si Meong/Spear/Meong_SP_MauLompat.png",      "Si Meong/Spear/Meong_SP_Lompat.png");
    }

    public TextureRegion getTextureRegion(String key) { return textureRegionMap.get(key); }
    public TextureRegion getRegion(String key) { return getTextureRegion(key); }
    public Animation<TextureRegion> getAnimation(String key) { return animationMap.get(key); }
    public TextureRegion[] getFrames(String key) { return frameMap.get(key); }

    // ---------- Init semua aset ----------

    /** Memuat texture apa adanya (tanpa menghapus background) untuk sheet yang sudah transparan. */
    public Texture loadRawTexture(String filename) {
        if (textureMap.containsKey(filename)) return textureMap.get(filename);
        if (Gdx.files != null && Gdx.files.internal(filename).exists()) {
            Texture texture = new Texture(Gdx.files.internal(filename));
            textureMap.put(filename, texture);
            return texture;
        }
        return null;
    }

    /** Sprite proyektil. Shuriken diambil dari sheet 64x64 (desain 4 bilah melengkung di kiri atas). */
    public void registerProjectileSprites() {
        Texture sheet = loadRawTexture("projectiles/shuriken_sheet.png");
        if (sheet != null) {
            // Potongan (x, y, w, h). Untuk mencoba desain lain di sheet, cukup ubah empat angka ini.
            textureRegionMap.put("Shuriken", new TextureRegion(sheet, 1, 1, 19, 19)); // bintang utuh 19x19, ujung bilah 9.85 px dari tengah
        } else if (Gdx.app != null) {
            Gdx.app.error("AssetManager", "File projectiles/shuriken_sheet.png tidak ditemukan di folder assets/!");
        }
    }

    public void init() {
        // ---- PLAYER (Si Meong Custom Sheets) ----
        registerMultiRowAnimation("Meong_Idle",  "Si Meong/Meong_Idle.png",   2, 6, 0, 0, 0.12f, Animation.PlayMode.LOOP);
        registerMultiRowAnimation("Meong_Run",   "Si Meong/Meong_Run.png",    2, 6, 0, 0, 0.09f, Animation.PlayMode.LOOP);
        registerMultiRowAnimation("Meong_Dash",  "Si Meong/Meong_Dash.png",   1, 4, 0, 0, 0.055f, Animation.PlayMode.NORMAL);
        // Monk Dash (efek cyan) -> dipakai setelah Forgotten Temple clear. Ukuran sel sama dengan Idle/Dash biasa.
        // Sheet 1069x597 dipakai apa adanya; 5 frame beda lebar -> dipotong manual {x, y, w, h}.
        registerRegionAnimation("Meong_MonkDash", "Si Meong/Meong_MonkDash.png", new int[][] {
            {   0, 0, 188, 597 },
            { 188, 0, 211, 597 },
            { 399, 0, 233, 597 },
            { 632, 0, 251, 597 },
            { 883, 0, 186, 597 }
        }, 0.055f, Animation.PlayMode.NORMAL);
        // Seismic Slam: 2 baris x 4 kolom (sel 288x288). Frame dipilih manual dari SeismicSlamState.getSlamFrame().
        registerMultiRowAnimation("Meong_Slam",  "Si Meong/Meong_SeismicSlam.png", 2, 4, 0, 1, 0.08f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_Light", "Si Meong/Meong_Attack.png", 5, 5, 0, 1, 0.04f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_Heavy", "Si Meong/Meong_Attack.png", 5, 5, 2, 3, 0.06f, Animation.PlayMode.NORMAL);

        // ---- PLAYER WEAPON VARIANTS: Colossal Greatsword & Silver Spear ----
        registerMultiRowAnimation("Meong_GS_Idle",  "Si Meong/Greatsword/Meong_GS_Idle.png",   2, 6, 0, 0, 0.13f,  Animation.PlayMode.LOOP);
        registerMultiRowAnimation("Meong_GS_Run",   "Si Meong/Greatsword/Meong_GS_Run.png",    2, 6, 0, 0, 0.095f, Animation.PlayMode.LOOP);
        registerMultiRowAnimation("Meong_GS_Dash",  "Si Meong/Greatsword/Meong_GS_Dash.png",   1, 4, 0, 0, 0.055f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_GS_Light", "Si Meong/Greatsword/Meong_GS_Attack.png", 5, 5, 0, 1, 0.055f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_GS_Heavy", "Si Meong/Greatsword/Meong_GS_Attack.png", 5, 5, 2, 3, 0.075f, Animation.PlayMode.NORMAL);

        registerMultiRowAnimation("Meong_SP_Idle",  "Si Meong/Spear/Meong_SP_Idle.png",   2, 6, 0, 0, 0.12f,  Animation.PlayMode.LOOP);
        registerMultiRowAnimation("Meong_SP_Run",   "Si Meong/Spear/Meong_SP_Run.png",    2, 6, 0, 0, 0.085f, Animation.PlayMode.LOOP);
        registerMultiRowAnimation("Meong_SP_Dash",  "Si Meong/Spear/Meong_SP_Dash.png",   1, 4, 0, 0, 0.050f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_SP_Light", "Si Meong/Spear/Meong_SP_Attack.png", 5, 5, 0, 1, 0.036f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_SP_Heavy", "Si Meong/Spear/Meong_SP_Attack.png", 5, 5, 2, 3, 0.058f, Animation.PlayMode.NORMAL);

        // ---- COMBO LLL (Grid 3x6) ----
        registerGridRowAnimation("Meong_LLL_1", "Si Meong/Meong_Combo_LLL.png", 3, 6, 0, 4, 0.045f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("Meong_LLL_2", "Si Meong/Meong_Combo_LLL.png", 3, 6, 1, 4, 0.045f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("Meong_LLL_3", "Si Meong/Meong_Combo_LLL.png", 3, 6, 2, 5, 0.045f, Animation.PlayMode.NORMAL);

        // ---- COMBO HH (Grid 2x6) ----
        registerGridRowAnimation("Meong_HH_1",  "Si Meong/Meong_Combo_HH.png",  2, 6, 0, 5, 0.055f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("Meong_HH_2",  "Si Meong/Meong_Combo_HH.png",  2, 6, 1, 6, 0.055f, Animation.PlayMode.NORMAL);

        // ---- COMBO LLH Finisher (Grid 3x6, baris ke-3 / index 2) ----
        registerGridRowAnimation("Meong_LLH_3", "Si Meong/Meong_Combo_LLH.png", 3, 6, 2, 5, 0.055f, Animation.PlayMode.NORMAL);
        registerLompatAnimations();

        // ---- ENEMY: TempleMonk / Corrupted Monk (Dog Skull High-Res) ----
        // Semua sheet monk memakai SEL SERAGAM 276x208 px (badan di tengah sel, kaki di baris ke-196),
        // jadi idle / walk / attack / dash otomatis berukuran sama saat digambar.
        registerGridRowAnimation("monk_idle",   "Enemies/Monk/CorruptedMonk_Idle.png",   1, 7, 0, 7, 0.13f, Animation.PlayMode.LOOP);      // 7 frame (1x7)
        registerMultiRowAnimation("monk_walk",  "Enemies/Monk/CorruptedMonk_Walk.png",   3, 5, 0, 2, 0.07f, Animation.PlayMode.LOOP);      // 15 frame (3 baris x 5 kolom)
        registerGridRowAnimation("monk_attack", "Enemies/Monk/CorruptedMonk_Attack.png", 2, 4, 0, 4, 0.09f, Animation.PlayMode.NORMAL);    // 4 frame tusukan (baris 1)
        registerGridRowAnimation("monk_dash",   "Enemies/Monk/CorruptedMonk_Attack.png", 2, 4, 1, 3, 0.08f, Animation.PlayMode.NORMAL);    // 3 frame lunge/dash (baris 2)

        // ---- ENEMY: Shadow Ninja / Bull Ninja ----
        // Semua sheet ninja memakai SEL SERAGAM 92x76 px (badan di tengah sel, kaki di baris ke-72),
        // jadi idle / attack / roll / run otomatis berukuran sama saat digambar.
        registerMultiRowAnimation("ninja_idle",   "Enemies/Ninja/BullNinja_Idle.png",   3, 4, 0, 2, 0.10f, Animation.PlayMode.LOOP);     // 12 frame (3 baris x 4 kolom)
        registerGridRowAnimation("ninja_attack",  "Enemies/Ninja/BullNinja_Attack.png", 1, 10, 0, 10, 0.06f, Animation.PlayMode.NORMAL); // 10 frame lempar shuriken (1x10)
        registerMultiRowAnimation("ninja_roll",   "Enemies/Ninja/BullNinja_Roll.png",   4, 4, 0, 3, 0.03f, Animation.PlayMode.NORMAL);   // 16 frame guling (4x4) = 0.48 detik
        registerMultiRowAnimation("ninja_walk",   "Enemies/Ninja/BullNinja_Run.png",    2, 4, 0, 1, 0.07f, Animation.PlayMode.LOOP);     // lari: 8 frame (2 baris x 4 kolom)

        // ---- ENEMY: Diving Harpy ----
        // Sheet 3x3 (8 frame, sel kanan-bawah kosong). Kepala selalu di titik yang sama di tiap sel,
        // jadi pergantian frame tidak membuat sprite goyang.
        //  baris 0: sayap terangkat | baris 1: sayap ke tengah / turun | baris 2: miring (meluncur)
        // harpy_fly  : siklus kepak, dipakai saat melayang & naik kembali
        registerCoordAnimation("harpy_fly", "Enemies/Harpy/DivingHarpy_Fly.png", 3, 3,
            new int[][] { {0,1}, {0,2}, {1,0}, {1,1}, {1,2}, {1,1}, {1,0}, {0,2} },
            0.09f, Animation.PlayMode.LOOP);
        // harpy_dive : pose miring meluncur, dipakai saat menukik ke pemain
        registerCoordAnimation("harpy_dive", "Enemies/Harpy/DivingHarpy_Fly.png", 3, 3,
            new int[][] { {2,0}, {2,1} },
            0.07f, Animation.PlayMode.LOOP);

        // ---- BOSS: Fallen Abbot (Forgotten Temple) ----
        // Sel 384x384, badan di tengah sel, telapak kaki 24 px dari bawah sel. Baru ada idle;
        // serangan sementara memakai idle + efek dari kode (lihat GameScreen.drawAbbotSprite).
        registerMultiRowAnimation("abbot_idle", "Enemies/Abbot/FallenAbbot_Idle.png", 2, 4, 0, 1, 0.12f, Animation.PlayMode.LOOP); // 8 frame
        // Intro saat bangun (1.6 dtk): jongkok -> bangkit -> mengaum -> mengepal; berhenti di frame terakhir
        registerMultiRowAnimation("abbot_awaken", "Enemies/Abbot/FallenAbbot_Awaken.png", 1, 4, 0, 0, 0.35f, Animation.PlayMode.NORMAL);
        // Ganti fase (1.2 dtk): api membesar sampai seluruh badan terbakar
        registerMultiRowAnimation("abbot_phase", "Enemies/Abbot/FallenAbbot_PhaseShift.png", 1, 4, 0, 0, 0.27f, Animation.PlayMode.NORMAL);
        // Jalan: 8 frame loop (sel 384x384) = 4 pose langkah x 2 variasi api, jadi api berkobar 2x lebih cepat dari langkah
        registerMultiRowAnimation("abbot_walk", "Enemies/Abbot/FallenAbbot_Walk.png", 1, 8, 0, 0, 0.085f, Animation.PlayMode.LOOP);
        // Sheet serangan: frame dipilih manual di GameScreen.drawAbbotSprite berdasarkan fase hitbox.
        // Semua sel tinggi 384, badan di tengah sel, kaki di garis yang sama dengan idle.
        registerMultiRowAnimation("abbot_combo",  "Enemies/Abbot/FallenAbbot_Combo.png",  1, 8, 0, 0, 0.10f, Animation.PlayMode.NORMAL); // sel 768
        registerMultiRowAnimation("abbot_palm",   "Enemies/Abbot/FallenAbbot_Palm.png",   1, 7, 0, 0, 0.10f, Animation.PlayMode.NORMAL); // sel 1152; frame 6 = pose dorong telapak tanpa api
        // Api semburan Flame Palm (terpisah dari badan supaya bisa diputar ke arah pemain). Titik telapak = (75, 95) dari kiri-atas
        registerMultiRowAnimation("abbot_flame_beam", "Enemies/Abbot/FallenAbbot_FlameBeam.png", 1, 1, 0, 0, 1f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("abbot_charge", "Enemies/Abbot/FallenAbbot_Charge.png", 1, 6, 0, 0, 0.10f, Animation.PlayMode.NORMAL); // sel 768
        registerMultiRowAnimation("abbot_pillar", "Enemies/Abbot/FallenAbbot_Pillar.png", 1, 8, 0, 0, 0.10f, Animation.PlayMode.NORMAL); // sel 768
        // VFX Fallen Abbot (dari background hitam, sudah transparan)
        registerMultiRowAnimation("vfx_pillar", "Enemies/Abbot/FallenAbbot_FirePillar.png", 1, 8, 0, 0, 0.10f, Animation.PlayMode.NORMAL); // sel 96x336
        registerMultiRowAnimation("vfx_wave",   "Enemies/Abbot/FallenAbbot_FireWave.png",   1, 4, 0, 0, 0.08f, Animation.PlayMode.LOOP);   // sel 112x64, merayap ke kanan
        registerMultiRowAnimation("vfx_impact", "Enemies/Abbot/FallenAbbot_Impact.png",     1, 5, 0, 0, 0.09f, Animation.PlayMode.NORMAL); // sel 208x144
        // Terpukul: 0 kena, 1 terpental + debu, 2-3 berlutut, 4 menopang tanah, 5 bangkit, 6 kuda-kuda.
        // Dipakai untuk stagger (semua frame) dan kematian (0-3 lalu memudar).
        registerMultiRowAnimation("abbot_hurt",   "Enemies/Abbot/FallenAbbot_Hurt.png",   1, 7, 0, 0, 0.10f, Animation.PlayMode.NORMAL); // sel 768

        // ---- PROJECTILE: Shuriken (sheet sudah transparan, jadi dimuat tanpa penghapusan background) ----
        registerProjectileSprites();

        // ---- ENEMY: ForgeBrute (Lionhead Blacksmith) ----
        // Semua sheet Lionhead memakai SEL SERAGAM 247x172 px: tengah badan di kolom 85, kaki di baris 163.
        registerMultiRowAnimation("lion_idle",   "Enemies/Lionhead/Lionhead_Idle.png",   2, 5, 0, 1, 0.12f, Animation.PlayMode.LOOP);   // 10 frame
        registerMultiRowAnimation("lion_walk",   "Enemies/Lionhead/Lionhead_Walk.png",   2, 6, 0, 1, 0.09f, Animation.PlayMode.LOOP);   // 12 frame
        // 28 frame: 0..10 ancang-ancang, 11..27 hantam tanah + bangkit. Frame dipilih dari fase hitbox serangan.
        registerMultiRowAnimation("lion_attack", "Enemies/Lionhead/Lionhead_Attack.png", 4, 7, 0, 3, 0.06f, Animation.PlayMode.NORMAL);

        // ---- BOSS: The Anvil Warden (Ashen Foundry) ----
        // Semua sheet karakter: sel 440x360, tengah badan (kisi tungku) di kolom 200, kaki di baris 340.
        registerGridRowAnimation("anvil_idle", "Enemies/AnvilWarden/Anvil_Idle.png", 1, 6, 0, 6, 0.16f, Animation.PlayMode.LOOP_PINGPONG);
        registerGridRowAnimation("anvil_walk", "Enemies/AnvilWarden/Anvil_Walk.png", 1, 8, 0, 8, 0.2f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("anvil_strike", "Enemies/AnvilWarden/Anvil_AnvilStrike.png", 1, 6, 0, 6, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_leap", "Enemies/AnvilWarden/Anvil_LeapSlam.png", 1, 6, 0, 6, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_over", "Enemies/AnvilWarden/Anvil_Overheat.png", 1, 6, 0, 6, 0.2f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_cool", "Enemies/AnvilWarden/Anvil_Cooling.png", 1, 4, 0, 4, 0.4f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_death", "Enemies/AnvilWarden/Anvil_Death.png", 1, 6, 0, 6, 0.35f, Animation.PlayMode.NORMAL);
        // VFX Anvil Warden (titik jangkar di GameScreen)
        registerGridRowAnimation("anvil_burst", "Enemies/AnvilWarden/Vfx_Burst.png", 1, 4, 0, 4, 0.08f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_fissure", "Enemies/AnvilWarden/Vfx_Fissure.png", 1, 6, 0, 6, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_fire", "Enemies/AnvilWarden/Vfx_Fire.png", 1, 4, 0, 4, 0.12f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_steam", "Enemies/AnvilWarden/Vfx_Steam.png", 1, 4, 0, 4, 0.3f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("anvil_chunk", "Enemies/AnvilWarden/Vfx_IronChunk.png", 1, 6, 0, 6, 0.07f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("anvil_core", "Enemies/AnvilWarden/Vfx_ForgeCore.png", 1, 1, 0, 1, 1f, Animation.PlayMode.NORMAL);

        // ---- SUPER_MEGA_CRAZY_KILLER_BOSS (final boss Hollow Altars): foto asli kucing + bayangan + altar ----
        String cat = "Enemies/FinalCat/";
        String[][] catPoses = { { "cat_stare", "Cat_Stare.png" }, { "cat_sleep", "Cat_Sleep.png" },
                { "cat_yawn", "Cat_Yawn.png" }, { "cat_swat", "Cat_Swat.png" }, { "cat_lick", "Cat_Lick.png" },
                { "cat_faint", "Cat_Faint.png" }, { "cat_box", "Cat_Box.png" },
                { "cat_altar", "Prop_Altar.png" }, { "cat_candle", "Prop_Candle.png" },
                { "cat_chalice", "Prop_Chalice.png" }, { "cat_bell", "Prop_Bell.png" } };
        for (String[] cp : catPoses) {
            registerGridRowAnimation(cp[0], cat + cp[1], 1, 1, 0, 1, 1f, Animation.PlayMode.NORMAL);
        }
        int[][] grid2x2 = { { 0, 0 }, { 0, 1 }, { 1, 0 }, { 1, 1 } };
        int[][] grid2x3 = { { 0, 0 }, { 0, 1 }, { 0, 2 }, { 1, 0 }, { 1, 1 }, { 1, 2 } };
        registerCoordAnimation("cat_sh_idle", cat + "Shadow_Idle.png", 2, 2, grid2x2, 0.42f, Animation.PlayMode.LOOP_PINGPONG);
        registerCoordAnimation("cat_sh_paw", cat + "Shadow_Paw.png", 2, 3, grid2x3, 0.1f, Animation.PlayMode.NORMAL);
        registerCoordAnimation("cat_sh_tail", cat + "Shadow_Tail.png", 2, 3, grid2x3, 0.1f, Animation.PlayMode.NORMAL);
        registerCoordAnimation("cat_sh_roar", cat + "Shadow_Roar.png", 2, 3, grid2x3, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("cat_boxbreak", cat + "Box_Break.png", 1, 4, 0, 4, 0.15f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("cat_laser", cat + "Vfx_Laser.png", 1, 4, 0, 4, 0.1f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("cat_ring", cat + "Vfx_Ring.png", 1, 6, 0, 6, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("cat_claws", cat + "Vfx_Claws.png", 1, 6, 0, 6, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("cat_zzz", cat + "Vfx_Zzz.png", 1, 4, 0, 4, 0.35f, Animation.PlayMode.LOOP);

        // ---- BOSS: Rootwarden (Overgrown Spire) ----
        // Sel 224x224 px: tengah badan di kolom 112, kaki di baris 213.
        // Idle 6 frame dimainkan bolak-balik (napas naik lalu turun, cahaya Frost Heart ikut berdenyut).
        registerGridRowAnimation("root_idle", "Enemies/Rootwarden/Rootwarden_Idle.png", 1, 6, 0, 6, 0.14f, Animation.PlayMode.LOOP_PINGPONG);
        // Root Lash 12 frame (sel sama 224x224). 0-2 ancang-ancang A, 3-4 sabetan A, 5 pulih A,
        // 6-7 ancang-ancang B, 8-9 sabetan B, 10-11 pulih B. Frame dipilih dari fase hitbox di GameScreen.
        registerGridRowAnimation("root_lash", "Enemies/Rootwarden/Rootwarden_RootLash.png", 1, 12, 0, 12, 0.1f, Animation.PlayMode.NORMAL);
        // Ground Slam 12 frame, sel LEBAR 320x224 (badan tetap di kolom 112, kaki baris 213; sisa ruang untuk akar & debu).
        // 0-3 angkat kepalan, 4 menghantam turun, 5 benturan, 6-8 kepalan di tanah + akar merambat, 9-11 bangkit.
        registerGridRowAnimation("root_slam", "Enemies/Rootwarden/Rootwarden_GroundSlam.png", 1, 12, 0, 12, 0.1f, Animation.PlayMode.NORMAL);
        // Frost Cast 10 frame, sel lebar 320x224 (badan kolom 112, kaki baris 213).
        // 0-5 Frost Heart mengumpulkan es, 6 melepaskan ledakan es dari telapak, 7 serpihan jatuh, 8-9 kembali berdiri.
        registerGridRowAnimation("root_frost", "Enemies/Rootwarden/Rootwarden_FrostCast.png", 1, 10, 0, 10, 0.1f, Animation.PlayMode.NORMAL);
        // Take Root 7 frame, sel LEBAR 384x224 dengan badan di kolom 160 (akar menyebar ke dua sisi), kaki baris 213.
        // Berdiri -> akar tumbuh dari kaki -> tertanam dengan Frost Heart menyala. Frame terakhir dipakai saat tertanam;
        // dibalik cepat saat akarnya dicabut paksa (rentan).
        registerGridRowAnimation("root_take", "Enemies/Rootwarden/Rootwarden_TakeRoot.png", 1, 7, 0, 7, 0.14f, Animation.PlayMode.NORMAL);
        // Stagger 1 frame (berlutut, kepala tertunduk, Frost Heart redup) dipakai selama pusing setelah akar dicabut.
        registerGridRowAnimation("root_stagger", "Enemies/Rootwarden/Rootwarden_Stagger.png", 1, 1, 0, 1, 1f, Animation.PlayMode.NORMAL);
        // Death 7 frame, sel lebar 320x224: berlutut -> retak -> hancur jadi tumpukan kayu -> Frost Heart muncul
        // -> (frame 6) tumpukan kayu kering tanpa orb, tetap tergeletak. Orb-nya lalu menjadi RewardOrbPickup.
        registerGridRowAnimation("root_death", "Enemies/Rootwarden/Rootwarden_Death.png", 1, 7, 0, 7, 0.25f, Animation.PlayMode.NORMAL);
        // Sprite Frost Heart (hadiah yang diambil pemain)
        registerGridRowAnimation("root_heart", "Enemies/Rootwarden/Rootwarden_FrostHeart.png", 1, 1, 0, 1, 1f, Animation.PlayMode.NORMAL);
        // ---- VFX Rootwarden (semua disimpan 2x ukuran game, digambar dengan skala ~0.5) ----
        registerGridRowAnimation("vfx_thorn", "Enemies/Rootwarden/Vfx_Thorn.png", 1, 8, 0, 8, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("vfx_bramble", "Enemies/Rootwarden/Vfx_Bramble.png", 1, 8, 0, 8, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("vfx_log", "Enemies/Rootwarden/Vfx_Log.png", 1, 8, 0, 8, 0.1f, Animation.PlayMode.NORMAL);
        // Falling Canopy: bayangan saja (5 frame) + batang kayu tunggal yang dijatuhkan lewat kode dari atas layar
        registerGridRowAnimation("vfx_logshadow", "Enemies/Rootwarden/Vfx_LogShadow.png", 1, 5, 0, 5, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("vfx_logfall", "Enemies/Rootwarden/Vfx_LogFall.png", 1, 1, 0, 1, 1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("vfx_rootnode", "Enemies/Rootwarden/Vfx_RootNode.png", 1, 8, 0, 8, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("vfx_frostorb", "Enemies/Rootwarden/Vfx_FrostOrb.png", 1, 6, 0, 6, 0.07f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("vfx_heart", "Enemies/Rootwarden/Vfx_FrostHeart.png", 1, 6, 0, 6, 0.12f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("vfx_cata", "Enemies/Rootwarden/Vfx_Cataclysm.png", 1, 8, 0, 8, 0.1f, Animation.PlayMode.NORMAL);
        registerGridRowAnimation("vfx_frostfield", "Enemies/Rootwarden/Vfx_FrostField.png", 1, 6, 0, 6, 0.1f, Animation.PlayMode.NORMAL);
        // Walk 12 frame (gerak kaki mengikuti patokan Lionhead), postur bungkuk sama dengan idle, dada sejajar idle.
        // 0,2 dtk per frame: telapak yang menapak bergeser kira-kira sejauh langkah boss (kecepatan 80).
        registerGridRowAnimation("root_walk", "Enemies/Rootwarden/Rootwarden_Walk.png", 1, 12, 0, 12, 0.2f, Animation.PlayMode.LOOP);

        // ---- ENEMY: SlagHurler (Golem Lava) + proyektil ----
        // Sel badan 180x130 px: tengah badan di kolom 75, kaki di baris 125.
        registerGridRowAnimation("slag_idle",   "Enemies/SlagHurler/SlagHurler_Idle.png",   1, 5, 0, 5, 0.12f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("slag_walk",   "Enemies/SlagHurler/SlagHurler_Walk.png",   1, 12, 0, 12, 0.08f, Animation.PlayMode.LOOP);
        // 0..1 ancang-ancang, 2..3 muntah lava, 4 bangkit
        registerGridRowAnimation("slag_attack", "Enemies/SlagHurler/SlagHurler_Attack.png", 1, 5, 0, 5, 0.12f, Animation.PlayMode.NORMAL);
        // Bola lava terbang (sel 140x60, pusat bola di 100,30) dan ledakannya (sel 100x100)
        registerGridRowAnimation("slag_proj",   "Enemies/SlagHurler/SlagHurler_Projectile.png", 1, 7, 0, 7, 0.07f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("slag_impact", "Enemies/SlagHurler/SlagHurler_Impact.png",     1, 8, 0, 8, 0.06f, Animation.PlayMode.NORMAL);

        // ---- ENEMY: ShieldBulwark ----
        // Rhino + perisai menara. Tiga sheet 4 kolom x 3 baris (12 frame), SEL SERAGAM 173x159 dengan titik
        // kaki/badan yang sama di semua frame (jadi nggak goyang saat ganti animasi).
        registerMultiRowAnimation("bulwark_idle",   "Enemies/ShieldBulwark/ShieldBulwark_Idle.png",   3, 4, 0, 2, 0.12f, Animation.PlayMode.LOOP);   // 12 frame, jaga diri (asap cerobong bergerak)
        registerMultiRowAnimation("bulwark_walk",   "Enemies/ShieldBulwark/ShieldBulwark_Walk.png",   3, 4, 0, 2, 0.08f, Animation.PlayMode.LOOP);   // 12 frame, melangkah dengan perisai terangkat
        // Attack: frame dipilih manual oleh Main mengikuti fase ShieldBulwark
        //   0-4 WINDUP (perisai turun, pedang naik) | 5-7 BASH (tebasan api) | 8-11 RECOVERY (balik jaga)
        registerMultiRowAnimation("bulwark_attack", "Enemies/ShieldBulwark/ShieldBulwark_Attack.png", 3, 4, 0, 2, 0.08f, Animation.PlayMode.NORMAL);

        // ---- ENEMY: Pyromancer -> Nature Wizard (penyihir hutan melayang) ----
        // Tiga sheet badan 1x6, SEL SERAGAM 256x256, tengah badan di (118, 130) di semua frame.
        registerGridRowAnimation("wiz_idle", "Enemies/NatureWizard/NatureWizard_Idle.png", 1, 6, 0, 6, 0.12f, Animation.PlayMode.LOOP);   // melayang diam
        registerGridRowAnimation("wiz_fly",  "Enemies/NatureWizard/NatureWizard_Fly.png",  1, 6, 0, 6, 0.10f, Animation.PlayMode.LOOP);   // melayang maju/mundur
        // Cast: frame dipilih manual oleh Main dari progres Pyromancer
        //   0-3 CHARGE (orb membesar di tangan) | 4-5 RECOVER (orb sudah lepas jadi proyektil)
        registerGridRowAnimation("wiz_cast", "Enemies/NatureWizard/NatureWizard_Cast.png", 1, 6, 0, 6, 0.10f, Animation.PlayMode.NORMAL);
        // Orb terbang (sel 64x64, pusat bola di 40,33, ekor energi ke kiri -> diputar sesuai arah terbang)
        registerGridRowAnimation("wiz_orb",  "Enemies/NatureWizard/NatureWizard_Orb.png",  1, 6, 0, 6, 0.07f, Animation.PlayMode.LOOP);

        // ---- ENEMY: SporeSummoner (Overgrown Spire, 4 frame snappy, sel 192x192, kaki y=180) ----
        registerGridRowAnimation("spore_idle",   "Enemies/SporeSummoner/SporeSummoner_Idle.png",   1, 4, 0, 4, 0.22f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("spore_walk",   "Enemies/SporeSummoner/SporeSummoner_Walk.png",   1, 4, 0, 4, 0.18f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("spore_summon", "Enemies/SporeSummoner/SporeSummoner_Summon.png", 1, 4, 0, 4, 0.20f, Animation.PlayMode.NORMAL);

        // ---- ENEMY: SporeMinion (Overgrown Spire, 4 frame snappy, sel 64x64, kaki y=53) ----
        registerGridRowAnimation("minion_idle",   "Enemies/SporeMinion/SporeMinion_Idle.png",   1, 4, 0, 4, 0.20f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("minion_walk",   "Enemies/SporeMinion/SporeMinion_Walk.png",   1, 4, 0, 4, 0.13f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("minion_attack", "Enemies/SporeMinion/SporeMinion_Attack.png", 1, 4, 0, 4, 0.08f, Animation.PlayMode.NORMAL);

        // ---- ENEMY: RootWeaver (Overgrown Spire, 4 frame snappy, sel 192x192, kaki y=166) ----
        registerGridRowAnimation("rootweaver_idle",    "Enemies/RootWeaver/RootWeaver_Idle.png", 1, 4, 0, 4, 0.22f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("rootweaver_walk",    "Enemies/RootWeaver/RootWeaver_Walk.png", 1, 4, 0, 4, 0.17f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("rootweaver_channel", "Enemies/RootWeaver/RootWeaver_Cast.png", 1, 4, 0, 4, 0.20f, Animation.PlayMode.NORMAL);

        // ---- BOSS: Crooked Saint (64x64) ----
        registerAnimationFromSheet("boss_idle",    "sprites/boss_crooked_saint.png", 64, 64, 0, 0, 4, 0.18f, Animation.PlayMode.LOOP);
        registerAnimationFromSheet("boss_phase2",  "sprites/boss_crooked_saint.png", 64, 64, 1, 0, 6, 0.12f, Animation.PlayMode.LOOP);
        registerAnimationFromSheet("boss_attack",  "sprites/boss_crooked_saint.png", 64, 64, 2, 0, 4, 0.08f, Animation.PlayMode.NORMAL);

        // ---- PROJECTILES ----
        registerRegionFromSheet("proj_shuriken",   "sprites/projectiles.png", 16, 16, 0, 0);
        registerRegionFromSheet("proj_fireball",   "sprites/projectiles.png", 16, 16, 0, 1);
        registerRegionFromSheet("proj_glacial",    "sprites/projectiles.png", 16, 16, 0, 2);
        registerRegionFromSheet("proj_slag",       "sprites/projectiles.png", 16, 16, 0, 3);

        // ---- ITEMS / UI ----
        registerRegionFromSheet("item_flask",      "sprites/items.png", 16, 16, 0, 0);

        // ---- PORTRAITS untuk dialog ----
        Texture pPlayer = loadTexture("portraits/player.png");
        if (pPlayer != null) registerRegion("portrait_player", new TextureRegion(pPlayer));

        Texture pSaint = loadTexture("portraits/crooked_saint.png");
        if (pSaint != null) registerRegion("portrait_crooked_saint", new TextureRegion(pSaint));

        Texture pMonk = loadTexture("portraits/temple_monk.png");
        if (pMonk != null) registerRegion("portrait_temple_monk", new TextureRegion(pMonk));
    }

    public void dispose() {
        for (Texture t : textureMap.values()) if (t != null) t.dispose();
        textureMap.clear();
        textureRegionMap.clear();
        animationMap.clear();
        frameMap.clear();
    }
}
