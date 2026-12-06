package com.xiao.ios.usbmuxd.muxdMessage.util;

import com.dd.plist.*;
import com.google.gson.*;

import java.lang.reflect.*;

public class NSStringSerializer implements JsonSerializer<NSString>, JsonDeserializer<NSString> {

    @Override
    public JsonElement serialize(NSString src, Type typeOfSrc, JsonSerializationContext context) {
        return new JsonPrimitive(src.toString());
    }

    @Override
    public NSString deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        JsonObject jsonObject = json.getAsJsonObject();
        String content = jsonObject.get("content").getAsString();
        return (NSString) NSObject.fromJavaObject(content);
    }
}
