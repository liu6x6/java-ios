package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.fetchsymbols.FetchsymbolsClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.List;

/*
  TBD: can we get all file at same time
  get more details?
  work well on iOS 15
  look like not working on iOS 16
 */

public class IdeviceFetchsymbols extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(IdeviceFetchsymbols.class);

    private final FetchsymbolsClient client;
    private final String folder;

    public IdeviceFetchsymbols(String deviceUDID, String folder) throws DeviceScreenLockException {
        super(deviceUDID);
        this.folder = folder;
        if (!new File(folder).exists()) {
            logger.error("folder = {} is not exist!", folder);
        }
        if (!new File(folder).isDirectory()) {
            logger.error("folder = {} is not a Directory", folder);
        }
        prepareDevice();
        client = FetchsymbolsClient.create(device, muxdClient);
        addServiceClient(client);
    }

    public List<String> getFileList() throws IOException, LockdownException {
        return client.getFileList();
    }

    public void fetchSymbols() throws IOException, LockdownException {
        client.fetchSymbols(folder);
    }

    public String getSymbolsNameForXcode() throws IOException, LockdownException {
        String folderName = client.getSymboleFolderName();
        logger.info("device {} symbols for xcode should be {}", deviceUDID, folderName);
        logger.info("you should create a folder at '~/Library/Developer/Xcode/iOS DeviceSupport/");
        return folderName;
    }
}
