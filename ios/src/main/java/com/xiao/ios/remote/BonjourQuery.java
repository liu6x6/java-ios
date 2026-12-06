package com.xiao.ios.remote;

import java.net.InetAddress;

public class BonjourQuery {

    public final ServiceBrowser serviceBrowser;
    public final RemotedListener remotedListener;

    public BonjourQuery(String name, InetAddress address) {
        this.remotedListener = new RemotedListener();
        this.serviceBrowser = new ServiceBrowser(name, address, this.remotedListener);
    }
}
