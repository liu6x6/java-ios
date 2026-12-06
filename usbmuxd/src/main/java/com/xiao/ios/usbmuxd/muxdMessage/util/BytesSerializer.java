package com.xiao.ios.usbmuxd.muxdMessage.util;

import com.google.gson.*;

import java.lang.reflect.*;

public class BytesSerializer implements JsonSerializer<Byte[]>, JsonDeserializer<Byte[]> {

    @Override
    public Byte[] deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        return new Byte[0];
    }

    @Override
    public JsonElement serialize(Byte[] src, Type typeOfSrc, JsonSerializationContext context) {
        return new JsonPrimitive("1");
    }
}
