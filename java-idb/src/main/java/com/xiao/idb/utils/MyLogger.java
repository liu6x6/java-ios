package com.xiao.idb.utils;

import org.fusesource.jansi.Ansi;
import org.fusesource.jansi.AnsiConsole;

public class MyLogger {

    static {
        // Initialize ANSI Console
        AnsiConsole.systemInstall();
    }

    public static void logInfoWithoutNewLine(String message) {
        System.out.print(Ansi.ansi().fg(Ansi.Color.GREEN).a(message).reset());
    }

    public static void logInfoBoldWithoutNewLine(String message) {
        System.out.print(
                Ansi.ansi().
                fg(Ansi.Color.GREEN)
                .a(Ansi.Attribute.INTENSITY_BOLD)
                .a(message)
                .reset()
        );
    }

    public static void logInfo(String message) {
        System.out.println(Ansi.ansi().fg(Ansi.Color.GREEN).a(message).reset());
    }

    public static void logWarning(String message) {
        System.out.println(Ansi.ansi().fg(Ansi.Color.YELLOW).a(message).reset());
    }

    public static void logError(String message) {
        System.out.println(Ansi.ansi().fg(Ansi.Color.RED).a(message).reset());
    }

    public static void logJson(String json) {
        System.out.println(Ansi.ansi().fg(Ansi.Color.BLUE).a(json).reset());
    }

    public static void logDebug(String message) {
        System.out.println(Ansi.ansi().fg(Ansi.Color.CYAN).a("[DEBUG] " + message).reset());
    }

    public static void cleanup() {
        AnsiConsole.systemUninstall();
    }
}