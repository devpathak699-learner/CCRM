package edu.ccrm.gui.views;

import edu.ccrm.gui.theme.Theme;

import java.awt.Color;

/** Colour pairs {background, foreground} for status, grade and semester badges. */
final class Badges {

    private Badges() {
    }

    static Color[] status(Object value) {
        return "ACTIVE".equals(String.valueOf(value))
                ? new Color[]{Theme.SUCCESS_LIGHT, Theme.SUCCESS}
                : new Color[]{Theme.LAVENDER, Theme.INK_MUTED};
    }

    static Color[] grade(Object value) {
        switch (String.valueOf(value)) {
            case "S":
            case "A":
                return new Color[]{Theme.SUCCESS_LIGHT, Theme.SUCCESS};
            case "B":
            case "C":
                return new Color[]{Theme.POWDER_BLUE_LIGHT, Theme.POWDER_BLUE_DEEP.darker()};
            case "D":
                return new Color[]{Theme.PEACH_LIGHT, Theme.PEACH_DEEP};
            case "F":
                return new Color[]{Theme.DANGER_LIGHT, Theme.DANGER};
            default:
                return new Color[]{Theme.LAVENDER, Theme.INK_MUTED};
        }
    }

    static Color[] semester(Object value) {
        switch (String.valueOf(value)) {
            case "FALL":
                return new Color[]{Theme.PEACH_LIGHT, Theme.PEACH_DEEP};
            case "SPRING":
                return new Color[]{Theme.SUCCESS_LIGHT, Theme.SUCCESS};
            default:
                return new Color[]{Theme.POWDER_BLUE_LIGHT, Theme.POWDER_BLUE_DEEP.darker()};
        }
    }
}
