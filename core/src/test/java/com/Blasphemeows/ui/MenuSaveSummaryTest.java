package com.Blasphemeows.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.core.SaveData;
import com.Blasphemeows.net.ApiClient;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.HttpStatus;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MenuSaveSummaryTest {
    private Application previousApp;
    private Net previousNet;

    @AfterEach
    void tearDown() {
        if (previousApp != null || previousNet != null) {
            Gdx.app = previousApp;
            Gdx.net = previousNet;
        }
    }

    @Test
    void formatsNoSaveDefaultsCleanly() {
        assertEquals("Checkpoint: None", MenuSaveSummary.formatCheckpoint(false, null));
        assertEquals("Level: --", MenuSaveSummary.formatLevel(false, null));
        assertEquals("Progression: 0% (0/4 Regions)", MenuSaveSummary.formatProgression(false, null));

        SaveData nonNull = new SaveData();
        nonNull.level = 5;
        assertEquals("Checkpoint: None", MenuSaveSummary.formatCheckpoint(false, nonNull));
        assertEquals("Level: --", MenuSaveSummary.formatLevel(false, nonNull));
        assertEquals("Progression: 0% (0/4 Regions)", MenuSaveSummary.formatProgression(false, nonNull));
        assertEquals(0, MenuSaveSummary.computeProgressionPercent(false, nonNull));
    }

    @Test
    void prefersContinueCheckpointRegionOverLastCheckpointRegion() {
        SaveData save = new SaveData();
        save.lastCheckpointRegion = "TUTORIAL_HUB";
        save.continueCheckpointRegion = "ASHEN_FOUNDRY";

        assertEquals("Checkpoint: Ashen Foundry", MenuSaveSummary.formatCheckpoint(true, save));

        save.continueCheckpointRegion = "   ";
        assertEquals("Checkpoint: Sanctuary Grounds", MenuSaveSummary.formatCheckpoint(true, save));

        save.lastCheckpointRegion = "FORGOTTEN_TEMPLE";
        assertEquals("Checkpoint: Forgotten Temple", MenuSaveSummary.formatCheckpoint(true, save));

        save.lastCheckpointRegion = "OVERGROWN_SPIRE";
        assertEquals("Checkpoint: Overgrown Spire", MenuSaveSummary.formatCheckpoint(true, save));

        save.lastCheckpointRegion = "HOLLOW_ALTARS";
        assertEquals("Checkpoint: Hollow Altars", MenuSaveSummary.formatCheckpoint(true, save));
    }

    @Test
    void formatsLevelClampedToAtLeastOne() {
        SaveData save = new SaveData();
        save.level = 0;
        assertEquals("Level: 1", MenuSaveSummary.formatLevel(true, save));

        save.level = 12;
        assertEquals("Level: 12", MenuSaveSummary.formatLevel(true, save));
    }

    @Test
    void computesProgressionAcrossZeroToFourRegionsIgnoringHubAndDuplicates() {
        SaveData save = new SaveData();
        assertEquals("Progression: 0% (0/4 Regions)", MenuSaveSummary.formatProgression(true, save));

        save.completedRegions = Arrays.asList("TUTORIAL_HUB", "forgotten_temple", "FORGOTTEN_TEMPLE", "", null);
        assertEquals(1, MenuSaveSummary.computeCompletedRegionCount(save));
        assertEquals(25, MenuSaveSummary.computeProgressionPercent(true, save));
        assertEquals("Progression: 25% (1/4 Regions)", MenuSaveSummary.formatProgression(true, save));

        save.completedRegions = Arrays.asList("FORGOTTEN_TEMPLE", "ASHEN_FOUNDRY");
        assertEquals("Progression: 50% (2/4 Regions)", MenuSaveSummary.formatProgression(true, save));

        save.completedRegions = Arrays.asList("FORGOTTEN_TEMPLE", "ASHEN_FOUNDRY", "OVERGROWN_SPIRE");
        assertEquals("Progression: 75% (3/4 Regions)", MenuSaveSummary.formatProgression(true, save));

        save.completedRegions = Arrays.asList(
                "TUTORIAL_HUB", "FORGOTTEN_TEMPLE", "ASHEN_FOUNDRY", "OVERGROWN_SPIRE", "HOLLOW_ALTARS");
        assertEquals("Progression: 100% (4/4 Regions)", MenuSaveSummary.formatProgression(true, save));
    }

    @Test
    void neverProducesGlyphsMissingFromSaltblackCombatFont() {
        SaveData save = new SaveData();
        save.level = 7;
        save.continueCheckpointRegion = "OVERGROWN_SPIRE";
        save.completedRegions = Collections.singletonList("FORGOTTEN_TEMPLE");

        List<String> outputs = Arrays.asList(
                MenuSaveSummary.formatCheckpoint(false, null),
                MenuSaveSummary.formatLevel(false, null),
                MenuSaveSummary.formatProgression(false, null),
                MenuSaveSummary.formatCheckpoint(true, save),
                MenuSaveSummary.formatLevel(true, save),
                MenuSaveSummary.formatProgression(true, save)
        );

        for (String out : outputs) {
            assertFalse(out.contains("|"), "Output must not contain '|': " + out);
            assertFalse(out.contains("`"), "Output must not contain '`': " + out);
        }
    }

    @Test
    void apiClientCheckConnectivityReportsConnectedAndFailures() {
        previousApp = Gdx.app;
        previousNet = Gdx.net;

        Gdx.app = (Application) Proxy.newProxyInstance(
                Application.class.getClassLoader(),
                new Class<?>[]{Application.class},
                (proxy, method, args) -> {
                    if ("postRunnable".equals(method.getName())) {
                        ((Runnable) args[0]).run();
                    }
                    return null;
                });

        final AtomicReference<String> requestedUrl = new AtomicReference<String>();
        final AtomicBoolean shouldSucceed = new AtomicBoolean(true);
        final AtomicBoolean shouldThrow = new AtomicBoolean(false);

        Gdx.net = (Net) Proxy.newProxyInstance(
                Net.class.getClassLoader(),
                new Class<?>[]{Net.class},
                (proxy, method, args) -> {
                    if ("sendHttpRequest".equals(method.getName())) {
                        Net.HttpRequest req = (Net.HttpRequest) args[0];
                        Net.HttpResponseListener listener = (Net.HttpResponseListener) args[1];
                        requestedUrl.set(req.getUrl());
                        if (shouldThrow.get()) {
                            listener.failed(new RuntimeException("Connection refused"));
                        } else if (shouldSucceed.get()) {
                            listener.handleHttpResponse(httpResponse(200, "[]"));
                        } else {
                            listener.handleHttpResponse(httpResponse(500, "{\"message\":\"Server error\"}"));
                        }
                    }
                    return null;
                });

        AtomicBoolean connectedRef = new AtomicBoolean(false);
        AtomicReference<String> detailRef = new AtomicReference<String>();

        ApiClient.getInstance().checkConnectivity((connected, detail) -> {
            connectedRef.set(connected);
            detailRef.set(detail);
        });
        assertTrue(connectedRef.get());
        assertNull(detailRef.get());
        assertTrue(requestedUrl.get().endsWith("/api/leaderboard?limit=1"));

        shouldSucceed.set(false);
        ApiClient.getInstance().checkConnectivity((connected, detail) -> {
            connectedRef.set(connected);
            detailRef.set(detail);
        });
        assertFalse(connectedRef.get());
        assertEquals("Server error", detailRef.get());

        shouldThrow.set(true);
        ApiClient.getInstance().checkConnectivity((connected, detail) -> {
            connectedRef.set(connected);
            detailRef.set(detail);
        });
        assertFalse(connectedRef.get());
        assertEquals("Connection refused", detailRef.get());
    }

    private static Net.HttpResponse httpResponse(final int statusCode, final String body) {
        return new Net.HttpResponse() {
            @Override public byte[] getResult() { return body.getBytes(); }
            @Override public String getResultAsString() { return body; }
            @Override public java.io.InputStream getResultAsStream() { return null; }
            @Override public HttpStatus getStatus() { return new HttpStatus(statusCode); }
            @Override public String getHeader(String name) { return null; }
            @Override public Map<String, List<String>> getHeaders() { return Map.of(); }
        };
    }
}
