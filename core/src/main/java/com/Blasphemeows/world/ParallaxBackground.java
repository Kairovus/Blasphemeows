package com.Blasphemeows.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-layer 2D side-scrolling parallax background renderer.
 * Draws back-to-front layers with horizontal tiling and subtle vertical parallax
 * aligned to the region's walkable ground plane.
 */
public class ParallaxBackground implements Disposable {
    private static class Layer {
        final Texture texture;
        final float parallaxX;
        final float parallaxY;
        final float offsetX;
        final boolean clampTop;
        final boolean opaqueTop;
        final boolean opaqueBottom;

        Layer(Texture texture, float parallaxX, float parallaxY, float offsetX,
                boolean clampTop, boolean opaqueTop, boolean opaqueBottom) {
            this.texture = texture;
            this.parallaxX = parallaxX;
            this.parallaxY = parallaxY;
            this.offsetX = offsetX;
            this.clampTop = clampTop;
            this.opaqueTop = opaqueTop;
            this.opaqueBottom = opaqueBottom;
        }
    }

    private final List<Layer> layers = new ArrayList<Layer>();
    private final float groundLineFraction;
    private final float minDrawHeight;
    private Color groundFillColor;
    private Color groundRimColor;
    private Texture solidPixel;

    public ParallaxBackground(float groundLineFraction, float minDrawHeight) {
        this.groundLineFraction = groundLineFraction;
        this.minDrawHeight = minDrawHeight;
    }

    public ParallaxBackground setGroundFillColors(Color fillColor, Color rimColor) {
        this.groundFillColor = fillColor != null ? new Color(fillColor) : null;
        this.groundRimColor = rimColor != null ? new Color(rimColor) : null;
        return this;
    }

    public ParallaxBackground addLayer(String internalPath, float parallaxX, float parallaxY, float offsetX, boolean clampTop) {
        if (Gdx.files == null) {
            return this;
        }
        FileHandle handle = Gdx.files.internal(internalPath);
        if (!handle.exists()) {
            Gdx.app.error("ParallaxBackground", "Missing parallax texture: " + internalPath);
            return this;
        }
        Pixmap pixmap = new Pixmap(handle);
        boolean opaqueTop = hasOpaqueRow(pixmap, 0);
        boolean opaqueBottom = hasOpaqueRow(pixmap, pixmap.getHeight() - 1);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        layers.add(new Layer(texture, parallaxX, parallaxY, offsetX, clampTop, opaqueTop, opaqueBottom));
        return this;
    }

    private static boolean hasOpaqueRow(Pixmap pixmap, int y) {
        int width = pixmap.getWidth();
        int step = Math.max(1, width / 32);
        int opaqueCount = 0;
        for (int x = 0; x < width; x += step) {
            if ((pixmap.getPixel(x, y) & 0xff) > 20) {
                opaqueCount++;
                if (opaqueCount >= 4) {
                    return true;
                }
            }
        }
        return false;
    }

    private void ensureSolidPixel() {
        if (solidPixel != null) {
            return;
        }
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        solidPixel = new Texture(pm);
        pm.dispose();
    }

    public boolean hasLayers() {
        return !layers.isEmpty();
    }

    public void render(SpriteBatch batch, OrthographicCamera camera, float groundY) {
        if (layers.isEmpty()) {
            return;
        }

        float viewportW = camera.viewportWidth;
        float viewportH = camera.viewportHeight;
        float camLeft = camera.position.x - viewportW / 2f;
        float camRight = camera.position.x + viewportW / 2f;
        float camBottom = camera.position.y - viewportH / 2f;
        float camTop = camera.position.y + viewportH / 2f;

        float restCamY = groundY + viewportH * 0.195f;
        float deltaCamY = camera.position.y - restCamY;

        float drawHeight = Math.max(minDrawHeight, viewportH * 1.08f);
        float baseY = groundY - drawHeight * groundLineFraction;

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setColor(Color.WHITE);

        for (int i = 0; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            Texture tex = layer.texture;
            float aspect = (float) tex.getWidth() / (float) tex.getHeight();
            float tileWidth = drawHeight * aspect;

            float drawY = baseY + deltaCamY * (1f - layer.parallaxY);
            if (layer.clampTop) {
                if (drawY + drawHeight < camTop) {
                    drawY = camTop - drawHeight;
                }
                if (drawY > camBottom) {
                    drawY = camBottom;
                }
            }

            float originX = camera.position.x * (1f - layer.parallaxX) + layer.offsetX;
            float firstTile = (float) Math.floor((camLeft - originX) / tileWidth);
            float startX = originX + firstTile * tileWidth;

            batch.setColor(Color.WHITE);
            for (float x = startX; x < camRight; x += tileWidth) {
                batch.draw(tex, x, drawY, tileWidth, drawHeight);
                if (!layer.clampTop && layer.opaqueTop && drawY + drawHeight < camTop) {
                    float extTopH = (camTop - (drawY + drawHeight)) + 2f;
                    batch.draw(tex, x, drawY + drawHeight - 1f, tileWidth, extTopH,
                            0, 0, tex.getWidth(), 2, false, false);
                }
                if (!layer.clampTop && layer.opaqueBottom && drawY > camBottom) {
                    float extBotH = (drawY - camBottom) + 1f;
                    batch.draw(tex, x, camBottom, tileWidth, extBotH,
                            0, tex.getHeight() - 2, tex.getWidth(), 2, false, false);
                }
            }

            if (!layer.clampTop && layer.opaqueBottom && drawY > camBottom
                    && i == layers.size() - 1 && groundFillColor != null) {
                ensureSolidPixel();
                float stripW = (camRight - camLeft) + 4f;
                float stripH = (drawY - camBottom) + 4f;
                batch.setColor(groundFillColor);
                batch.draw(solidPixel, camLeft - 2f, camBottom, stripW, stripH);
                if (groundRimColor != null) {
                    batch.setColor(groundRimColor);
                    batch.draw(solidPixel, camLeft - 2f, drawY + 1f, stripW, 3f);
                }
                batch.setColor(Color.WHITE);
            }
        }

        batch.end();
    }

    @Override
    public void dispose() {
        for (Layer layer : layers) {
            if (layer.texture != null) {
                layer.texture.dispose();
            }
        }
        layers.clear();
        if (solidPixel != null) {
            solidPixel.dispose();
            solidPixel = null;
        }
    }
}
