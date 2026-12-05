package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * State pertarungan boss untuk satu BossPhase.
 * Di antara serangan, boss bergerak dengan strategy fase itu. Saat jeda habis, satu serangan dipilih
 * secara acak berbobot dari yang jaraknya cocok dan cooldown-nya siap, dan tidak sama dengan serangan
 * sebelumnya (kecuali hanya itu pilihannya). Semua waktu dikali speedMultiplier fase.
 */
public class BossCombatState implements EnemyState {
    private final BossPhase phase;
    private final Random random;
    private final Map<BossPhase.Entry, Float> cooldownTimers = new HashMap<BossPhase.Entry, Float>();

    private BossPhase.Entry current;
    private BossPhase.Entry last;
    private boolean started;
    private float gapTimer;

    public BossCombatState(BossPhase phase, Random random) {
        this.phase = phase;
        this.random = random;
        for (BossPhase.Entry e : phase.getEntries()) {
            cooldownTimers.put(e, e.action.getCooldown() * 0.5f); // serangan pertama tidak menunggu penuh
        }
    }

    @Override
    public void enter(Enemy enemy) {
        current = null;
        started = false;
        gapTimer = phase.getGapMin();
        enemy.setTelegraphing(false);
    }

    @Override
    public void update(Enemy enemy, Player player, float delta) {
        float scaled = delta * phase.getSpeedMultiplier();
        for (Map.Entry<BossPhase.Entry, Float> cd : cooldownTimers.entrySet()) {
            cd.setValue(cd.getValue() + scaled);
        }

        if (current != null) {
            if (!started) {
                started = true;
                current.action.begin(enemy, player);
            }
            if (current.action.update(enemy, player, scaled)) {
                finishCurrent(enemy);
            }
            return;
        }

        phase.getMovement().move(enemy, player, scaled);
        gapTimer -= scaled;
        if (gapTimer <= 0f) {
            BossPhase.Entry next = pick(enemy, player);
            if (next != null) {
                current = next;
                started = false;
            }
        }
    }

    private BossPhase.Entry pick(Enemy enemy, Player player) {
        float dist = Math.abs(player.getX() - enemy.getX());
        List<BossPhase.Entry> candidates = new ArrayList<BossPhase.Entry>();
        int total = 0;
        for (BossPhase.Entry e : phase.getEntries()) {
            boolean ready = cooldownTimers.get(e) >= e.action.getCooldown();
            if (ready && dist >= e.minRange && dist <= e.maxRange && e.action.isInRange(enemy, player)) {
                candidates.add(e);
            }
        }
        if (candidates.size() > 1 && last != null) {
            candidates.remove(last); // hindari serangan yang sama dua kali berturut-turut
        }
        for (BossPhase.Entry e : candidates) total += e.weight;
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (BossPhase.Entry e : candidates) {
            roll -= e.weight;
            if (roll < 0) return e;
        }
        return candidates.get(candidates.size() - 1);
    }

    private void finishCurrent(Enemy enemy) {
        if (current == null) return;
        if (started) current.action.end(enemy);
        cooldownTimers.put(current, 0f);
        last = current;
        current = null;
        started = false;
        gapTimer = phase.getGapMin() + random.nextFloat() * (phase.getGapMax() - phase.getGapMin());
    }

    /** Batalkan serangan yang sedang berjalan (stun, freeze, stagger, ganti fase). */
    public void cancelAction(Enemy enemy) {
        if (current != null) {
            finishCurrent(enemy);
            gapTimer = Math.max(gapTimer, 0.6f);
        }
    }

    @Override
    public void exit(Enemy enemy) {
        cancelAction(enemy);
    }

    @Override
    public String getName() {
        return current != null ? current.stateName : phase.getName();
    }

    public BossPhase getPhase() {
        return phase;
    }

    /** Aksi yang sedang berjalan (null saat jeda). Dipakai renderer untuk memilih animasi. */
    public EnemyActionStrategy getCurrentAction() {
        return current != null ? current.action : null;
    }
}
