package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.xiao.ios.usbmuxd.muxdMessage.util.BytesSerializer;
import com.xiao.ios.usbmuxd.muxdMessage.util.NSNumberSerializer;
import com.xiao.ios.usbmuxd.muxdMessage.util.NSStringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.text.ParseException;

public class MessageParser {

    public final static Gson gson = new GsonBuilder()
            .registerTypeAdapter(NSNumber.class, new NSNumberSerializer())
            .registerTypeAdapter(NSString.class, new NSStringSerializer())
            .registerTypeAdapter(Byte[].class, new BytesSerializer())
            .create();

    private static final Logger logger = LoggerFactory.getLogger(MessageParser.class.getName());

    public <T> T parseMessagePlistBytes(byte[] bytes, Class<T> classOfT) {
        try {
            NSDictionary object = (NSDictionary) PropertyListParser.parse(bytes);
            Object obj = object.toJavaObject(); // to java HashMap first
            String json2 = gson.toJson(obj);
            return gson.fromJson(json2, classOfT);
        } catch (IOException | PropertyListFormatException | ParseException | ParserConfigurationException | SAXException e) { // ignore
        }
        return null;
    }
}
