Blasphemeows Audio Drop-In Guide
================================

How Drop-In MP3 Loading Works
-----------------------------
Just drop `.mp3` files into `assets/audio/bgm/` or `assets/audio/sfx/` using the exact
filenames listed below and launch the game.
- Missing MP3 files are safely ignored (zero crashes if a file is not present yet).
- Specific tracks automatically fall back to a generic track when omitted. For example,
  if you only import `bgm_boss.mp3`, every boss will play `bgm_boss.mp3` until you add
  boss-specific tracks. Similarly, if you only import `player_attack_light.mp3` or
  `enemy_attack.mp3`, all weapon/enemy variants will use those until you add specific MP3s.


Background Music (`assets/audio/bgm/`)
--------------------------------------
Filename                                Trigger / Context                         Fallback
--------------------------------------  ----------------------------------------  --------------------
bgm_main_menu.mp3                       Login, Register, Main Menu, Leaderboard   bgm_region_tutorial_hub.mp3
bgm_region_tutorial_hub.mp3             Tutorial Hub (Sanctuary Grounds)          (none)
bgm_region_forgotten_temple.mp3         The Forgotten Temple                      (none)
bgm_region_ashen_foundry.mp3            Ashen Foundry                             (none)
bgm_region_overgrown_spire.mp3          Overgrown Spire                           (none)
bgm_region_hollow_altars.mp3            The Hollow Altars of the Crooked Saints   (none)
bgm_boss.mp3                            Shared boss battle music                  (none)
bgm_boss_fallen_abbot.mp3               Fallen Abbot boss battle                  bgm_boss.mp3
bgm_boss_rootwarden.mp3                 Rootwarden boss battle                    bgm_boss.mp3
bgm_boss_ashen_foundry.mp3              Ashen Foundry boss battle                 bgm_boss.mp3
bgm_boss_hollow_altars.mp3              Hollow Altars boss battle                 bgm_boss.mp3

Note: If no boss BGM file exists yet, the active region BGM keeps playing during boss fights.


Sound Effects (`assets/audio/sfx/`)
-----------------------------------
[Player Movement & Status]
Filename                                Trigger                                   Fallback
--------------------------------------  ----------------------------------------  --------------------
player_jump.mp3                         Player jumps                              (none)
player_dash.mp3                         Standard dash / dodge                     (none)
player_monk_dash.mp3                    Upgraded Monk Dash                        player_dash.mp3
player_dodge.mp3                        Attack dodged during i-frames             player_dash.mp3
player_hurt.mp3                         Player takes damage                       (none)
player_death.mp3                        Player dies                               (none)
player_heal.mp3                         Heal flask used                           (none)
player_rooted.mp3                       Player trapped in roots                   (none)
player_root_break.mp3                   Player breaks free from roots             (none)

[Player Attacks & Combat Hits]
Filename                                Trigger                                   Fallback
--------------------------------------  ----------------------------------------  --------------------
player_attack_light.mp3                 Generic light attack swing                (none)
player_attack_heavy.mp3                 Generic heavy attack swing                (none)
sword_light.mp3                         Longsword light attack                    player_attack_light.mp3
sword_heavy.mp3                         Longsword heavy attack                    player_attack_heavy.mp3
greatsword_light.mp3                    Greatsword light attack                   player_attack_light.mp3
greatsword_heavy.mp3                    Greatsword heavy attack                   player_attack_heavy.mp3
spear_light.mp3                         Spear light attack                        player_attack_light.mp3
spear_heavy.mp3                         Spear heavy attack                        player_attack_heavy.mp3
hit_enemy.mp3                           Attack hits an enemy                      (none)
shield_block.mp3                        Shield Bulwark blocks frontal hit         (none)
shield_break.mp3                        Heavy attack shatters enemy shield        (none)

[Special Abilities]
Filename                                Trigger                                   Fallback
--------------------------------------  ----------------------------------------  --------------------
ability_seismic_slam_cast.mp3           Seismic Slam leap                         (none)
ability_seismic_slam_impact.mp3         Seismic Slam ground shockwave             (none)
ability_glacial_orb_cast.mp3            Glacial Orb launched                      (none)
ability_glacial_orb_hit.mp3             Glacial Orb hits & freezes enemy          hit_enemy.mp3
ability_unlock.mp3                      New ability unlocked                      (none)

[Enemy Attacks & Deaths]
Filename                                Trigger                                   Fallback
--------------------------------------  ----------------------------------------  --------------------
enemy_attack.mp3                        Generic enemy attack                      (none)
enemy_melee.mp3                         Melee strike (Monk, Brute, Bulwark, etc.) enemy_attack.mp3
enemy_ranged.mp3                        Projectile throw/shot (Ninja, Pyro, etc.) enemy_attack.mp3
enemy_dash.mp3                          Dash strike / Harpy dive / evasive dash   enemy_attack.mp3
enemy_slam.mp3                          Leap slam / Falling Canopy / Cataclysm    enemy_attack.mp3
enemy_flame.mp3                         Flame blast / Fire pillars                enemy_attack.mp3
enemy_root.mp3                          Root snare / Thorn line eruption          enemy_attack.mp3
enemy_summon.mp3                        Summoning minions / disciples             enemy_attack.mp3
enemy_explode.mp3                       Spore Minion / Molten Slag explosion      enemy_attack.mp3
enemy_freeze.mp3                        Frost Bloom ground freeze                 enemy_attack.mp3
enemy_death.mp3                         Regular enemy defeated                    (none)

[Boss Events]
Filename                                Trigger                                   Fallback
--------------------------------------  ----------------------------------------  --------------------
boss_awaken.mp3                         Boss awakens                              (none)
boss_phase_shift.mp3                    Boss enters next phase                    boss_awaken.mp3
boss_stagger.mp3                        Boss staggered                            shield_break.mp3
boss_defeat.mp3                         Boss defeated                             enemy_death.mp3

[UI, World & Progression]
Filename                                Trigger                                   Fallback
--------------------------------------  ----------------------------------------  --------------------
ui_hover.mp3                            Menu button / item hover or selection     (none)
ui_click.mp3                            Menu button click / confirm               (none)
ui_back.mp3                             Back / Cancel / Quit / Locked action      ui_click.mp3
checkpoint_activate.mp3                 Checkpoint saved / sanctuary restored     (none)
portal_enter.mp3                        Entering region portal / warping          (none)
weapon_equip.mp3                        Equipping a weapon at a Weapon Station    ui_click.mp3
level_up.mp3                            Player levels up                          (none)
stat_upgrade.mp3                        Investing attribute point at Altar        ui_click.mp3
reward_pickup.mp3                       Picking up boss reward orb                ability_unlock.mp3
