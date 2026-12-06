package com.Blasphemeows.world;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.utils.ShortArray;

import java.util.Collections;
import java.util.List;

/**
 * Resolves 2D AABB player collision against arbitrary (convex or concave) Tiled polygons.
 * Uses axis-separated solid resolution (horizontal sweep with grounded slope/step-up, then
 * directional vertical sweep with grounded downhill slope-following) and strict top-only
 * landing for one-way platforms so jumping near platforms, terrain, or walls never latches
 * the player upward or downward onto surfaces.
 */
public class PolygonCollider {
    private static final float MAX_WALKABLE_SLOPE = 2.5f;
    private static final float LAND_EPSILON = 2.0f;
    private static final float GROUNDED_SURFACE_TOLERANCE = 4.0f;
    private static final float GROUNDED_STEP_UP = 18.5f;
    private static final float MAX_GROUNDED_STEP_UP = 24.0f;
    private static final float SKIN_X = 0.25f;
    private static final float SKIN_Y = 0.5f;
    private static final float ONE_WAY_FOOT_INSET = 2.0f;
    private static final float OVERLAP_EPSILON = 0.001f;
    private static final int SWEEP_ITERATIONS = 12;

    private final float[] vertices;
    private final float[] triangles;
    private final boolean oneWay;
    private final float minX;
    private final float maxX;
    private final float minY;
    private final float maxY;

    /**
     * @param worldVertices Flat x,y pairs in libGDX Y-up world coordinates (at least 3 vertices).
     * @param oneWay        True if the player can jump up through the underside and drop down.
     */
    public PolygonCollider(float[] worldVertices, boolean oneWay) {
        if (worldVertices == null || worldVertices.length < 6 || worldVertices.length % 2 != 0) {
            throw new IllegalArgumentException("PolygonCollider requires at least 3 x/y vertices");
        }
        this.vertices = ensureCounterClockwise(worldVertices.clone());
        this.oneWay = oneWay;

        float x0 = Float.POSITIVE_INFINITY, x1 = Float.NEGATIVE_INFINITY;
        float y0 = Float.POSITIVE_INFINITY, y1 = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < this.vertices.length; i += 2) {
            x0 = Math.min(x0, this.vertices[i]);
            x1 = Math.max(x1, this.vertices[i]);
            y0 = Math.min(y0, this.vertices[i + 1]);
            y1 = Math.max(y1, this.vertices[i + 1]);
        }
        this.minX = x0;
        this.maxX = x1;
        this.minY = y0;
        this.maxY = y1;

