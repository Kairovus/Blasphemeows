package com.Blasphemeows.enemy.boss;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.TempleMonk;
import com.Blasphemeows.enemy.ai.BossPhase;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.ComboAction;
import com.Blasphemeows.enemy.ai.DashStrikeAction;
import com.Blasphemeows.enemy.ai.EnemySpawner;
import com.Blasphemeows.enemy.ai.FlameBlastAction;
import com.Blasphemeows.enemy.ai.LeapSlamAction;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;
import com.Blasphemeows.enemy.ai.PillarAction;
import com.Blasphemeows.enemy.ai.SummonAction;

/**
 * Regional Boss - The Forgotten Temple: Fallen Abbot.
 * Kepala biara raksasa yang terkorupsi oleh api; bertarung dengan pukulan dan telapak tangan berapi.
 * Dikalahkan = Forgotten Temple selesai dan Monk Dash terbuka.
 *
 * Phase 1 (HP 100-50%): Palm Combo, Flame Palm (semburan api), Temple Charge, Meteor Drop
 * Phase 2 (HP < 50%)  : semua lebih cepat 20% + Fire Pillars + Summon Disciples
 *
 * Boss muncul di titik spawn "boss" pada map dan diam sampai pemain melewati triggerX (spawnX - 340).
 * Arena tidak dikunci: pemain boleh mundur kapan saja, boss akan mengejar.
 */
public class FallenAbbotBoss extends BossEnemy {
    public static final String PALM_COMBO = "Abbot Palm Combo";
    public static final String FLAME_PALM = "Abbot Flame Palm";
    public static final String TEMPLE_CHARGE = "Abbot Temple Charge";
    public static final String METEOR_DROP = "Abbot Meteor Drop";
    public static final String FIRE_PILLARS = "Abbot Fire Pillars";
    public static final String SUMMON = "Abbot Summon Disciples";

    private static final float TRIGGER_OFFSET = 340f;
    private static final float ARENA_OFFSET = 380f;

    public FallenAbbotBoss(float x, float y) {
        // Hurtbox 72x150 menutupi badan sprite dari kaki sampai kepala
        super("Fallen Abbot", x, y, 72f, 150f, 900, 70f, x - TRIGGER_OFFSET, x - ARENA_OFFSET);
        setPoise(180f, 1.5f);

        // ---- Serangan (instance yang sama dipakai di kedua fase; hanya satu yang berjalan sekaligus) ----
        // Palm Combo: 2 pukulan lurus + 1 pukulan api berat, tiap pukulan melangkah maju.
        // Hitbox diukur dari sprite: kepalan pukulan lurus ada di +124 px dari tengah badan, tinggi 107 px;
        // pukulan berat di +142 px, tinggi 117 px, dengan ledakan api di tanah di depannya.
        // Hitbox dimulai dari tepi depan hurtbox (tengah + 36), jadi lebar 96 = sampai ujung kepalan (+132).
        ComboAction palmCombo = new ComboAction(2.0f,
                new MeleeHitboxAction(140f, 90f, 12f, 96f, 95f, 45f, 0.35f, 0.10f, 0.15f, 0f, false).withLunge(140f),
                new MeleeHitboxAction(140f, 90f, 12f, 96f, 95f, 45f, 0.25f, 0.10f, 0.15f, 0f, false).withLunge(140f),
                new MeleeHitboxAction(140f, 90f, 20f, 112f, 140f, 0f, 0.50f, 0.12f, 0.55f, 0f, false).withLunge(220f));
        // Flame Palm: semburan api dari telapak, dibidik ke pemain (maks 35 derajat ke atas/bawah).
        // Ukuran hitbox mengikuti gambar api: panjang 155 px, tebal 30 px di telapak, 10 px di ujung.
        FlameBlastAction flamePalm = new FlameBlastAction(60f, 340f, 0.70f, 0.75f, 0.40f, 0.55f, 3.0f, 16f,
                155f, 30f, 10f, 112f, 117f, 35f);
        // Temple Charge: menerjang melintasi arena
        DashStrikeAction templeCharge =
                new DashStrikeAction(160f, 800f, 520f, 18f, 0.60f, 0.60f, 0.60f, 4.0f, 40f, 70f);
        // Meteor Drop: melompat ke posisi pemain, gelombang api ke kiri-kanan saat mendarat
        LeapSlamAction meteorDrop =
                new LeapSlamAction(120f, 800f, 0.50f, 0.75f, 170f, 0.70f, 22f, 120f, 40f, 300f, 12f, 5.0f);
        // Fire Pillars (fase 2): 3 pilar api berurutan di posisi pemain
        PillarAction pillars =
                new PillarAction(3, 0.45f, 0.80f, 0.30f, 0.30f, 16f, 44f, 160f, 6.0f, 900f);
        // Summon Disciples (fase 2): 2 Corrupted Monk, maksimal 2 hidup
        SummonAction summon = new SummonAction(new EnemySpawner() {
            @Override
            public Enemy spawn(float sx, float sy) {
                return new TempleMonk(sx, sy);
            }
        }, 2, 2, 70f, 0.9f, 0.4f, 12.0f);

        BossPhase phase1 = new BossPhase("Phase 1: The Abbot's Discipline", 1.0f, new ChaseMovement(70f), 0.5f, 0.9f)
                .add(PALM_COMBO, palmCombo, 3, 0f, 140f)
                .add(FLAME_PALM, flamePalm, 2, 60f, 340f)
                .add(TEMPLE_CHARGE, templeCharge, 2, 160f, 800f)
                .add(METEOR_DROP, meteorDrop, 1, 120f, 800f);

        BossPhase phase2 = new BossPhase("Phase 2: Inferno Awakened", 1.2f, new ChaseMovement(70f), 0.35f, 0.7f)
                .add(PALM_COMBO, palmCombo, 3, 0f, 140f)
                .add(FLAME_PALM, flamePalm, 2, 60f, 340f)
                .add(TEMPLE_CHARGE, templeCharge, 2, 160f, 800f)
                .add(METEOR_DROP, meteorDrop, 1, 120f, 800f)
                .add(FIRE_PILLARS, pillars, 2, 0f, 900f)
                .add(SUMMON, summon, 2, 0f, 900f);

        addPhase(phase1, 1.0f);
        addPhase(phase2, 0.5f);
        startEncounter();
    }
}
