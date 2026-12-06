package com.xiao.ios.usbmuxd.muxdMessage.util;

import com.dd.plist.*;
import com.google.gson.*;

import java.lang.reflect.*;
import java.util.Base64;

public class NSDataSerializer implements JsonSerializer<NSData>, JsonDeserializer<NSData> {

    @Override
    public JsonElement serialize(NSData src, Type typeOfSrc, JsonSerializationContext context) {
        String base64String = Base64.getEncoder().encodeToString(src.bytes());
        return new JsonPrimitive(base64String);
    }

    @Override
    public NSData deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        JsonObject jsonObject = json.getAsJsonObject();
        String content = jsonObject.getAsString();
        byte[] bytes = Base64.getDecoder().decode(content);
        return new NSData(bytes);
    }
}
