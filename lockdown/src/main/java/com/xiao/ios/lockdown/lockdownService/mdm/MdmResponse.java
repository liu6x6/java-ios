package com.xiao.ios.lockdown.lockdownService.mdm;

import java.io.IOException;

public class MdmResponse {

    private MdmStatusCode status;

    public void throwOnError() throws IOException {
        if (status != MdmStatusCode.ACKNOWLEDGED) {
            throw new IOException("StatusCode != ACKNOWLEDGED");
        }
    }
}
