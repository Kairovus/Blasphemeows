package com.Blasphemeows.world;

import com.Blasphemeows.combat.AttackStrategy;
import com.Blasphemeows.combat.GreatswordAttackStrategy;
import com.Blasphemeows.combat.SpearAttackStrategy;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.core.Checkpoint;
import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.enemy.DivingHarpy;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.TrainingDummy;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.LeapSlamAction;
import com.Blasphemeows.enemy.boss.BossEnemy;
import com.Blasphemeows.player.Player;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.loaders.FileHandleResolver;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.objects.PolygonMapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapImageLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;
import java.util.List;

/**
 * Loads and manages a Tiled (.tmx) combat arena map for any branch or final region.
 * Supports Collision (solid & one-way PolygonCollider), Bounds, SpawnPoints (player, checkpoint,
 * and enemies), Interactables (checkpoints, portals, upgrade/weapon stations, dummy),
 * horizontal player/enemy/camera clamping, and F12 debug rendering.
 */
public class ArenaMapManager implements Disposable {
    public static class EnemySpawn {
        public final String kind; // "melee", "ranged", or "special"
        public final float x;
        public final float y;

        public EnemySpawn(String kind, float x, float y) {
            this.kind = kind;
            this.x = x;
            this.y = y;
        }
    }

    private static final float FALL_RESCUE_MARGIN = 100f;

    private final GameManager.Region region;
    private final String mapPath;
    private final TiledMap tiledMap;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final int[] visibleTileLayerIndices;

    private final float mapWidth;
    private final float mapHeight;
    private final int tileWidth;
    private final int tileHeight;
    private float minX;
    private float maxX;
    private float groundY = 80f;
    private float baseGroundContourY = 80f;

    private final List<PolygonCollider> colliders = new ArrayList<PolygonCollider>();
    private PolygonCollider groundContourCollider;
    private final List<Rectangle> visualOneWayPlatforms = new ArrayList<Rectangle>();
    private final List<Rectangle> interactableBounds = new ArrayList<Rectangle>();
    private final List<Checkpoint> checkpoints = new ArrayList<Checkpoint>();
    private final List<RegionPortal> portals = new ArrayList<RegionPortal>();
    private final List<WeaponStation> weaponStations = new ArrayList<WeaponStation>();
    private final List<EnemySpawn> enemySpawns = new ArrayList<EnemySpawn>();
    private UpgradeStation upgradeStation;
    private TrainingDummy trainingDummy;

    private float playerSpawnX = 160f;
    private float playerSpawnY = 80f;
    private float checkpointSpawnX = 110f;
    private float checkpointSpawnY = 80f;
    private Rectangle playerSpawnRect;
    private Rectangle checkpointSpawnRect;

    public ArenaMapManager(GameManager.Region region, String mapPath, SpriteBatch sharedBatch) {
        this.region = region;
        this.mapPath = mapPath;

        FileHandleResolver resolver = new FileHandleResolver() {
            @Override
            public FileHandle resolve(String fileName) {
                FileHandle direct = Gdx.files.internal(fileName);
                if (direct.exists()) {
                    return direct;
                }
                String baseName = new FileHandle(fileName).name();
                FileHandle inTilesets = Gdx.files.internal("tilesets/" + baseName);
                if (inTilesets.exists()) {
                    return inTilesets;
                }
                FileHandle inMaps = Gdx.files.internal("maps/" + baseName);
                return inMaps.exists() ? inMaps : direct;
            }
        };

        TmxMapLoader loader = new TmxMapLoader(resolver);
        this.tiledMap = loader.load(mapPath);
        this.mapRenderer = new OrthogonalTiledMapRenderer(tiledMap, 1f, sharedBatch);

        // Collect only visible tile layers so reference ImageLayers in Tiled never double-render over the static background
        List<Integer> tileIndices = new ArrayList<Integer>();
        for (int i = 0; i < tiledMap.getLayers().getCount(); i++) {
            MapLayer layer = tiledMap.getLayers().get(i);
            if (layer instanceof TiledMapImageLayer) {
                continue;
            }
            if (layer instanceof TiledMapTileLayer && layer.isVisible()) {
                tileIndices.add(i);
            }
        }
        this.visibleTileLayerIndices = new int[tileIndices.size()];
        for (int i = 0; i < tileIndices.size(); i++) {
            this.visibleTileLayerIndices[i] = tileIndices.get(i);
        }

        MapProperties props = tiledMap.getProperties();
        int widthTiles = props.get("width", Integer.class);
        int heightTiles = props.get("height", Integer.class);
        this.tileWidth = props.get("tilewidth", Integer.class);
        this.tileHeight = props.get("tileheight", Integer.class);
        this.mapWidth = widthTiles * tileWidth;
        this.mapHeight = heightTiles * tileHeight;
        this.minX = 0f;
        this.maxX = mapWidth;

        if (props.containsKey("groundY")) {
            Object gy = props.get("groundY");
            if (gy instanceof Number) {
                this.groundY = ((Number) gy).floatValue();
            }
        }

        parseBoundsLayer();
        parseCollisionLayer();
        this.baseGroundContourY = computeBaseGroundContourY();
        parseSpawnPointsLayer();
        parseInteractablesLayer();
    }

