package com.Blasphemeows.systems;

import com.badlogic.gdx.Gdx;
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
        if (Gdx.files != null && Gdx.files.internal(filename).exists()) {
            Pixmap raw = new Pixmap(Gdx.files.internal(filename));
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

    public void registerLompatAnimations() {
        Texture texMauLompat = loadFirstExisting("Si Meong/Meong_MauLompat.png");
        Texture texLompat = loadFirstExisting("Si Meong/Meong_Lompat.png");

        if (texMauLompat != null) {
            TextureRegion[] allFrames = extract5FrameLompatSheet(texMauLompat);
            TextureRegion[] activeFrames = new TextureRegion[] {
                allFrames[1], allFrames[2], allFrames[3], allFrames[4]
            };
            Animation<TextureRegion> anim = new Animation<>(0.055f, activeFrames);
            anim.setPlayMode(Animation.PlayMode.NORMAL);
            animationMap.put("Meong_MauLompat", anim);
            frameMap.put("Meong_MauLompat", activeFrames);
        } else {
            Gdx.app.error("AssetManager", "File Meong_MauLompat tidak ditemukan di folder assets/Si Meong/!");
        }

        if (texLompat != null) {
            TextureRegion[] frames = extract5FrameLompatSheet(texLompat);
            Animation<TextureRegion> anim = new Animation<>(0.08f, frames);
            anim.setPlayMode(Animation.PlayMode.NORMAL);
            animationMap.put("Meong_Lompat", anim);
            frameMap.put("Meong_Lompat", frames);
        } else {
            Gdx.app.error("AssetManager", "File Meong_Lompat tidak ditemukan di folder assets/Si Meong/!");
        }
    }

    public TextureRegion getTextureRegion(String key) { return textureRegionMap.get(key); }
    public TextureRegion getRegion(String key) { return getTextureRegion(key); }
    public Animation<TextureRegion> getAnimation(String key) { return animationMap.get(key); }
    public TextureRegion[] getFrames(String key) { return frameMap.get(key); }

    // ---------- Init semua aset ----------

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
        registerMultiRowAnimation("Meong_Light", "Si Meong/Meong_Attack.png", 5, 5, 0, 1, 0.04f, Animation.PlayMode.NORMAL);
        registerMultiRowAnimation("Meong_Heavy", "Si Meong/Meong_Attack.png", 5, 5, 2, 3, 0.06f, Animation.PlayMode.NORMAL);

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

        // ---- SEISMIC SLAM (2 baris x 4 kolom = 8 frame, sel seragam 288x288) ----
        // Frame dipilih manual oleh SeismicSlamState.getSlamFrame() mengikuti fase gerakan,
        // jadi frameDuration di sini nggak dipakai (cuma buat daftar frame-nya).
        registerMultiRowAnimation("Meong_Slam", "Si Meong/Meong_SeismicSlam.png", 2, 4, 0, 1, 0.08f, Animation.PlayMode.NORMAL);

        // ---- ENEMY: TempleMonk / Corrupted Monk (Dog Skull High-Res) ----
        // Semua sheet monk memakai SEL SERAGAM 276x208 px (badan di tengah sel, kaki di baris ke-196),
        // jadi idle / walk / attack / dash otomatis berukuran sama saat digambar.
        registerGridRowAnimation("monk_idle",   "Enemies/Monk/CorruptedMonk_Idle.png",   1, 7, 0, 7, 0.13f, Animation.PlayMode.LOOP);      // 7 frame (1x7)
        registerMultiRowAnimation("monk_walk",  "Enemies/Monk/CorruptedMonk_Walk.png",   3, 5, 0, 2, 0.07f, Animation.PlayMode.LOOP);      // 15 frame (3 baris x 5 kolom)
        registerGridRowAnimation("monk_attack", "Enemies/Monk/CorruptedMonk_Attack.png", 2, 4, 0, 4, 0.09f, Animation.PlayMode.NORMAL);    // 4 frame tusukan (baris 1)
        registerGridRowAnimation("monk_dash",   "Enemies/Monk/CorruptedMonk_Attack.png", 2, 4, 1, 3, 0.08f, Animation.PlayMode.NORMAL);    // 3 frame lunge/dash (baris 2)

        // ---- ENEMY: ShurikenNinja / Bull Ninja ----
        // Semua sheet ninja memakai SEL SERAGAM 92x76 px (badan di tengah sel, kaki di baris ke-72),
        // jadi idle / attack / roll / run otomatis berukuran sama saat digambar.
        registerMultiRowAnimation("ninja_idle",   "Enemies/Ninja/BullNinja_Idle.png",   3, 4, 0, 2, 0.10f, Animation.PlayMode.LOOP);     // 12 frame (3 baris x 4 kolom)
        registerGridRowAnimation("ninja_attack",  "Enemies/Ninja/BullNinja_Attack.png", 1, 10, 0, 10, 0.06f, Animation.PlayMode.NORMAL); // 10 frame lempar shuriken (1x10)
        registerMultiRowAnimation("ninja_roll",   "Enemies/Ninja/BullNinja_Roll.png",   4, 4, 0, 3, 0.03f, Animation.PlayMode.NORMAL);   // 16 frame guling (4x4) = 0.48 detik
        registerMultiRowAnimation("ninja_walk",   "Enemies/Ninja/BullNinja_Run.png",    2, 4, 0, 1, 0.07f, Animation.PlayMode.LOOP);     // lari: 8 frame (2 baris x 4 kolom), dipakai saat ninja menjaga jarak

        // ---- ENEMY: DivingHarpy ----
        // Sheet 3x3 (8 frame, sel kanan-bawah kosong), SEL SERAGAM 210x173 px dan kepala selalu di titik
        // yang sama di tiap sel, jadi pergantian frame nggak bikin sprite goyang / loncat.
        //  baris 0: sayap terangkat | baris 1: sayap ke tengah / melengkung turun | baris 2: miring (meluncur)
        // harpy_fly  : siklus kepak (sayap naik -> turun -> naik), dipakai saat HOVER & RECOVER
        registerCoordAnimation("harpy_fly", "Enemies/Harpy/DivingHarpy_Fly.png", 3, 3,
            new int[][] { {0,1}, {0,2}, {1,0}, {1,1}, {1,2}, {1,1}, {1,0}, {0,2} },
            0.09f, Animation.PlayMode.LOOP);
        // harpy_dive : pose miring meluncur, dipakai saat menukik ke player
        registerCoordAnimation("harpy_dive", "Enemies/Harpy/DivingHarpy_Fly.png", 3, 3,
            new int[][] { {2,0}, {2,1} },
            0.07f, Animation.PlayMode.LOOP);

        // ---- ENEMY: ForgeBrute (Lionhead Blacksmith) ----
        // Semua sheet Lionhead memakai SEL SERAGAM 247x172 px. Di tiap sel tengah badan ada di kolom 85
        // dan kaki napak di baris 163 (dari atas), jadi idle / walk / attack otomatis sejajar.
        registerMultiRowAnimation("lion_idle",   "Enemies/Lionhead/Lionhead_Idle.png",   2, 5, 0, 1, 0.12f, Animation.PlayMode.LOOP);   // 10 frame (2 baris x 5 kolom)
        registerMultiRowAnimation("lion_walk",   "Enemies/Lionhead/Lionhead_Walk.png",   2, 6, 0, 1, 0.09f, Animation.PlayMode.LOOP);   // 12 frame (2 baris x 6 kolom), 1 siklus = 2 langkah kanan-kiri
        // 28 frame (4 baris x 7 kolom). Frame dipilih manual dari timer ForgeBrute:
        // frame 0..10 = ancang-ancang, frame 11..27 = hantam tanah + bangkit.
        registerMultiRowAnimation("lion_attack", "Enemies/Lionhead/Lionhead_Attack.png", 4, 7, 0, 3, 0.06f, Animation.PlayMode.NORMAL);

        // ---- ENEMY: SlagHurler (Golem Lava) + proyektil ----
        // Sheet badan: SEL SERAGAM 180x130 px, tengah badan di kolom 75, kaki di baris 125 (dari atas).
        registerGridRowAnimation("slag_idle",   "Enemies/SlagHurler/SlagHurler_Idle.png",   1, 5, 0, 5, 0.12f, Animation.PlayMode.LOOP);
        registerGridRowAnimation("slag_walk",   "Enemies/SlagHurler/SlagHurler_Walk.png",   1, 12, 0, 12, 0.08f, Animation.PlayMode.LOOP); // 12 frame: kaki kiri melangkah (1-6), kaki kanan melangkah (7-12)
        // frame 0..1 = ancang-ancang, 2..3 = muntah lava, 4 = bangkit
        registerGridRowAnimation("slag_attack", "Enemies/SlagHurler/SlagHurler_Attack.png", 1, 5, 0, 5, 0.12f, Animation.PlayMode.NORMAL);
        // Bola lava terbang (sel 140x60, pusat bola di 100,30) & ledakannya (sel 100x100)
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

        // ---- ENEMY: RootWeaver ----
        registerAnimationFromSheet("rootweaver_idle",    "sprites/root_weaver.png", 34, 54, 0, 0, 4, 0.15f, Animation.PlayMode.LOOP);
        registerAnimationFromSheet("rootweaver_channel", "sprites/root_weaver.png", 34, 54, 1, 0, 4, 0.12f, Animation.PlayMode.NORMAL);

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
        if (pSaint != null) registerRegion("portrait_crooked_saint", new TextureRegion());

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
