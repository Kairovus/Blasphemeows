package com.Blasphemeows.teavm;

import com.Blasphemeows.Main;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;

/**
 * Launches the TeaVM/HTML5 application.
 */
public class TeaVMLauncher {
    public static void main(String[] args) {
        WebApplicationConfiguration config = new WebApplicationConfiguration("canvas");
        //// If width and height are both 0, then the app will use all available space.
        config.width = 0;
        config.height = 0;
        config.preloadListener = assetLoader -> assetLoader.loadScript("freetype.js");
        new WebApplication(new Main(), config);
    }
}