    private void parseBoundsLayer() {
        MapLayer boundsLayer = tiledMap.getLayers().get("Bounds");
        if (boundsLayer == null) {
            return;
        }
        for (MapObject obj : boundsLayer.getObjects()) {
            Rectangle bounds = getObjectBounds(obj);
            if (bounds != null && bounds.width > 0f) {
                this.minX = bounds.x;
                this.maxX = bounds.x + bounds.width;
                break;
            }
        }
    }

    private void parseCollisionLayer() {
        MapLayer collisionLayer = tiledMap.getLayers().get("Collision");
        if (collisionLayer == null) {
            return;
        }
        TiledMapTileLayer platformTileLayer = getTileLayer("Platform");
        TiledMapTileLayer terrainTileLayer = getTileLayer("Terrain");
        TiledMapTileLayer wallsTileLayer = getTileLayer("Walls");

        for (MapObject obj : collisionLayer.getObjects()) {
            String name = obj.getName() != null ? obj.getName().trim() : "";
            if ("bounds".equalsIgnoreCase(name) || "arena_bounds".equalsIgnoreCase(name)) {
                Rectangle b = getObjectBounds(obj);
                if (b != null && b.width > 0f) {
                    this.minX = b.x;
                    this.maxX = b.x + b.width;
                }
                continue;
            }

            boolean oneWay = isOneWayObject(obj, platformTileLayer, terrainTileLayer, wallsTileLayer);
            if (obj instanceof PolygonMapObject) {
                float[] worldVerts = ((PolygonMapObject) obj).getPolygon().getTransformedVertices();
                PolygonCollider collider = new PolygonCollider(worldVerts, oneWay);
                colliders.add(collider);
                if (!oneWay) {
                    String lowerName = name.toLowerCase();
                    if (lowerName.contains("ground_contour") || lowerName.contains("ground")) {
                        groundContourCollider = collider;
                    } else if (groundContourCollider == null
                            && (collider.getMaxX() - collider.getMinX()) >= mapWidth * 0.5f) {
                        groundContourCollider = collider;
                    }
                }
            } else if (obj instanceof RectangleMapObject) {
                Rectangle r = ((RectangleMapObject) obj).getRectangle();
                colliders.add(PolygonCollider.fromRectangle(r.x, r.y, r.width, r.height, oneWay));
                if (oneWay && !hasTilesAt(platformTileLayer, r)) {
                    visualOneWayPlatforms.add(new Rectangle(r));
                }
            }
        }
    }

    private boolean hasTilesAt(TiledMapTileLayer layer, Rectangle bounds) {
        if (layer == null) {
            return false;
        }
        int col = Math.max(0, Math.min(layer.getWidth() - 1, (int) ((bounds.x + bounds.width * 0.5f) / tileWidth)));
        int row = Math.max(0, Math.min(layer.getHeight() - 1, (int) ((bounds.y + bounds.height * 0.5f) / tileHeight)));
        return layer.getCell(col, row) != null;
    }

