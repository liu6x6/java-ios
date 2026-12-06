package com.xiao.ios.remote;

import java.io.InputStream;
import java.io.OutputStream;

public interface TunTapInterface {
    InputStream getInputStream();
    OutputStream getOutputStream();
}