        ShortArray idx = new EarClippingTriangulator().computeTriangles(this.vertices);
        this.triangles = new float[idx.size * 2];
        for (int i = 0; i < idx.size; i++) {
            int vi = idx.get(i) * 2;
            this.triangles[i * 2] = this.vertices[vi];
            this.triangles[i * 2 + 1] = this.vertices[vi + 1];
        }
    }

    /** Creates a rectangular PolygonCollider in libGDX Y-up world coordinates. */
    public static PolygonCollider fromRectangle(float x, float y, float width, float height, boolean oneWay) {
        return new PolygonCollider(new float[] {
            x, y,
            x + width, y,
            x + width, y + height,
            x, y + height
        }, oneWay);
    }

    public boolean isOneWay() {
        return oneWay;
    }

    public float[] getVertices() {
        return vertices;
    }

    public float getMinX() { return minX; }
    public float getMaxX() { return maxX; }
    public float getMinY() { return minY; }
    public float getMaxY() { return maxY; }

    /** Finds the highest walkable edge surface under an entity's foot span at or below maxAllowedY. */
    public float findWalkableSurfaceY(float ex, float ew, float maxAllowedY) {
        if (ex + ew < minX - 2f || ex > maxX + 2f || minY > maxAllowedY) {
            return Float.NaN;
        }
        return getWalkableSurfaceY(ex + 4f, ex + ew - 4f, maxAllowedY);
    }

    /** Prevents grounded enemies from walking horizontally through solid vertical walls. */
    public void pushEnemyOutOfSolidWalls(Enemy enemy) {
        if (oneWay || enemy == null) {
            return;
        }
        float ex = enemy.getX();
        float ey = enemy.getY();
        float ew = enemy.getWidth();
        float eh = enemy.getHeight();
        // Raise bottom margin slightly so walkable slopes at foot level do not wall-block
        float checkY = ey + 14f;
        float checkH = Math.max(8f, eh - 14f);
        if (ex + ew < minX || ex > maxX || checkY + checkH < minY || checkY > maxY) {
            return;
        }
        for (int i = 0; i + 5 < triangles.length; i += 6) {
            float[] mtv = computeBoxTriangleMTV(
                    enemy.getX(), checkY, ew, checkH,
                    triangles[i], triangles[i + 1],
                    triangles[i + 2], triangles[i + 3],
                    triangles[i + 4], triangles[i + 5]);
            if (mtv != null && Math.abs(mtv[0]) > 0.01f && Math.abs(mtv[1]) < Math.abs(mtv[0])) {
                enemy.setX(enemy.getX() + mtv[0]);
            }
        }
    }

    /**
     * Resolves player collisions against a full list of map colliders using axis-separated
     * passes: (1) solid horizontal pass, (2) solid vertical pass, (3) one-way vertical pass.
     */
    public static boolean resolveAll(
            List<PolygonCollider> colliders,
            Player player,
            float previousX,
            float previousY) {
        if (colliders == null || colliders.isEmpty() || player == null) {
            return false;
        }

        float targetX = player.getX();
        float targetY = player.getY();
        float pw = player.getWidth();
        float ph = player.getHeight();
        float dx = targetX - previousX;
        float dy = targetY - previousY;
        boolean wasGrounded = player.wasGrounded();

        boolean anyResolved = false;

        // -----------------------------------------------------------------
        // Phase 1: Horizontal pass against solid colliders at y = previousY
        // -----------------------------------------------------------------
        float resolvedX = targetX;
        float steppedY = previousY;
        boolean steppedUp = false;
        boolean hitWall = false;

        for (int i = 0; i < colliders.size(); i++) {
            PolygonCollider c = colliders.get(i);
            if (c.oneWay || !c.overlapsHorizontalBox(resolvedX, steppedY, pw, ph)) {
                continue;
            }

            // 1A. Airborne upward jump already clears a walkable top at (resolvedX, targetY)
            if (!wasGrounded && dy > 0f) {
                float surfY = c.getWalkableSurfaceY(resolvedX + SKIN_X, resolvedX + pw - SKIN_X, targetY + 0.5f);
                if (!Float.isNaN(surfY) && targetY >= surfY - 0.5f
                        && !c.overlapsVerticalBox(resolvedX, targetY, pw, ph)) {
                    continue;
                }
            }

            // 1B. Walkable slope / low step while grounded (or seamlessly landing onto a continuous ramp from above)
            if (player.getVelocityY() <= 0f && Math.abs(dx) > 0.0001f) {
                float candidateY = Float.NaN;
                if (wasGrounded) {
                    float maxStepUp = Math.min(
                            MAX_GROUNDED_STEP_UP,
                            Math.max(GROUNDED_STEP_UP, Math.abs(dx) * MAX_WALKABLE_SLOPE + 4f));
                    float surfY = c.getWalkableSurfaceY(
                            resolvedX + SKIN_X, resolvedX + pw - SKIN_X, steppedY + maxStepUp);
                    if (!Float.isNaN(surfY) && surfY >= steppedY - 0.5f && surfY <= steppedY + maxStepUp) {
                        candidateY = surfY;
                    }
                } else {
                    float prevSurfY = c.getWalkableSurfaceY(
                            previousX + SKIN_X, previousX + pw - SKIN_X, steppedY + LAND_EPSILON);
                    if (!Float.isNaN(prevSurfY) && steppedY >= prevSurfY - LAND_EPSILON) {
                        float maxRampStep = Math.abs(dx) * MAX_WALKABLE_SLOPE + 2f;
                        float surfY = c.getWalkableSurfaceY(
                                resolvedX + SKIN_X, resolvedX + pw - SKIN_X, prevSurfY + maxRampStep);
                        if (!Float.isNaN(surfY) && surfY >= steppedY - 0.5f
                                && surfY - prevSurfY <= maxRampStep) {
                            candidateY = surfY;
                        }
                    }
                }

                if (!Float.isNaN(candidateY) && !anySolidOverlaps(colliders, resolvedX, candidateY, pw, ph)) {
                    steppedY = candidateY;
                    steppedUp = true;
                    anyResolved = true;
                    continue;
                }
            }

            // 1C. Solid wall block: resolve horizontally ONLY (never push upward onto wall tops)
            float safeX = c.resolveHorizontalSweep(previousX, resolvedX, steppedY, pw, ph);
            if (Math.abs(safeX - resolvedX) > 0.0001f) {
                resolvedX = safeX;
                hitWall = true;
                anyResolved = true;
            }
        }

        player.setX(resolvedX);
        if (hitWall) {
            player.setVelocityX(0f);
        }

        // -----------------------------------------------------------------
        // Phase 2: Vertical pass against solid colliders at x = resolvedX
        // -----------------------------------------------------------------
        boolean landedOnSolid = false;

        if (steppedUp) {
            player.setY(steppedY);
            player.setVelocityY(0f);
            player.setGrounded(true);
            player.setStandingOnOneWay(false);
            landedOnSolid = true;
        } else if (dy > 0f || player.getVelocityY() > 0f) {
            // Moving UP: only push DOWN against ceilings, never latch upward
            float resolvedY = targetY;
            boolean hitCeiling = false;

            for (int i = 0; i < colliders.size(); i++) {
                PolygonCollider c = colliders.get(i);
                if (c.oneWay || !c.overlapsVerticalBox(resolvedX, resolvedY, pw, ph)) {
                    continue;
                }
                if (!c.overlapsVerticalBox(resolvedX, previousY, pw, ph)) {
                    float safeY = c.resolveVerticalSweep(resolvedX, previousY, resolvedY, pw, ph);
                    resolvedY = Math.min(resolvedY, safeY);
                    hitCeiling = true;
                    anyResolved = true;
                } else {
                    float recoveredY = c.recoverVerticalDown(resolvedX, resolvedY, pw, ph);
                    if (recoveredY < resolvedY) {
                        resolvedY = recoveredY;
                        hitCeiling = true;
                        anyResolved = true;
                    }
                }
            }

            player.setY(resolvedY);
            if (hitCeiling) {
                player.setVelocityY(0f);
            }
        } else {
            // Moving DOWN or stationary: land strictly from above or follow slopes when grounded
            float resolvedY = targetY;

            for (int i = 0; i < colliders.size(); i++) {
                PolygonCollider c = colliders.get(i);
                if (c.oneWay) {
                    continue;
                }

                if (c.overlapsVerticalBox(resolvedX, resolvedY, pw, ph)) {
                    if (!c.overlapsVerticalBox(resolvedX, previousY, pw, ph)) {
                        float safeY = c.resolveVerticalSweep(resolvedX, previousY, resolvedY, pw, ph);
                        if (safeY > resolvedY) {
                            resolvedY = safeY;
                        }
                        landedOnSolid = true;
                        anyResolved = true;
                    } else {
                        // Already embedded at (resolvedX, previousY): prefer walkable surface within epsilon
                        float surfY = c.getWalkableSurfaceY(
                                resolvedX + SKIN_X, resolvedX + pw - SKIN_X, previousY + LAND_EPSILON);
                        if (!Float.isNaN(surfY) && surfY >= resolvedY
                                && !anySolidOverlaps(colliders, resolvedX, surfY, pw, ph)) {
                            resolvedY = surfY;
                            landedOnSolid = true;
                            anyResolved = true;
                        } else if (c.resolveEmbeddedFallback(player, resolvedX, resolvedY, pw, ph)) {
                            resolvedX = player.getX();
                            resolvedY = player.getY();
                            if (player.isGrounded()) {
                                landedOnSolid = true;
                            }
                            anyResolved = true;
                        }
                    }
                } else {
                    // Swept thin-floor guard for high downward speeds
                    float surfY = c.getWalkableSurfaceY(
                            resolvedX + SKIN_X, resolvedX + pw - SKIN_X, previousY + LAND_EPSILON);
                    if (!Float.isNaN(surfY) && previousY >= surfY - LAND_EPSILON && resolvedY <= surfY
                            && !anySolidOverlaps(colliders, resolvedX, surfY, pw, ph)) {
                        resolvedY = surfY;
                        landedOnSolid = true;
                        anyResolved = true;
                    }
                }
            }

            // Grounded downhill slope-following ONLY when already grounded before this step
            if (!landedOnSolid && wasGrounded && !player.isDroppingThroughPlatform() && Math.abs(dx) > 0.0001f) {
                float maxDrop = Math.abs(dx) * MAX_WALKABLE_SLOPE + 4f;
                float bestDownhillY = Float.NEGATIVE_INFINITY;

                for (int i = 0; i < colliders.size(); i++) {
                    PolygonCollider c = colliders.get(i);
                    if (c.oneWay) {
                        continue;
                    }
                    float prevSurfY = c.getWalkableSurfaceY(
                            previousX + SKIN_X, previousX + pw - SKIN_X,
                            previousY + GROUNDED_SURFACE_TOLERANCE);
                    if (Float.isNaN(prevSurfY) || Math.abs(previousY - prevSurfY) > GROUNDED_SURFACE_TOLERANCE) {
                        continue;
                    }
                    float curSurfY = c.getWalkableSurfaceY(
                            resolvedX + SKIN_X, resolvedX + pw - SKIN_X, previousY + 1f);
                    if (!Float.isNaN(curSurfY) && curSurfY <= resolvedY
                            && previousY - curSurfY <= maxDrop
                            && curSurfY > bestDownhillY
                            && !anySolidOverlaps(colliders, resolvedX, curSurfY, pw, ph)) {
                        bestDownhillY = curSurfY;
                    }
                }

                if (bestDownhillY > Float.NEGATIVE_INFINITY) {
                    resolvedY = bestDownhillY;
                    landedOnSolid = true;
                    anyResolved = true;
                }
            }

            player.setY(resolvedY);
            if (landedOnSolid) {
                player.setVelocityY(0f);
                player.setGrounded(true);
                player.setStandingOnOneWay(false);
            }
        }

        // -----------------------------------------------------------------
        // Phase 3: One-way platforms (vertical top-surface landing only)
        // -----------------------------------------------------------------
        if (!player.isDroppingThroughPlatform() && player.getVelocityY() <= 0f) {
            float currentY = player.getY();
            float bestOneWayY = Float.NEGATIVE_INFINITY;

            for (int i = 0; i < colliders.size(); i++) {
                PolygonCollider c = colliders.get(i);
                if (!c.oneWay) {
                    continue;
                }
                if (resolvedX + pw - ONE_WAY_FOOT_INSET <= c.minX
                        || resolvedX + ONE_WAY_FOOT_INSET >= c.maxX
                        || currentY > c.maxY + GROUNDED_SURFACE_TOLERANCE
                        || previousY < c.minY - MAX_GROUNDED_STEP_UP) {
                    continue;
                }

                float surfY = c.getWalkableSurfaceY(
                        resolvedX + ONE_WAY_FOOT_INSET,
                        resolvedX + pw - ONE_WAY_FOOT_INSET,
                        previousY + LAND_EPSILON);

                // 3A. Strict top landing: feet must have been at or above the top surface on previous frame
                if (!Float.isNaN(surfY) && previousY >= surfY - LAND_EPSILON && currentY <= surfY) {
                    if (surfY > bestOneWayY && !anySolidOverlaps(colliders, resolvedX, surfY, pw, ph)) {
                        bestOneWayY = surfY;
                    }
                    continue;
                }

                // 3B. Sloped one-way platform following ONLY when already grounded on it
                if (wasGrounded && Math.abs(dx) > 0.0001f) {
                    float prevSurfY = c.getWalkableSurfaceY(
                            previousX + ONE_WAY_FOOT_INSET,
                            previousX + pw - ONE_WAY_FOOT_INSET,
                            previousY + GROUNDED_SURFACE_TOLERANCE);
                    if (!Float.isNaN(prevSurfY)
                            && Math.abs(previousY - prevSurfY) <= GROUNDED_SURFACE_TOLERANCE) {
                        float maxSlopeStep = Math.abs(dx) * MAX_WALKABLE_SLOPE + 4f;
                        float slopedY = c.getWalkableSurfaceY(
                                resolvedX + ONE_WAY_FOOT_INSET,
                                resolvedX + pw - ONE_WAY_FOOT_INSET,
                                prevSurfY + maxSlopeStep);
                        if (!Float.isNaN(slopedY) && Math.abs(slopedY - prevSurfY) <= maxSlopeStep
                                && slopedY > bestOneWayY
                                && !anySolidOverlaps(colliders, resolvedX, slopedY, pw, ph)) {
                            bestOneWayY = slopedY;
                        }
                    }
                }
            }

            if (bestOneWayY > Float.NEGATIVE_INFINITY && (!landedOnSolid || bestOneWayY >= currentY)) {
                player.setY(bestOneWayY);
                player.setVelocityY(0f);
                player.setGrounded(true);
                player.setStandingOnOneWay(true);
                anyResolved = true;
            }
        }

        return anyResolved;
    }

    /** Resolves collision between the player and this single polygon. */
    public boolean resolveCollision(Player player, float previousX, float previousY) {
        return resolveAll(Collections.singletonList(this), player, previousX, previousY);
    }

    private static boolean anySolidOverlaps(
            List<PolygonCollider> colliders, float x, float y, float pw, float ph) {
        for (int i = 0; i < colliders.size(); i++) {
            PolygonCollider c = colliders.get(i);
            if (!c.oneWay && c.overlapsVerticalBox(x, y, pw, ph)) {
                return true;
            }
        }
        return false;
    }

    private boolean overlapsHorizontalBox(float x, float y, float pw, float ph) {
        float insetY = Math.min(SKIN_Y, ph * 0.25f);
        return overlapsBox(x, y + insetY, pw, ph - 2f * insetY);
    }

    private boolean overlapsVerticalBox(float x, float y, float pw, float ph) {
        float insetX = Math.min(SKIN_X, pw * 0.25f);
        return overlapsBox(x + insetX, y, pw - 2f * insetX, ph);
    }

    private boolean overlapsBox(float bx, float by, float bw, float bh) {
        if (bw <= 0f || bh <= 0f) {
            return false;
        }
        if (bx + bw <= minX + OVERLAP_EPSILON || bx >= maxX - OVERLAP_EPSILON
                || by + bh <= minY + OVERLAP_EPSILON || by >= maxY - OVERLAP_EPSILON) {
            return false;
        }
        for (int i = 0; i + 5 < triangles.length; i += 6) {
            if (overlapsBoxTriangle(
                    bx, by, bw, bh,
                    triangles[i], triangles[i + 1],
                    triangles[i + 2], triangles[i + 3],
                    triangles[i + 4], triangles[i + 5])) {
                return true;
            }
        }
        return false;
    }

    /** Binary-searches along X between previousX and targetX to find the farthest non-overlapping X. */
    private float resolveHorizontalSweep(float previousX, float targetX, float y, float pw, float ph) {
        if (!overlapsHorizontalBox(previousX, y, pw, ph)) {
            float lo = previousX;
            float hi = targetX;
            for (int iter = 0; iter < SWEEP_ITERATIONS; iter++) {
                float mid = (lo + hi) * 0.5f;
                if (overlapsHorizontalBox(mid, y, pw, ph)) {
                    hi = mid;
                } else {
                    lo = mid;
                }
            }
            return lo;
        }

        // Fallback if already slightly overlapping at previousX: find minimal pure-X depenetration
        float stepDir = targetX >= previousX ? -1f : 1f;
        float maxPush = pw + 4f;
        for (float dist = 0.5f; dist <= maxPush; dist += 0.5f) {
            float candidate = previousX + stepDir * dist;
            if (!overlapsHorizontalBox(candidate, y, pw, ph)) {
                return candidate;
            }
        }
        return previousX;
    }

    /** Binary-searches along Y between previousY (safe) and targetY (overlapping). */
    private float resolveVerticalSweep(float x, float previousY, float targetY, float pw, float ph) {
        float lo = previousY;
        float hi = targetY;
        for (int iter = 0; iter < SWEEP_ITERATIONS; iter++) {
            float mid = (lo + hi) * 0.5f;
            if (overlapsVerticalBox(x, mid, pw, ph)) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return lo;
    }

    /** Pushes downward only if already embedded in a ceiling while ascending. */
    private float recoverVerticalDown(float x, float y, float pw, float ph) {
        for (float dist = 0.5f; dist <= ph; dist += 0.5f) {
            if (!overlapsVerticalBox(x, y - dist, pw, ph)) {
                return y - dist;
            }
        }
        return y;
    }

    /** Safe depenetration if a spawn or external teleport leaves the player embedded inside a solid polygon. */
    private boolean resolveEmbeddedFallback(Player player, float px, float py, float pw, float ph) {
        float bestDist = Float.POSITIVE_INFINITY;
        float bestX = px;
        float bestY = py;
        boolean pushedUp = false;

        float maxSearch = Math.max(pw, ph);
        for (float dist = 1f; dist <= maxSearch; dist += 1f) {
            if (dist >= bestDist) {
                break;
            }
            if (!overlapsVerticalBox(px - dist, py, pw, ph)) {
                bestDist = dist;
                bestX = px - dist;
                bestY = py;
                pushedUp = false;
                break;
            }
            if (!overlapsVerticalBox(px + dist, py, pw, ph)) {
                bestDist = dist;
                bestX = px + dist;
                bestY = py;
                pushedUp = false;
                break;
            }
            if (!overlapsVerticalBox(px, py + dist, pw, ph)) {
                bestDist = dist;
                bestX = px;
                bestY = py + dist;
                pushedUp = true;
                break;
            }
            if (!overlapsVerticalBox(px, py - dist, pw, ph)) {
                bestDist = dist;
                bestX = px;
                bestY = py - dist;
                pushedUp = false;
                break;
            }
        }

        if (bestDist < Float.POSITIVE_INFINITY) {
            player.setX(bestX);
            player.setY(bestY);
            if (bestX != px) {
                player.setVelocityX(0f);
            }
            if (bestY != py) {
                if (pushedUp && player.getVelocityY() <= 0f) {
                    player.setVelocityY(0f);
                    player.setGrounded(true);
                } else if (!pushedUp && player.getVelocityY() > 0f) {
                    player.setVelocityY(0f);
                }
            }
            return true;
        }
        return false;
    }

    /**
     * Computes the exact maximum Y of any walkable upward-facing edge over the horizontal interval
     * [leftX, rightX] whose maximum height does not exceed {@code maxAllowedY}.
     * Requires strict horizontal overlap so standing flush against a vertical wall face never
     * counts as being on top of that wall.
     */
    private float getWalkableSurfaceY(float leftX, float rightX, float maxAllowedY) {
        if (rightX <= leftX || rightX <= minX || leftX >= maxX) {
            return Float.NaN;
        }

        float bestY = Float.NaN;
        int n = vertices.length;
        for (int i = 0; i < n; i += 2) {
            float x1 = vertices[i];
            float y1 = vertices[i + 1];
            int next = (i + 2) % n;
            float x2 = vertices[next];
            float y2 = vertices[next + 1];

            // For a CCW polygon in Y-up, upward-facing edges run right-to-left (x2 < x1)
            float dx = x2 - x1;
            if (dx >= -0.001f) {
                continue;
            }
            float slope = Math.abs((y2 - y1) / dx);
            if (slope > MAX_WALKABLE_SLOPE) {
                continue;
            }

            float lo = Math.max(leftX, x2);
            float hi = Math.min(rightX, x1);
            if (hi - lo <= 0.01f) {
                continue;
            }

            float yLo = y1 + ((lo - x1) / dx) * (y2 - y1);
            float yHi = y1 + ((hi - x1) / dx) * (y2 - y1);
            float edgeMaxY = Math.max(yLo, yHi);

            if (edgeMaxY <= maxAllowedY && (Float.isNaN(bestY) || edgeMaxY > bestY)) {
                bestY = edgeMaxY;
            }
        }
        return bestY;
    }

    /** Separating Axis Theorem boolean overlap check between an AABB and a triangle. */
    private static boolean overlapsBoxTriangle(
            float bx, float by, float bw, float bh,
            float x1, float y1, float x2, float y2, float x3, float y3) {

        float triMinX = Math.min(x1, Math.min(x2, x3));
        float triMaxX = Math.max(x1, Math.max(x2, x3));
        if (bx + bw <= triMinX + OVERLAP_EPSILON || bx >= triMaxX - OVERLAP_EPSILON) {
            return false;
        }
        float triMinY = Math.min(y1, Math.min(y2, y3));
        float triMaxY = Math.max(y1, Math.max(y2, y3));
        if (by + bh <= triMinY + OVERLAP_EPSILON || by >= triMaxY - OVERLAP_EPSILON) {
            return false;
        }

        float boxCenterX = bx + bw * 0.5f;
        float boxCenterY = by + bh * 0.5f;
        float halfW = bw * 0.5f;
        float halfH = bh * 0.5f;

        // 3 triangle edge normals (AABB X/Y axes already checked above)
        float[] axesX = { -(y2 - y1), -(y3 - y2), -(y1 - y3) };
        float[] axesY = {  (x2 - x1),  (x3 - x2),  (x1 - x3) };

        for (int a = 0; a < 3; a++) {
            float ax = axesX[a];
            float ay = axesY[a];
            float len = (float) Math.sqrt(ax * ax + ay * ay);
            if (len < 1e-6f) {
                continue;
            }
            ax /= len;
            ay /= len;

            float rBox = halfW * Math.abs(ax) + halfH * Math.abs(ay);
            float cBox = boxCenterX * ax + boxCenterY * ay;
            float boxMin = cBox - rBox;
            float boxMax = cBox + rBox;

            float p1 = x1 * ax + y1 * ay;
            float p2 = x2 * ax + y2 * ay;
            float p3 = x3 * ax + y3 * ay;
            float triMin = Math.min(p1, Math.min(p2, p3));
            float triMax = Math.max(p1, Math.max(p2, p3));

            float overlap = Math.min(boxMax, triMax) - Math.max(boxMin, triMin);
            if (overlap <= OVERLAP_EPSILON) {
                return false;
            }
        }
        return true;
    }

    /**
     * Separating Axis Theorem between an AABB and a triangle.
     * Returns the minimum translation vector {dx, dy} to push the AABB out of the triangle, or null if separated.
     */
    private static float[] computeBoxTriangleMTV(
            float bx, float by, float bw, float bh,
            float x1, float y1, float x2, float y2, float x3, float y3) {

        float minOverlap = Float.POSITIVE_INFINITY;
        float bestAxisX = 0f;
        float bestAxisY = 0f;

        // 2 AABB axes + 3 triangle edge normals
        float[] axesX = { 1f, 0f, -(y2 - y1), -(y3 - y2), -(y1 - y3) };
        float[] axesY = { 0f, 1f,  (x2 - x1),  (x3 - x2),  (x1 - x3) };

        float boxCenterX = bx + bw * 0.5f;
        float boxCenterY = by + bh * 0.5f;
        float triCenterX = (x1 + x2 + x3) / 3f;
        float triCenterY = (y1 + y2 + y3) / 3f;

        for (int a = 0; a < 5; a++) {
            float ax = axesX[a];
            float ay = axesY[a];
            float len = (float) Math.sqrt(ax * ax + ay * ay);
            if (len < 1e-6f) continue;
            ax /= len;
            ay /= len;

            // Project AABB
            float rBox = (bw * 0.5f) * Math.abs(ax) + (bh * 0.5f) * Math.abs(ay);
            float cBox = boxCenterX * ax + boxCenterY * ay;
            float boxMin = cBox - rBox;
            float boxMax = cBox + rBox;

            // Project Triangle
            float p1 = x1 * ax + y1 * ay;
            float p2 = x2 * ax + y2 * ay;
            float p3 = x3 * ax + y3 * ay;
            float triMin = Math.min(p1, Math.min(p2, p3));
            float triMax = Math.max(p1, Math.max(p2, p3));

            float overlap = Math.min(boxMax, triMax) - Math.max(boxMin, triMin);
            if (overlap <= 0.0001f) {
                return null; // Separating axis found
            }

            if (overlap < minOverlap) {
                minOverlap = overlap;
                // Ensure axis points from triangle toward box
                float dir = (boxCenterX - triCenterX) * ax + (boxCenterY - triCenterY) * ay;
                if (dir < 0f) {
                    bestAxisX = -ax;
                    bestAxisY = -ay;
                } else {
                    bestAxisX = ax;
                    bestAxisY = ay;
                }
            }
        }

        // Prefer pure vertical or pure horizontal resolution when near-axis-aligned
        if (Math.abs(bestAxisX) > Math.abs(bestAxisY) * 2f) {
            return new float[] { Math.signum(bestAxisX) * minOverlap, 0f };
        }
        if (Math.abs(bestAxisY) > Math.abs(bestAxisX) * 2f) {
            return new float[] { 0f, Math.signum(bestAxisY) * minOverlap };
        }
        return new float[] { bestAxisX * minOverlap, bestAxisY * minOverlap };
    }

    private static float[] ensureCounterClockwise(float[] pts) {
        double area = 0.0;
        int n = pts.length;
        for (int i = 0; i < n; i += 2) {
            int next = (i + 2) % n;
            area += (double) pts[i] * pts[next + 1] - (double) pts[next] * pts[i + 1];
        }
        if (area < 0.0) {
            for (int i = 0, j = n - 2; i < j; i += 2, j -= 2) {
                float tx = pts[i];
                float ty = pts[i + 1];
                pts[i] = pts[j];
                pts[i + 1] = pts[j + 1];
                pts[j] = tx;
                pts[j + 1] = ty;
            }
        }
        return pts;
    }
}
