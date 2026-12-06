package com.xiao.ios.usbmuxd.muxdMessage;

import com.google.gson.annotations.SerializedName;

public enum MessageType {
    @SerializedName("None")
    NONE("None") {
        @Override
        public int getRawValue() {
            return 0;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Result")
    RESULT("Result") {
        @Override
        public int getRawValue() {
            return 1;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Connect")
    CONNECT("Connect") {
        @Override
        public int getRawValue() {
            return 2;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Listen")
    LISTEN("Listen") {
        @Override
        public int getRawValue() {
            return 3;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Attached")
    ATTACHED("Attached") {
        @Override
        public int getRawValue() {
            return 4;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Detached")
    DETACHED("Detached") {
        @Override
        public int getRawValue() {
            return 5;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Paired")
    PAIRED("Paired") {
        @Override
        public int getRawValue() {
            return 6;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("Plist")
    PLIST("Plist") {
        @Override
        public int getRawValue() {
            return 8;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("ListDevices")
    LIST_DEVICES("ListDevices") {
        @Override
        public int getRawValue() {
            return 100;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("ReadBUID")
    READ_BUID("ReadBUID") {
        @Override
        public int getRawValue() {
            return 101;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    },

    @SerializedName("ReadPairRecord")
    READ_PAIR_RECORD("ReadPairRecord") {
        @Override
        public int getRawValue() {
            return 102;
        }

        public MuxMessageHeaderType getHeaderMessageType() {
            return MuxMessageHeaderType.PLIST;
        }
    };

    private final String messageType;

    MessageType(String messageType) {
        this.messageType = messageType;
    }

    public abstract int getRawValue();

    public abstract MuxMessageHeaderType getHeaderMessageType();

    public String getMessageType() {
        return messageType;
    }
}
