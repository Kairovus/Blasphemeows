package com.Blasphemeows.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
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

        Layer(Texture texture, float parallaxX, float parallaxY, float offsetX, boolean clampTop) {
            this.texture = texture;
            this.parallaxX = parallaxX;
            this.parallaxY = parallaxY;
            this.offsetX = offsetX;
            this.clampTop = clampTop;
        }
    }

    private final List<Layer> layers = new ArrayList<Layer>();
    private final float groundLineFraction;
    private final float minDrawHeight;

    public ParallaxBackground(float groundLineFraction, float minDrawHeight) {
        this.groundLineFraction = groundLineFraction;
        this.minDrawHeight = minDrawHeight;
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
        Texture texture = new Texture(handle);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        layers.add(new Layer(texture, parallaxX, parallaxY, offsetX, clampTop));
        return this;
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
        float camTop = camera.position.y + viewportH / 2f;

        float restCamY = groundY + viewportH * 0.195f;
        float deltaCamY = camera.position.y - restCamY;

        float drawHeight = Math.max(minDrawHeight, viewportH * 0.88f);
        float baseY = groundY - drawHeight * groundLineFraction;

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setColor(Color.WHITE);

        for (Layer layer : layers) {
            Texture tex = layer.texture;
            float aspect = (float) tex.getWidth() / (float) tex.getHeight();
            float tileWidth = drawHeight * aspect;

            float drawY = baseY + deltaCamY * (1f - layer.parallaxY);
            if (layer.clampTop && drawY + drawHeight < camTop) {
                drawY = camTop - drawHeight;
            }

            float originX = camera.position.x * (1f - layer.parallaxX) + layer.offsetX;
            float firstTile = (float) Math.floor((camLeft - originX) / tileWidth);
            float startX = originX + firstTile * tileWidth;

            for (float x = startX; x < camRight; x += tileWidth) {
                batch.draw(tex, x, drawY, tileWidth, drawHeight);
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
    }
}
