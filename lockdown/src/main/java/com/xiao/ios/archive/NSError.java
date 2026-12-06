package com.xiao.ios.archive;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSString;

public class NSError extends NSDictionary implements IClassInfo {
    private final NSDictionary rawInfo;
    private final String domain;
    private final int errorCode;
    private final NSDictionary userInfo;
    private NSError underlyingError;

    public NSError getUnderlyingError() {
        return underlyingError;
    }

    public NSError(NSDictionary rawInfo) {
        this.rawInfo = rawInfo;
        domain = ((NSString) rawInfo.get("NSDomain")).getContent();
        errorCode = ((NSNumber) rawInfo.get("NSCode")).intValue();
        userInfo = (NSDictionary) rawInfo.get("NSUserInfo");
        if (rawInfo.containsKey("NSUnderlyError")) {
            NSDictionary info = ((NSDictionary) rawInfo.get("NSUnderlyError"));
            underlyingError = new NSError(info);
        }
    }

    @Override
    public String[] getClassNames() {
        return new String[]{"NSError", "NSObject"};
    }

    public String getDomain() {
        return domain;
    }

    public int getErrorCode() {
        return errorCode;
    }

    public NSDictionary getRawInfo() {
        return rawInfo;
    }

    public NSDictionary getUserInfo() {
        return userInfo;
    }

    public static final class UserInfoKey {
        private UserInfoKey() {}

        public static final String NS_LOCALIZED_DESCRIPTION = "NSLocalizedDescription";
        public static final String NS_LOCALIZED_FAILURE_REASON = "NSLocalizedFailureReason";
        public static final String BS_ERROR_CODE_DESCRIPTION = "NSErrorCodeDescription";
    }
}
