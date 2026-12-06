package com.xiao.ios.lockdown.lockdownService.installation;

import com.dd.plist.NSArray;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownStream;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallRequest;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyResponse;
import com.xiao.ios.lockdown.lockdownService.installation.message.UninstallRequest;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class InstallationProxyStream extends BaseLockdownStream {
    private static final Logger logger = LoggerFactory.getLogger(InstallationProxyStream.class);
    private Logger additionaLogger;

    public void setAdditionaLogger(Logger additionaLogger) {
        this.additionaLogger = additionaLogger;
    }

    public InstallationProxyStream(LockdownStream lockdownStream) {
        super(lockdownStream);
    }

    public boolean installApp(String packagePath, Map<String, Object> packageInfo) throws IOException, DeviceScreenLockException {
        InstallRequest message = new InstallRequest();
        message.packagePath = packagePath;
        message.clientOptions.cfBundleIdentifier = packageInfo.get(ClientOptions.Keys.CF_BUNDLE_IDENTIFIER).toString();
        message.clientOptions.cfBundleExecutable = packageInfo.get(ClientOptions.Keys.CF_BUNDLE_EXECUTABLE).toString();
        if (packagePath.endsWith(".app")) {
            message.clientOptions.packageType = "Developer";
        }

        writeLockdownMessage(message);
        try {
            return asyncReadLockdownResponse();
        } catch (LockdownException e) {
            throw new IOException("Failed to install application.", e);
        }
    }

    public boolean uninstallApp(String bundleId) throws IOException,DeviceScreenLockException {
        UninstallRequest message = new UninstallRequest();
        message.applicationIdentifier = bundleId;
        writeLockdownMessage(message);
        try {
            return asyncReadLockdownResponse();
        } catch (LockdownException e) {
            throw new IOException("Failed to uninstall application.");
        }
    }

    private boolean asyncReadLockdownResponse() throws IOException, LockdownException, DeviceScreenLockException {
        do {
            InstallationProxyResponse response = readLockdownResponse(InstallationProxyResponse.class);
            if (response.getErrorString() != null) {
                var msg = response.getErrorString() + " : " + response.getErrorDescription();
                logger.info(msg);
                logMessageToAdditional(msg);
                return false;
            } else if (response.status.equals("Complete")) {
                logger.info(response.status);
                logMessageToAdditional(response.status);
                return true;
            } else {
                var msg =  response.percentComplete + " - " + response.status;
                logger.info(msg);
                logMessageToAdditional(msg);
            }
        } while (true);
    }

    public InstallationProxyResponse lookup(NSArray bundleIds) throws IOException, LockdownException, DeviceScreenLockException {
        LookupRequest request = new LookupRequest();
        request.clientOptions.bundleIDs = bundleIds;
        writeLockdownMessage(request);
        return readLockdownResponse(InstallationProxyResponse.class);
    }

    private void logMessageToAdditional(String message) {
        this.additionaLogger.info(message);
    }
}