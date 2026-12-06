package com.xiao.ios.tools;

public class PortForwardUnit {

    private PortForward portForward;
    private Thread threadHandler;

    public PortForward getPortForward() {
        return portForward;
    }

    public void setPortForward(PortForward portForward) {
        this.portForward = portForward;
    }

    public Thread getThreadHandler() {
        return threadHandler;
    }

    public void setThreadHandler(Thread threadHandler) {
        this.threadHandler = threadHandler;
    }
}
