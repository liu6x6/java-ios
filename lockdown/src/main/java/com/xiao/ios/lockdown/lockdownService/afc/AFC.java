package com.xiao.ios.lockdown.lockdownService.afc;

import com.xiao.ios.util.ByteUtils;

public class AFC {

    public static final String SEPARATOR = "\u0000";

    public static final class Operations {
        private Operations() { // Utility
        }

        public static final int INVALID = 0x00000000;    // Invalid
        public static final int STATUS = 0x00000001;    // Status
        public static final int DATA = 0x00000002;    // Data
        public static final int READ_DIR = 0x00000003;    // ReadDir
        public static final int READ_FILE = 0x00000004;    // ReadFile
        public static final int WRITE_FILE = 0x00000005;    // WriteFile
        public static final int WRITE_PART = 0x00000006;    // WritePart
        public static final int TRUNCATE = 0x00000007;    // TruncateFile
        public static final int REMOVE_PATH = 0x00000008;    // RemovePath
        public static final int MAKE_DIR = 0x00000009;    // MakeDir
        public static final int GET_FILE_INFO = 0x0000000A;    // GetFileInfo
        public static final int GET_DEVINFO = 0x0000000B;    // GetDeviceInfo
        public static final int WRITE_FILE_ATOM = 0x0000000C;    // WriteFileAtomic (tmp file+rename)
        public static final int FILE_OPEN = 0x0000000D;    // FileRefOpen
        public static final int FILE_OPEN_RES = 0x0000000E;    // FileRefOpenResult
        public static final int FILE_READ = 0x0000000F;    // FileRefRead
        public static final int FILE_WRITE = 0x00000010;    // FileRefWrite
        public static final int FILE_SEEK = 0x00000011;    // FileRefSeek
        public static final int FILE_TELL = 0x00000012;    // FileRefTell
        public static final int FILE_TELL_RES = 0x00000013;    // FileRefTellResult
        public static final int FILE_CLOSE = 0x00000014;    // FileRefClose
        public static final int FILE_SET_SIZE = 0x00000015;    // FileRefSetFileSize (ftruncate)
        public static final int GET_CON_INFO = 0x00000016;    // GetConnectionInfo
        public static final int SET_CON_OPTIONS = 0x00000017;    // SetConnectionOptions
        public static final int RENAME_PATH = 0x00000018;    // RenamePath
        public static final int SET_FS_BS = 0x00000019;    // SetFSBlockSize (0x800000)
        public static final int SET_SOCKET_BS = 0x0000001A;    // SetSocketBlockSize (0x800000)
        public static final int FILE_LOCK = 0x0000001B;    // FileRefLock
        public static final int MAKE_LINK = 0x0000001C;    // MakeLink
        public static final int GET_FILE_HASH = 0x0000001D;    // GetFileHash
        public static final int SET_FILE_MOD_TIME = 0x0000001E;    // SetModTime
        public static final int GET_FILE_HASH_RANGE = 0x0000001F;    // GetFileHashWithRange
        public static final int FILE_SET_IMMUTABLE_HINT = 0x00000020;    // FileRefSetImmutableHint
        public static final int GET_SIZE_OF_PATH_CONTENTS = 0x00000021;    // GetSizeOfPathContents
        public static final int REMOVE_PATH_AND_CONTENTS = 0x00000022;    // RemovePathAndContents
        public static final int DIR_OPEN = 0x00000023;    // DirectoryEnumeratorRefOpen
        public static final int DIR_OPEN_RESULT = 0x00000024;    // DirectoryEnumeratorRefOpenResult
        public static final int DIR_READ = 0x00000025;    // DirectoryEnumeratorRefRead
        public static final int DIR_CLOSE = 0x00000026;    // DirectoryEnumeratorRefClose
        public static final int FILE_READ_OFFSET = 0x00000027;    // FileRefReadWithOffset
        public static final int FILE_WRITE_OFFSET = 0x00000028;    // FileRefWriteWithOffset
    }

    public static final class Errors {
        private Errors() { // Utility
        }

        public static final int SUCCESS = 0;
        public static final int UNKNOWN = 1;
        public static final int INVALID_HEADER = 2;
        public static final int NO_RESOURCES = 3;
        public static final int READ = 4;
        public static final int WRITE = 5;
        public static final int UNKNOWN_PACKET_TYPE = 6;
        public static final int INVALID_ARGUMENT = 7;
        public static final int OBJECT_NOT_FOUND = 8;
        public static final int OBJECT_IS_DIRECTORY = 9;
        public static final int PERMISSION_DENIED = 10;
        public static final int NOT_CONNECTED = 11;
        public static final int TIMEOUT = 12;
        public static final int OVERRUN = 13;
        public static final int EOF = 14;
        public static final int UNSUPPORTED = 15;
        public static final int OBJECT_EXISTS = 16;
        public static final int OBJECT_BUSY = 17;
        public static final int ON_SPACE_LEFT = 18;
        public static final int WOULD_BLOCK = 19;
        public static final int IO = 20;
        public static final int INTERRUPTED = 21;
        public static final int IN_PROGRESS = 22;
        public static final int INTERNAL = 23;
    }

    public static final class FileModes {
        private FileModes() { // Utility
        }

        public static final int READ_ONLY = 0x00000001; // O_RDONLY
        public static final int READ_WRITE = 0x00000002; // O_RDWR   | O_CREAT
        public static final int WRITE_ONLY = 0x00000003; // O_WRONLY | O_CREAT  | O_TRUNC
        public static final int WRITE = 0x00000004; // O_RDWR   | O_CREAT  | O_TRUNC
        public static final int APPEND = 0x00000005; // O_WRONLY | O_APPEND | O_CREAT
        public static final int APLUS = 0x00000006; // O_RDWR   | O_APPEND | O_CREAT
    }

    private final int packetNumber;
    private final int opCode;
    private final byte[] header;
    private final byte[] data;

    public AFC(int packetNumber, int opCode, byte[] header, byte[] data) {
        this.packetNumber = packetNumber;
        this.opCode = opCode;
        this.header = header;
        this.data = data;
    }

    @Override
    public String toString() {
        return "{" + System.lineSeparator()
                + "   packetNumber=" + this.packetNumber + ";" + System.lineSeparator()
                + "   opCode=" + this.opCode + ";" + System.lineSeparator()
                + "   header=" + ((this.header==null)?"null": ByteUtils.toHexStringShort(this.header)) + ";" + System.lineSeparator()
                + "   data=" + ((this.data==null)?"null":ByteUtils.toHexStringShort(this.data)) + ";" + System.lineSeparator()
                + "}";
    }
}