    private boolean isOneWayObject(
            MapObject obj,
            TiledMapTileLayer platformLayer,
            TiledMapTileLayer terrainLayer,
            TiledMapTileLayer wallsLayer) {
        MapProperties props = obj.getProperties();
        if (props.containsKey("oneWay")) {
            return Boolean.TRUE.equals(props.get("oneWay", Boolean.class));
        }
        String type = props.get("objectType", String.class);
        if (type == null) {
            type = props.get("type", String.class);
        }
        if ("platform".equalsIgnoreCase(type)) {
            return true;
        }
        if (platformLayer == null) {
            return false;
        }

        Rectangle bounds = getObjectBounds(obj);
        if (bounds == null) {
            return false;
        }
        int col = Math.max(0, Math.min(platformLayer.getWidth() - 1, (int) ((bounds.x + bounds.width * 0.5f) / tileWidth)));
        int topRow = Math.max(0, Math.min(platformLayer.getHeight() - 1, (int) ((bounds.y + bounds.height - 2f) / tileHeight)));
        boolean hasPlatformTile = platformLayer.getCell(col, topRow) != null;
        boolean hasSolidTile = (terrainLayer != null && terrainLayer.getCell(col, topRow) != null)
                || (wallsLayer != null && wallsLayer.getCell(col, topRow) != null);
        return hasPlatformTile && !hasSolidTile;
    }

    private void parseSpawnPointsLayer() {
        parseSpawnsFromLayer(tiledMap.getLayers().get("SpawnPoints"));
        parseSpawnsFromLayer(tiledMap.getLayers().get("Enemies"));
    }

    private void parseSpawnsFromLayer(MapLayer spawnLayer) {
        if (spawnLayer == null) {
            return;
        }
        for (MapObject obj : spawnLayer.getObjects()) {
            Rectangle bounds = getObjectBounds(obj);
            if (bounds == null) {
                continue;
            }
            MapProperties props = obj.getProperties();
            String name = obj.getName() != null ? obj.getName().trim() : "";
            String enemyType = props.get("enemyType", String.class);

            if ("player_spawn".equalsIgnoreCase(name) || "spawn".equalsIgnoreCase(name)) {
                playerSpawnX = bounds.x;
                playerSpawnY = bounds.y;
                playerSpawnRect = new Rectangle(bounds);
            } else if ("checkpoint_spawn".equalsIgnoreCase(name) || "check_spawn".equalsIgnoreCase(name)) {
                checkpointSpawnX = bounds.x;
                checkpointSpawnY = bounds.y;
                checkpointSpawnRect = new Rectangle(bounds);
            } else {
                String kind = resolveEnemyKind(enemyType != null ? enemyType : name);
                if (kind != null) {
                    enemySpawns.add(new EnemySpawn(kind, bounds.x, bounds.y));
                }
            }
        }
    }

    private String resolveEnemyKind(String raw) {
        if (raw == null) {
            return null;
        }
        String lower = raw.trim().toLowerCase();
        if (lower.equals("melee") || lower.equals("enemy_melee") || lower.startsWith("melee_")) {
            return "melee";
        }
        if (lower.equals("ranged") || lower.equals("enemy_ranged") || lower.startsWith("ranged_")) {
            return "ranged";
        }
        if (lower.equals("special") || lower.equals("enemy_special") || lower.startsWith("special_")) {
            return "special";
        }
        if (lower.equals("boss") || lower.equals("enemy_boss") || lower.startsWith("boss_")) {
            return "boss";
        }
        return null;
    }

