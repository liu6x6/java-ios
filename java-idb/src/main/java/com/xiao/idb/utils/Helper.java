package com.xiao.idb.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.List;
import java.util.Map;

public class Helper {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Converts and logs a Map to JSON format.
     *
     * @param map The Map to print.
     */
    public static void printMap(Map<String, Object> map) {
        try {
            String json = GSON.toJson(map);
            MyLogger.logJson(json);
        } catch (Exception e) {
            MyLogger.logError("Error converting Map to JSON: " + e.getMessage());
        }
    }

    /**
     * Converts and logs a List to JSON format.
     *
     * @param list The List to print.
     */
    public static void printList(List<Object> list) {
        try {
            String json = GSON.toJson(list);
            MyLogger.logJson(json);
        } catch (Exception e) {
            MyLogger.logError("Error converting List to JSON: " + e.getMessage());
        }
    }
}