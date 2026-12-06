package com.Blasphemeows.ui;

import com.Blasphemeows.core.SaveData;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Formats saved checkpoint, level, and campaign progression for the Main Menu.
 * Pure Java-8-compatible helpers free of OpenGL dependencies for unit testing.
 * Avoids characters missing from Saltblackcombat-Regular.ttf (such as '|' and '`').
 */
public final class MenuSaveSummary {
    public static final int TOTAL_CAMPAIGN_REGIONS = 4;

    private MenuSaveSummary() {}

    /** Formats the active checkpoint region label for display beneath the logo. */
    public static String formatCheckpoint(boolean hasSave, SaveData save) {
        if (!hasSave || save == null) {
            return "Checkpoint: None";
        }
        String regionKey = save.continueCheckpointRegion;
        if (isBlank(regionKey)) {
            regionKey = save.lastCheckpointRegion;
        }
        if (isBlank(regionKey)) {
            return "Checkpoint: Sanctuary Grounds";
        }
        return "Checkpoint: " + formatRegionName(regionKey);
    }

    /** Formats the saved player level for display beneath the logo. */
    public static String formatLevel(boolean hasSave, SaveData save) {
        if (!hasSave || save == null) {
            return "Level: --";
        }
        return "Level: " + Math.max(1, save.level);
    }

    /** Counts distinct valid campaign regions completed (excluding TUTORIAL_HUB). */
    public static int computeCompletedRegionCount(SaveData save) {
        if (save == null || save.completedRegions == null || save.completedRegions.isEmpty()) {
            return 0;
        }
        Set<String> uniqueRegions = new HashSet<String>();
        for (String entry : save.completedRegions) {
            if (isBlank(entry)) {
                continue;
            }
            String normalized = entry.trim().toUpperCase(Locale.ROOT);
            if ("FORGOTTEN_TEMPLE".equals(normalized)
                    || "ASHEN_FOUNDRY".equals(normalized)
                    || "OVERGROWN_SPIRE".equals(normalized)
                    || "HOLLOW_ALTARS".equals(normalized)) {
                uniqueRegions.add(normalized);
            }
        }
        return uniqueRegions.size();
    }

    /** Computes whole-number campaign progression percentage (0..100). */
    public static int computeProgressionPercent(boolean hasSave, SaveData save) {
        if (!hasSave || save == null) {
            return 0;
        }
        return (computeCompletedRegionCount(save) * 100) / TOTAL_CAMPAIGN_REGIONS;
    }

    /** Formats campaign progression percentage and region count for display beneath the logo. */
    public static String formatProgression(boolean hasSave, SaveData save) {
        if (!hasSave || save == null) {
            return "Progression: 0% (0/4 Regions)";
        }
        int count = computeCompletedRegionCount(save);
        int percent = computeProgressionPercent(true, save);
        return "Progression: " + percent + "% (" + count + "/" + TOTAL_CAMPAIGN_REGIONS + " Regions)";
    }

    private static String formatRegionName(String raw) {
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("TUTORIAL_HUB".equals(normalized)) {
            return "Sanctuary Grounds";
        }
        if ("FORGOTTEN_TEMPLE".equals(normalized)) {
            return "Forgotten Temple";
        }
        if ("ASHEN_FOUNDRY".equals(normalized)) {
            return "Ashen Foundry";
        }
        if ("OVERGROWN_SPIRE".equals(normalized)) {
            return "Overgrown Spire";
        }
        if ("HOLLOW_ALTARS".equals(normalized)) {
            return "Hollow Altars";
        }
        return titleCaseWords(raw.trim().replace('_', ' '));
    }

    private static String titleCaseWords(String text) {
        String[] parts = text.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            String lower = part.toLowerCase(Locale.ROOT);
            sb.append(Character.toUpperCase(lower.charAt(0)));
            if (lower.length() > 1) {
                sb.append(lower.substring(1));
            }
        }
        return sb.length() > 0 ? sb.toString() : "Sanctuary Grounds";
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