    private void parseInteractablesLayer() {
        MapLayer interactablesLayer = tiledMap.getLayers().get("Interactables");
        if (interactablesLayer == null) {
            return;
        }
        for (MapObject obj : interactablesLayer.getObjects()) {
            MapProperties props = obj.getProperties();
            if (props.containsKey("interactable") && Boolean.FALSE.equals(props.get("interactable", Boolean.class))) {
                continue;
            }
            Rectangle bounds = getObjectBounds(obj);
            if (bounds == null) {
                continue;
            }
            interactableBounds.add(new Rectangle(bounds));

            String name = obj.getName() != null ? obj.getName().trim() : "";
            String objectType = props.get("objectType", String.class);
            if (objectType == null || objectType.trim().isEmpty()) {
                if (props.containsKey("weaponType") || name.toLowerCase().startsWith("weapon")) {
                    objectType = "weapon_station";
                } else if (props.containsKey("destination") || name.toLowerCase().contains("portal")) {
                    objectType = "portal";
                } else {
                    objectType = name;
                }
            }

            if ("checkpoint".equalsIgnoreCase(objectType)) {
                String id = name.isEmpty() ? region.name().toLowerCase() + "_checkpoint" : name;
                String label = props.get("label", String.class);
                if (label == null || label.trim().isEmpty()) {
                    label = region.getDisplayName() + " Sanctuary";
                }
                Checkpoint cp = new Checkpoint(
                        id,
                        label,
                        region,
                        bounds.x,
                        bounds.y,
                        bounds.width,
                        bounds.height);
                // First/entrance checkpoint uses Check_Spawn if nearby; additional checkpoints respawn right at themselves
                boolean nearDefaultSpawn = Math.abs(bounds.x - checkpointSpawnX) <= 96f
                        && Math.abs(bounds.y - checkpointSpawnY) <= 96f;
                if (nearDefaultSpawn) {
                    cp.setRespawnPosition(checkpointSpawnX, checkpointSpawnY);
                } else {
                    cp.setRespawnPosition(bounds.x + bounds.width * 0.5f - 16f, bounds.y);
                }
                checkpoints.add(cp);
            } else if ("portal".equalsIgnoreCase(objectType)) {
                String destName = props.get("destination", String.class);
                GameManager.Region destination = GameManager.Region.TUTORIAL_HUB;
                if (destName != null && !destName.trim().isEmpty()) {
                    try {
                        destination = GameManager.Region.valueOf(destName.trim().toUpperCase());
                    } catch (IllegalArgumentException ignored) {
                        destination = GameManager.Region.TUTORIAL_HUB;
                    }
                }
                String label = props.get("label", String.class);
                if (label == null || label.trim().isEmpty()) {
                    label = (destination == GameManager.Region.TUTORIAL_HUB)
                            ? "Return to Main Hub"
                            : destination.getDisplayName();
                }
                portals.add(new RegionPortal(bounds.x, bounds.y, bounds.width, bounds.height,
                        destination, Color.LIGHT_GRAY, label));
                if (destination == GameManager.Region.TUTORIAL_HUB) {
                    playerSpawnX = bounds.x + (bounds.width - 32f) * 0.5f;
                    playerSpawnY = bounds.y;
                }
            } else if ("upgrade_station".equalsIgnoreCase(objectType)) {
                upgradeStation = new UpgradeStation(bounds.x, bounds.y, bounds.width, bounds.height);
            } else if ("training_dummy".equalsIgnoreCase(objectType)) {
                trainingDummy = new TrainingDummy(bounds.x, bounds.y);
            } else if ("weapon_station".equalsIgnoreCase(objectType)) {
                String weaponType = props.get("weaponType", String.class);
                if (weaponType == null && name.contains("_")) {
                    weaponType = name.substring(name.indexOf('_') + 1);
                }
                AttackStrategy strategy = resolveWeaponStrategy(weaponType);
                if (strategy != null) {
                    weaponStations.add(new WeaponStation(bounds.x, bounds.y, bounds.width, bounds.height, strategy));
                }
            }
        }
    }

    private AttackStrategy resolveWeaponStrategy(String weaponType) {
        if (weaponType == null) {
            return null;
        }
        String normalized = weaponType.trim().toLowerCase();
        if ("sword".equals(normalized)) {
            return new SwordAttackStrategy();
        } else if ("greatsword".equals(normalized)) {
            return new GreatswordAttackStrategy();
        } else if ("spear".equals(normalized)) {
            return new SpearAttackStrategy();
        }
        return null;
    }

    private TiledMapTileLayer getTileLayer(String name) {
        MapLayer layer = tiledMap.getLayers().get(name);
        return layer instanceof TiledMapTileLayer ? (TiledMapTileLayer) layer : null;
    }

    private static Rectangle getObjectBounds(MapObject obj) {
        if (obj instanceof RectangleMapObject) {
            return ((RectangleMapObject) obj).getRectangle();
        }
        if (obj instanceof PolygonMapObject) {
            return ((PolygonMapObject) obj).getPolygon().getBoundingRectangle();
        }
        return null;
    }

