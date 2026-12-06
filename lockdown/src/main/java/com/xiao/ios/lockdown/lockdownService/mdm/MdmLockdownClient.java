package com.xiao.ios.lockdown.lockdownService.mdm;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.IOException;

public class MdmLockdownClient extends BaseLockdownClient {

    private static final String SERVICE_NAME = "com.apple.mobile.MCInstall";

    private static final String REQUEST_TYPE = "RequestType";
    private static final String HELLO_HOST_IDENTIFIER = "HelloHostIdentifier";
    private static final String STATUS = "Status";
    private static final String ACKNOWLEDGED = "Acknowledged";

    public MdmLockdownClient(LockdownClient client) {
        super(client);
    }

    public static MdmLockdownClient create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create()) {
            LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
            return new MdmLockdownClient(client);
        }
    }

    public void sendHello() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,HELLO_HOST_IDENTIFIER);
        getLockdownStream().writePlist(request,true);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }

    public CloudConfiguration getCloudConfiguration() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"GetCloudConfiguration");
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        NSDictionary cloudConfigurationDic = (NSDictionary)response.get("CloudConfiguration");
        return new CloudConfiguration(cloudConfigurationDic);
    }

    public void setCloudConfiguration(CloudConfiguration configuration) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"SetCloudConfiguration");
        request.put(CloudConfiguration.Key,configuration.getNSDictionary());
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }

    public void escalate(byte[] supervisorCertificate) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"Escalate");
        request.put("SupervisorCertificate", supervisorCertificate);
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }

    public void eraseDevice() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"EraseDevice");
        request.put("PreserveDataPlan",0);
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }

    public void disconnect() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"Disconnect");
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }

    public String getProfileList() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"GetProfileList");
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
        return "";
    }

    public void installProfile(byte[] payload) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE, "InstallProfile");
        request.put("Payload", payload);
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }

    public void removeProfile(byte[] profile) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST_TYPE,"RemoveProfile");
        request.put("ProfileIdentifier", profile); //byte[]
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        assert response.get(STATUS).toString().equalsIgnoreCase(ACKNOWLEDGED);
    }
}
