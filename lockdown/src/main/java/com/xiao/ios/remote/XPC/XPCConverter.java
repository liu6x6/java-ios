package com.xiao.ios.remote.XPC;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.time.Instant;

public class XPCConverter {

    private static final Logger logger = LoggerFactory.getLogger(XPCConverter.class);
    private XPCConverter() {
        throw new IllegalStateException("Utility class");
    }

    public static Map<String, XPCObject> toXPCObjectMap(Map<String, Object> input) {
        Map<String, XPCObject> result = new HashMap<>();

        for (Map.Entry<String, Object> entry : input.entrySet()) {
            XPCObject xpcObject = objectToXPCObject(entry.getValue());
            if (xpcObject != null) {
                result.put(entry.getKey(), xpcObject);
            }
        }

        return result;
    }

    public static Map<String, Object> toObjectMap(Map<String, XPCObject> input) {
        Map<String, Object> result = new HashMap<>();

        for (Map.Entry<String, XPCObject> entry : input.entrySet()) {
            Object obj = xpcObjectToObject(entry.getValue());
            if (obj != null) {
                result.put(entry.getKey(), obj);
            }
        }

        return result;
    }

    public static XPCDictionary toXPCDictionary(Map<String, Object> input) {
        Map<String, XPCObject> xpcMap = new HashMap<>();
        for (Map.Entry<String, Object> entry : input.entrySet()) {
            XPCObject xpcObject = objectToXPCObject(entry.getValue());
            if (xpcObject != null) {
                xpcMap.put(entry.getKey(), xpcObject);
            }
        }
        return new XPCDictionary(xpcMap);
    }

    public static Map<String, Object> convertToMap(XPCDictionary xpcDictionary) {
        Map<String, XPCObject> xpcMap = xpcDictionary.value();
        Map<String, Object> resultMap = new HashMap<>();

        for (Map.Entry<String, XPCObject> entry : xpcMap.entrySet()) {
            String key = entry.getKey();
            XPCObject xpcObject = entry.getValue();

            // Convert the XPCObject to Java Object
            Object value = xpcObjectToObject(xpcObject);
            resultMap.put(key, value);
        }

        return resultMap;
    }

    private static XPCObject objectToXPCObject(Object obj) {
        if (obj instanceof Instant instantObj) {
            return new XPCDate(instantObj);
        } else if (obj instanceof Boolean booleanObj) {
            return new XPCBool(booleanObj);
        } else if (obj instanceof byte[] bytesObj) {
            return new XPCData(bytesObj);
        } else if (obj instanceof Double doubleObj) {
            return new XPCDouble(doubleObj);
        } else if (obj instanceof Integer integerObj) {
            return new XPCInt64(integerObj);
        } else if (obj instanceof Long longObj) {
            return new XPCUInt64(longObj);
        } else if (obj instanceof String stringObj) {
            return new XPCString(stringObj);
        } else if (obj instanceof UUID idObj) {
            return new XPCUUID(idObj);
        } else if (obj instanceof List<?> listObj) {
            List<XPCObject> xpcList = new ArrayList<>();
            for (Object item : listObj) {
                XPCObject xpcItem = objectToXPCObject(item);
                if (xpcItem != null) {
                    xpcList.add(xpcItem);
                }
            }
            return new XPCArray(xpcList);
        } else if (obj instanceof Map) {
            Map<String, XPCObject> xpcMap = new HashMap<>();
            for (Map.Entry<?, ?> item : ((Map<?, ?>) obj).entrySet()) {
                if (item.getKey() instanceof String) {
                    XPCObject xpcValue = objectToXPCObject(item.getValue());
                    if (xpcValue != null) {
                        xpcMap.put((String) item.getKey(), xpcValue);
                    }
                }
            }
            return new XPCDictionary(xpcMap);
        } else if (obj == null || obj instanceof XPCNull){
            return new XPCNull();
        }

        else {
            // unknown type?
            logger.error("unknown type of class, could not turn it to XPC type");
        }
        return null;
    }

    private static Object xpcObjectToObject(XPCObject xpcObject) {
        if (xpcObject instanceof XPCDate dateObj) {
            return dateObj.value();
        } else if (xpcObject instanceof XPCBool boolObj) {
            return boolObj.value();
        } else if (xpcObject instanceof XPCData dataObj) {
            return dataObj.value();
        } else if (xpcObject instanceof XPCDouble doubleObj) {
            return doubleObj.value();
        } else if (xpcObject instanceof XPCInt64 integerObj) {
            return integerObj.value();
        } else if (xpcObject instanceof XPCUInt64 longObj) {
            return longObj.value();
        } else if (xpcObject instanceof XPCString stringObj) {
            return stringObj.value();
        } else if (xpcObject instanceof XPCUUID idObj) {
            return idObj.value();
        } else if (xpcObject instanceof XPCArray listObj) {
            List<Object> list = new ArrayList<>();
            for (XPCObject item : listObj.value()) {
                Object objItem = xpcObjectToObject(item);
                if (objItem != null) {
                    list.add(objItem);
                }
            }
            return list;
        } else if (xpcObject instanceof XPCDictionary dictObj) {
            Map<String, Object> map = new HashMap<>();
            for (Map.Entry<String, XPCObject> item : dictObj.value().entrySet()) {
                Object objValue = xpcObjectToObject(item.getValue());
                if (objValue != null) {
                    map.put(item.getKey(), objValue);
                }
            }
            return map;
        }
        return null;
    }
}