    /** Renders only visible Tiled tile layers (ignoring reference ImageLayers). */
    public void render(OrthographicCamera worldCamera) {
        if (visibleTileLayerIndices.length == 0) {
            return;
        }
        mapRenderer.setView(worldCamera);
        mapRenderer.render(visibleTileLayerIndices);
    }

    /** Resolves player collisions against all Tiled Collision objects (axis-separated solid pass, then one-way). */
    public void resolveCollisions(Player player, float previousX, float previousY) {
        PolygonCollider.resolveAll(colliders, player, previousX, previousY);
    }

    /** Clamps the player strictly inside horizontal arena bounds and rescues them if they fall out. */
    public void clampPlayerToMap(Player player) {
        float limitRight = Math.max(minX, maxX - player.getWidth());
        if (player.getX() < minX) {
            player.setX(minX);
            if (player.getVelocityX() < 0f) {
                player.setVelocityX(0f);
            }
        } else if (player.getX() > limitRight) {
            player.setX(limitRight);
            if (player.getVelocityX() > 0f) {
                player.setVelocityX(0f);
            }
        }

        if (player.getY() < -FALL_RESCUE_MARGIN) {
            player.setX(playerSpawnX);
            player.setY(playerSpawnY);
            player.setVelocityX(0f);
            player.setVelocityY(0f);
            player.getAttributes().notifyCombatLog("Out of Bounds - Respawn");
        }
    }

    /** Clamps an enemy horizontally inside the arena so enemies never walk or dash out of bounds. */
    public void clampEnemyToMap(Enemy enemy) {
        float limitRight = Math.max(minX, maxX - enemy.getWidth());
        if (enemy.getX() < minX) {
            enemy.setX(minX);
        } else if (enemy.getX() > limitRight) {
            enemy.setX(limitRight);
        }
    }

    /**
     * Resolves slope/floor standing, platform-edge guard, and solid wall blocking for grounded enemies,
     * and platform/wall depenetration for flying {@link DivingHarpy}.
     */
    public void resolveEnemyCollisions(Enemy enemy, float prevX, float prevY, float delta) {
        if (enemy == null) {
            return;
        }
        if (enemy instanceof DivingHarpy) {
            clampEnemyToMap(enemy);
            float terrainFloorY = sampleGroundContourY(enemy.getX() + enemy.getWidth() * 0.5f);
            resolveFlyingHarpyCollisions(colliders, (DivingHarpy) enemy, terrainFloorY, mapHeight);
            clampEnemyToMap(enemy);
            return;
        }
        if (enemy instanceof BossEnemy) {
            clampEnemyToMap(enemy);
            float terrainFloorY = sampleGroundContourY(enemy.getX() + enemy.getWidth() * 0.5f);
            resolveBossCollisions(colliders, (BossEnemy) enemy, prevX, prevY, terrainFloorY, delta);
            clampEnemyToMap(enemy);
            return;
        }
        if (enemy instanceof com.Blasphemeows.enemy.Pyromancer) {
            clampEnemyToMap(enemy);
            if (enemy.getY() < groundY) {
                enemy.setY(groundY);
            }
            return;
        }

        resolveGroundedEnemyCollisions(colliders, enemy, prevX, prevY, groundY, delta);
        clampEnemyToMap(enemy);
    }

