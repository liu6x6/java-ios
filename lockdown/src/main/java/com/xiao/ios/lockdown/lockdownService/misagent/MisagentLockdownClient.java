package com.xiao.ios.lockdown.lockdownService.misagent;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.provision.ProvisioningProfile;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MisagentLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(MisagentLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.misagent";

    private static final String MESSAGE_TYPE = "MessageType";
    private static final String PROFILE_TYPE = "ProfileType";
    private static final String PROVISIONING = "Provisioning";

    public static MisagentLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient lockdownClient =  LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new MisagentLockdownClient(lockdownClient);
    }

    private MisagentLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public List<ProvisioningProfile> copyAllProvisionBlew930() throws IOException, LockdownException {
        return copyAllProvision("Copy");
    }

    public List<ProvisioningProfile> copyAllProvision(String messageType) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(MESSAGE_TYPE, messageType);
        request.put(PROFILE_TYPE, PROVISIONING);

        getLockdownStream().writePlist(request, false);
        NSDictionary response2 = (NSDictionary)getLockdownStream().readPlist();
        NSNumber status = (NSNumber)response2.get("Status");
        if (status.intValue() == 0) {
            NSArray payload = (NSArray) response2.get("Payload");
            NSObject[] payloads = payload.getArray();
            return getProvision(payloads);
        } else  {
            logger.error("Could not copy all provision.");
        }
        return List.of();
    }

    public List<ProvisioningProfile> getProvision(NSObject[] payloads) throws IOException {
        List<ProvisioningProfile> profiles  = new ArrayList<>();
        for (NSObject d : payloads) {
            NSData data = (NSData) d;
            ProvisioningProfile profile = ProvisioningProfile.create(data.bytes(), "fromdevice");
            profiles.add(profile);
            logger.info("profile name = {} and uuid = {} ",profile.getName(),profile.getUuid());
        }
        return profiles;
    }

    public boolean installProfile(String fileName) throws IOException, LockdownException {
        File file = new File(fileName);
         if (file.exists()) {
            byte[] payload = FileUtils.readFileToByteArray(file);
             return installProfile(payload);
         }
         return false;
    }

    public boolean installProfile(byte[] payload) throws IOException, LockdownException {
        NSData data = new NSData(payload);
        NSDictionary request = new NSDictionary();
        request.put(MESSAGE_TYPE,"Install");
        request.put("Profile",data);
        request.put(PROFILE_TYPE,PROVISIONING);
        getLockdownStream().writePlist(request,false);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        return isResponseGood(response);
    }

    public void removeAll() throws IOException, LockdownException {
        List<ProvisioningProfile> profileList = copyAllProvision("CopyAll");
        List<String> uuids = new ArrayList<>();
        for (ProvisioningProfile p: profileList) {
            uuids.add(p.getUuid());
        }

        for (String deviceUDID : uuids) {
            if (!removeProfile(deviceUDID)) {
                logger.error("Could not remove provision profile = {}",deviceUDID);
            }
        }
    }

    public boolean removeProfile(String profileId) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(MESSAGE_TYPE,"Remove");
        request.put("ProfileID",new NSString(profileId));
        request.put(PROFILE_TYPE,PROVISIONING);
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        return isResponseGood(response);
    }
}
