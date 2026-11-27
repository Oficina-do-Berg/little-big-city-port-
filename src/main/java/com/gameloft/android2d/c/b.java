package com.gameloft.android2d.c;

import com.gameloft.android.GAND.GloftLCEF.S800x480.s;

public final class b {
    private static volatile String currentText = "";
    private static volatile boolean inputActive = false;

    private b() {
    }

    public static void rm() {
        // Keep previously typed digits if user re-clicks the box, or start empty
        if (currentText == null || "0".equals(currentText)) {
            currentText = "";
        }
        inputActive = true;
    }

    public static String rn() {
        return currentText.isEmpty() ? "0" : currentText;
    }

    public static boolean isInputActive() {
        return inputActive;
    }

    public static void onDigitOrChar(char c) {
        if (!inputActive) return;
        if (Character.isDigit(c)) {
            if (currentText.length() >= 2) {
                currentText = String.valueOf(c);
            } else {
                currentText = currentText + c;
            }
            syncToGame();
        }
    }

    public static void onBackspace() {
        if (!inputActive) return;
        if (!currentText.isEmpty()) {
            currentText = currentText.substring(0, currentText.length() - 1);
            syncToGame();
        }
    }

    public static void onConfirm() {
        if (!inputActive) return;
        syncToGame();
        inputActive = false;
    }

    public static void onCancel() {
        if (!inputActive) return;
        inputActive = false;
        try {
            s.k(4);
        } catch (Throwable ignored) {
        }
    }

    public static void closeOnClickOutside() {
        if (inputActive) {
            syncToGame();
            inputActive = false;
        }
    }

    private static void syncToGame() {
        try {
            s.k(66); // Updates s.Ap live on screen immediately as digits are typed!
        } catch (Throwable ignored) {
        }
    }
}