    static void resolveBossCollisions(
            List<PolygonCollider> colliders,
            BossEnemy boss,
            float prevX,
            float prevY,
            float terrainFloorY,
            float delta) {
        for (PolygonCollider collider : colliders) {
            if (!collider.isOneWay()) {
                collider.pushEnemyOutOfSolidWalls(boss);
            }
        }

        EnemyActionStrategy action = boss.getCurrentAction();
        boolean airborneLeap = action instanceof LeapSlamAction && ((LeapSlamAction) action).isAirborne();
        if (airborneLeap) {
            float landingFloorY = terrainFloorY;
            for (PolygonCollider collider : colliders) {
                if (!collider.isOneWay()) {
                    float surf = collider.findWalkableSurfaceY(boss.getX(), boss.getWidth(), boss.getY() + 8f);
                    if (!Float.isNaN(surf)) {
                        landingFloorY = Math.max(landingFloorY, surf);
                    }
                }
            }
            boss.setGroundY(landingFloorY);
            if (boss.getY() < landingFloorY) {
                boss.setY(landingFloorY);
            }
            return;
        }

        float bestSurfaceY = findBestWalkableSurface(colliders, boss.getX(), boss.getWidth(), prevY);
        float targetFloorY = !Float.isNaN(bestSurfaceY) ? bestSurfaceY : terrainFloorY;
        if (boss.getY() <= targetFloorY + 18f && prevY >= targetFloorY - 26f) {
            boss.setY(targetFloorY);
            boss.setVelocityY(0f);
            boss.setGroundY(targetFloorY);
        } else {
            float vy = Math.max(-700f, boss.getVelocityY() - 1200f * delta);
            float fallenY = boss.getY() + vy * delta;
            if (fallenY <= targetFloorY) {
                boss.setY(targetFloorY);
                boss.setVelocityY(0f);
                boss.setGroundY(targetFloorY);
            } else {
                boss.setY(fallenY);
                boss.setVelocityY(vy);
                boss.setGroundY(targetFloorY);
            }
        }
    }

    static boolean resolveFlyingHarpyCollisions(
            List<PolygonCollider> colliders, DivingHarpy harpy, float terrainFloorY, float mapHeight) {
        boolean hitSolid = false;
        for (int pass = 0; pass < 2; pass++) {
            boolean pushedAny = false;
            for (PolygonCollider collider : colliders) {
                if (!collider.isOneWay() && collider.pushOutOfSolid(harpy)) {
                    hitSolid = true;
                    pushedAny = true;
                }
            }
            if (!pushedAny) {
                break;
            }
        }
        if (hitSolid) {
            harpy.onSolidCollision();
        }

        float effectiveFloorY = terrainFloorY;
        for (PolygonCollider collider : colliders) {
            if (!collider.isOneWay()) {
                float surf = collider.findWalkableSurfaceY(harpy.getX(), harpy.getWidth(), harpy.getY() + 8f);
                if (!Float.isNaN(surf)) {
                    effectiveFloorY = Math.max(effectiveFloorY, surf);
                }
            } else if (!harpy.isDiving() && !harpy.isStunnedOrFrozen()
                    && collider.overlapsAnyBox(harpy.getX(), harpy.getY(), harpy.getWidth(), harpy.getHeight())) {
                effectiveFloorY = Math.max(effectiveFloorY, collider.getMaxY());
                harpy.setY(Math.max(harpy.getY(), collider.getMaxY() + 2f));
            }
        }

        harpy.setGroundY(effectiveFloorY);
        float maxAllowedY = Math.max(effectiveFloorY, mapHeight - harpy.getHeight() - 8f);
        if (harpy.getY() < effectiveFloorY) {
            harpy.setY(effectiveFloorY);
        } else if (harpy.getY() > maxAllowedY) {
            harpy.setY(maxAllowedY);
        }
        return hitSolid;
    }

