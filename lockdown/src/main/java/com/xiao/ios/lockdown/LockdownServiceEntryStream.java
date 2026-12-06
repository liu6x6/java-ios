package com.xiao.ios.lockdown;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.message.*;
import com.xiao.ios.usbmuxd.muxdMessage.PairRecord;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.IOException;

public class LockdownServiceEntryStream extends LockdownStream {

    public LockdownServiceEntryStream(Stream stream) {
        super(stream);
    }

    // Start Service
    // Stop Service
    public StartSessionResponse startSession(PairRecord pairRecord) throws IOException, LockdownException, DeviceScreenLockException {
        StartSessionRequest request = new StartSessionRequest();
        request.setHostID(pairRecord.HostID);
        request.setSystemBUID(pairRecord.SystemBUID);
        writeLockdownMessage(request);
        return readLockdownResponse(StartSessionResponse.class);
    }

    public LockdownResponse<NSDictionary> stopSession(String sessionID) throws IOException, LockdownException, DeviceScreenLockException {
        StopSessionRequest request = new StopSessionRequest();
        request.setSessionID(sessionID);
        writeLockdownMessage(request);
        return readLockdownResponse(LockdownResponse.class);
    }

    public LockdownResponse<NSDictionary> goodbye() throws IOException, LockdownException, DeviceScreenLockException {
        LockdownMessage request = new LockdownMessage();
        request.setRequest("Goodbye");
        writeLockdownMessage(request);
        return readLockdownResponse(LockdownResponse.class);
    }

    /// Service
    public StartServiceResponse startService(String serviceName, byte[] escrowBag) throws IOException, LockdownException, DeviceScreenLockException {
        StartServiceRequest request = new StartServiceRequest();
        request.setService(serviceName);
        if (escrowBag != null) {
            request.setEscrowBag(escrowBag);
        }
        writeLockdownMessage(request);
        return readLockdownResponse(StartServiceResponse.class);
    }


    public StopServiceResponse stopService() {
        return new StopServiceResponse();
    }

    // TODO: Activation
    // TODO: Deactivation
    // TODO: Sync

    public LockdownResponse<NSDictionary> getValue(String key) throws IOException, LockdownException, DeviceScreenLockException {
        GetValueRequest request = new GetValueRequest();
        request.setKey(key);
        writeLockdownMessage(request);
        return readLockdownResponse(LockdownResponse.class);
    }
}
