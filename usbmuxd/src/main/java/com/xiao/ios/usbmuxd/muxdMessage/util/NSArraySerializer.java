package com.xiao.ios.usbmuxd.muxdMessage.util;

import com.dd.plist.NSArray;
import com.dd.plist.NSObject;
import com.google.gson.*;
import java.lang.reflect.Type;

public class NSArraySerializer implements JsonSerializer<NSArray>, JsonDeserializer<NSArray> {

    @Override
    public NSArray deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {

        NSArray array = new NSArray();
//        return new NSArray(jsonElement.getAsJsonArray());
        for (JsonElement o : jsonElement.getAsJsonArray()) {
            NSObject obj = NSObject.fromJavaObject(o);
//            array.
        }
        return null;
    }

    @Override
    public JsonElement serialize(NSArray nsArray, Type type, JsonSerializationContext jsonSerializationContext) {
//        JsonArray array = new JsonArray();
//        ArrayList<Object> list = new ArrayList<>();
//        for (NSObject obj : nsArray.getArray()) {
//            list.add(obj.toJavaObject());
//        }
//        array.addAll(list);
//        return array;
        return null;
    }
    
}

//    @Override
//    public JsonElement serialize(NSString src, Type typeOfSrc, JsonSerializationContext context) {
//
//        return new JsonPrimitive(src.toString());
//    }
//
//    @Override
//    public NSString deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
//        JsonObject jsonObject = json.getAsJsonObject();
//        String content = jsonObject.get("content").getAsString();
//        return (NSString) NSString.fromJavaObject(content);
//    }