    static void resolveGroundedEnemyCollisions(
            List<PolygonCollider> colliders,
            Enemy enemy,
            float prevX,
            float prevY,
            float fallbackGroundY,
            float delta) {
        // Push horizontally out of solid walls (crypt walls, cliffs, pillars)
        for (PolygonCollider collider : colliders) {
            if (!collider.isOneWay()) {
                collider.pushEnemyOutOfSolidWalls(enemy);
            }
        }

        // Ledge guard: prevent grounded enemies from walking or dashing off elevated platforms
        float prevSurfaceY = findBestWalkableSurface(colliders, prevX, enemy.getWidth(), prevY);
        if (!Float.isNaN(prevSurfaceY) && Math.abs(prevY - prevSurfaceY) <= 10f) {
            float dx = enemy.getX() - prevX;
            if (Math.abs(dx) > 0.001f) {
                float probeX = dx > 0f ? (enemy.getX() + enemy.getWidth() - 6f) : (enemy.getX() - 4f);
                float leadSurfaceY = findBestWalkableSurface(colliders, probeX, 10f, prevY);
                if (Float.isNaN(leadSurfaceY) || (prevSurfaceY - leadSurfaceY) > 28f) {
                    enemy.setX(prevX);
                    enemy.setY(prevSurfaceY);
                    enemy.setVelocityY(0f);
                    enemy.setGroundY(prevSurfaceY);
                    return;
                }
            }
        }

        float bestSurfaceY = findBestWalkableSurface(colliders, enemy.getX(), enemy.getWidth(), prevY);
        if (!Float.isNaN(bestSurfaceY)) {
            if (enemy.getY() <= bestSurfaceY + 18f && prevY >= bestSurfaceY - 26f) {
                enemy.setY(bestSurfaceY);
                enemy.setVelocityY(0f);
                enemy.setGroundY(bestSurfaceY);
            } else {
                float vy = Math.max(-700f, enemy.getVelocityY() - 1200f * delta);
                float fallenY = enemy.getY() + vy * delta;
                if (fallenY <= bestSurfaceY) {
                    enemy.setY(bestSurfaceY);
                    enemy.setVelocityY(0f);
                    enemy.setGroundY(bestSurfaceY);
                } else {
                    enemy.setY(fallenY);
                    enemy.setVelocityY(vy);
                }
            }
        } else {
            float vy = Math.max(-700f, enemy.getVelocityY() - 1200f * delta);
            float fallenY = enemy.getY() + vy * delta;
            if (fallenY <= fallbackGroundY) {
                enemy.setY(fallbackGroundY);
                enemy.setVelocityY(0f);
                enemy.setGroundY(fallbackGroundY);
            } else {
                enemy.setY(fallenY);
                enemy.setVelocityY(vy);
            }
        }
    }

    private static float findBestWalkableSurface(List<PolygonCollider> colliders, float x, float w, float refY) {
        float maxStepUpY = refY + 26f;
        float bestSurfaceY = Float.NaN;
        for (PolygonCollider collider : colliders) {
            float allowedY = collider.isOneWay() ? (refY + 4f) : maxStepUpY;
            float surfaceY = collider.findWalkableSurfaceY(x, w, allowedY);
            if (!Float.isNaN(surfaceY) && (Float.isNaN(bestSurfaceY) || surfaceY > bestSurfaceY)) {
                bestSurfaceY = surfaceY;
            }
        }
        return bestSurfaceY;
    }

    /** Clamps camera X to [minX + viewportW/2, maxX - viewportW/2] so edges stop cleanly at arena walls. */
    public float clampCameraX(float desiredX, float viewportWidth) {
        float arenaWidth = maxX - minX;
        if (arenaWidth <= viewportWidth) {
            return (minX + maxX) * 0.5f;
        }
        float halfW = viewportWidth * 0.5f;
        return Math.max(minX + halfW, Math.min(maxX - halfW, desiredX));
    }

    /** Clamps camera Y strictly inside [0, mapHeight] so edges never show black void outside the map. */
    public float clampCameraY(float desiredY, float viewportHeight) {
        if (mapHeight <= viewportHeight) {
            return mapHeight * 0.5f;
        }
        float halfH = viewportHeight * 0.5f;
        return Math.max(halfH, Math.min(mapHeight - halfH, desiredY));
    }

    /** Renders debug outlines for Tiled collision polygons, arena bounds, interactables, and spawn points. */
    public void renderDebug(ShapeRenderer shapeRenderer) {
        for (PolygonCollider collider : colliders) {
            shapeRenderer.setColor(collider.isOneWay() ? Color.MAGENTA : Color.CYAN);
            shapeRenderer.polygon(collider.getVertices());
        }

        // Left & right arena bounds
        shapeRenderer.setColor(Color.GREEN);
        shapeRenderer.line(minX, 0f, minX, mapHeight);
        shapeRenderer.line(maxX, 0f, maxX, mapHeight);

        shapeRenderer.setColor(Color.YELLOW);
        for (Rectangle rect : interactableBounds) {
            shapeRenderer.rect(rect.x, rect.y, rect.width, rect.height);
        }

        if (playerSpawnRect != null) {
            shapeRenderer.setColor(Color.GOLD);
            shapeRenderer.rect(playerSpawnRect.x, playerSpawnRect.y, playerSpawnRect.width, playerSpawnRect.height);
            shapeRenderer.line(playerSpawnRect.x, playerSpawnRect.y,
                    playerSpawnRect.x + playerSpawnRect.width, playerSpawnRect.y + playerSpawnRect.height);
        }
        if (checkpointSpawnRect != null) {
            shapeRenderer.setColor(Color.RED);
            shapeRenderer.rect(checkpointSpawnRect.x, checkpointSpawnRect.y, checkpointSpawnRect.width, checkpointSpawnRect.height);
            shapeRenderer.line(checkpointSpawnRect.x, checkpointSpawnRect.y,
                    checkpointSpawnRect.x + checkpointSpawnRect.width, checkpointSpawnRect.y + checkpointSpawnRect.height);
        }

        shapeRenderer.setColor(Color.CORAL);
        for (EnemySpawn es : enemySpawns) {
            shapeRenderer.rect(es.x, es.y, 32f, 48f);
        }
    }

