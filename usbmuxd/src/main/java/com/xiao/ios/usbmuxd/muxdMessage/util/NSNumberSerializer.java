package com.xiao.ios.usbmuxd.muxdMessage.util;

import com.dd.plist.*;
import com.google.gson.*;
import java.lang.reflect.*;

public class NSNumberSerializer implements JsonSerializer<NSNumber>, JsonDeserializer<NSNumber> {

    @Override
    public JsonElement serialize(NSNumber src, Type typeOfSrc, JsonSerializationContext context) {
        if (src.type() == NSNumber.INTEGER) {
            return new JsonPrimitive(src.intValue());
        } else if (src.type() == NSNumber.REAL) {
            return new JsonPrimitive(src.doubleValue());
        } else if (src.type() == NSNumber.BOOLEAN) {
            return new JsonPrimitive(src.boolValue());
        }
        return new JsonPrimitive(src.doubleValue());
    }

    @Override
    public NSNumber deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        JsonObject jsonObject = json.getAsJsonObject();

        int type = jsonObject.get("type").getAsInt();
        JsonElement element = jsonObject.get("doubleValue");
        if (type == NSNumber.INTEGER) {
            return new NSNumber(element.getAsInt());
        } else if (type == NSNumber.REAL) {
            return new NSNumber(element.getAsDouble());
        } else if (type == NSNumber.BOOLEAN) {
            return new NSNumber(element.getAsBoolean());
        }
        return new NSNumber(element.getAsDouble());
    }
}