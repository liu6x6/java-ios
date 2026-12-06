package com.xiao.ios.lockdown.lockdownService.springBoard;


import com.google.gson.annotations.SerializedName;

public enum SpringBoardServicesInterfaceOrientation {
    @SerializedName("InterfaceOrientationUnknown")
    INTERFACE_ORIENTATION_UNKNOWN(0),

    @SerializedName("InterfaceOrientationPortrait")
    INTERFACE_ORIENTATION_PORTRAIT(1),

    @SerializedName("InterfaceOrientationPortraitUpsideDown")
    INTERFACE_ORIENTATION_PORTRAIT_UPSIDE_DOWN(2),

    @SerializedName("InterfaceOrientationLandscapeRight")
    INTERFACE_ORIENTATION_LANDSCAPE_RIGHT(3),

    @SerializedName("InterfaceOrientationLandscapeLeft")
    INTERFACE_ORIENTATION_LANDSCAPE_LEFT(4);

    private final int orientation;

    SpringBoardServicesInterfaceOrientation(int orientation) {
        this.orientation = orientation;
    }

    public int getOrientation() {
        return orientation;
    }
}