    /**
     * Samples the arena ground contour elevation around {@code worldX}, falling back
     * to the lowest solid walkable surface or {@link #groundY} if none is found.
     */
    public float sampleGroundContourY(float worldX) {
        float x = maxX > minX
                ? Math.max(minX + 8f, Math.min(maxX - 8f, worldX))
                : Math.max(8f, Math.min(Math.max(8f, mapWidth - 8f), worldX));
        if (groundContourCollider != null) {
            float y = groundContourCollider.findWalkableSurfaceY(x - 8f, 16f, mapHeight);
            if (!Float.isNaN(y)) {
                return y;
            }
        }
        float lowestFloorY = Float.NaN;
        for (PolygonCollider collider : colliders) {
            if (collider.isOneWay()) {
                continue;
            }
            float y = collider.findWalkableSurfaceY(x - 8f, 16f, mapHeight);
            if (!Float.isNaN(y) && (Float.isNaN(lowestFloorY) || y < lowestFloorY)) {
                lowestFloorY = y;
            }
        }
        return Float.isNaN(lowestFloorY) ? groundY : lowestFloorY;
    }

    private float computeBaseGroundContourY() {
        float startX = maxX > minX ? (minX + 16f) : 16f;
        float endX = maxX > minX ? (maxX - 16f) : Math.max(16f, mapWidth - 16f);
        if (endX <= startX) {
            return sampleGroundContourY(startX);
        }
        float minY = Float.NaN;
        int samples = 32;
        for (int i = 0; i < samples; i++) {
            float t = i / (float) (samples - 1);
            float y = sampleGroundContourY(startX + (endX - startX) * t);
            if (!Float.isNaN(y) && (Float.isNaN(minY) || y < minY)) {
                minY = y;
            }
        }
        return Float.isNaN(minY) ? groundY : minY;
    }

    public float getBaseGroundContourY() {
        return baseGroundContourY;
    }

    public boolean hasSolidCollision() {
        for (PolygonCollider c : colliders) {
            if (!c.isOneWay()) {
                return true;
            }
        }
        return false;
    }

    public String getMapPath() { return mapPath; }
    public float getMinX() { return minX; }
    public float getMaxX() { return maxX; }
    public float getMapWidth() { return mapWidth; }
    public float getMapHeight() { return mapHeight; }
    public float getGroundY() { return groundY; }
    public float getPlayerSpawnX() { return playerSpawnX; }
    public float getPlayerSpawnY() { return playerSpawnY; }
    public float getCheckpointSpawnX() { return checkpointSpawnX; }
    public float getCheckpointSpawnY() { return checkpointSpawnY; }
    public List<Rectangle> getVisualOneWayPlatforms() { return visualOneWayPlatforms; }
    public List<Checkpoint> getCheckpoints() { return checkpoints; }
    public List<RegionPortal> getPortals() { return portals; }
    public List<WeaponStation> getWeaponStations() { return weaponStations; }
    public List<EnemySpawn> getEnemySpawns() { return enemySpawns; }
    public UpgradeStation getUpgradeStation() { return upgradeStation; }
    public TrainingDummy getTrainingDummy() { return trainingDummy; }

    @Override
    public void dispose() {
        mapRenderer.dispose();
        tiledMap.dispose();
    }
}
