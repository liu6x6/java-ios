package com.xiao.ios.lockdown.lockdownService.installation;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.afc.AfcLockdownClient;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyResponse;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.util.IpaUtils;
import com.xiao.ios.util.PlistUtils;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.zip.ZipFile;


public class InstallationProxyLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(InstallationProxyLockdownClient.class);

    private static final String SERVICE_NAME = "com.apple.mobile.installation_proxy";
    private static final String PKG_PATH = "PublicStaging";
    private static final String ITUNES_METADATA_PLIST_FILENAME = "iTunesMetadata.plist";
    private static final String CF_BUNDLE_IDENTIFIER = "CFBundleIdentifier";
    private static final String CF_BUNDLE_EXECUTABLE = "CFBundleExecutable";
    private static final String FILE_SEPARATOR_MARK = "/";

    private final InstallationProxyStream installationProxyStream;
    private final MuxdDeviceInfos device;

    private InstallationProxyLockdownClient(LockdownClient client, MuxdDeviceInfos device) {
        super(client);
        this.installationProxyStream = new InstallationProxyStream(getLockdownStream());
        this.device = device;
    }

    public static InstallationProxyLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new InstallationProxyLockdownClient(client, device);
    }

    public List<AppInfo> listApplications(boolean userApplicationOnly) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put("Command", "Lookup");
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary msg = getLockdownStream().readLockdownResponse();
        logger.debug("CFBundleIdentifier, CFBundleVersion, CFBundleDisplayName");
        List<AppInfo> res = new ArrayList<>();
        if (msg.objectForKey("LookupResult") != null) {
            NSDictionary results = (NSDictionary) msg.objectForKey("LookupResult");
            for (String k : results.allKeys()) {
                NSDictionary a = (NSDictionary) results.get(k);
                if (userApplicationOnly) {
                    if (a.objectForKey("ApplicationType").toString().equalsIgnoreCase("User")) {
                        AppInfo appInfo = new AppInfo(k, a);
                        res.add(appInfo);
                    }
                } else {
                    AppInfo appInfo = new AppInfo(k, a);
                    res.add(appInfo);
                }
            }
        }
        return res;
    }

    public NSDictionary getAppPath(String bundleID) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put("Command", "Lookup");
        NSDictionary clientOptions = new NSDictionary();
        clientOptions.put("ApplicationType","Any");
        clientOptions.put("ReturnAttributes", new String[]{"CFBundleIdentifier", "CFBundleExecutable", "Path", "Container"});
        clientOptions.put("BundleIDs", new String[]{bundleID});
        request.put("ClientOptions",clientOptions);


        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        if (!response.get("Status").toString().equalsIgnoreCase("Complete")) {
            logger.error("Failed to get Path");
            return null;
        }
        NSDictionary result = (NSDictionary) response.get("LookupResult");
        return result;
    }

    public NSDictionary getAppContainer(String bundleID) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put("Command", "Lookup");
        NSDictionary clientOptions = new NSDictionary();
        clientOptions.put("ApplicationType","Any");
        clientOptions.put("ReturnAttributes", new String[]{"CFBundleIdentifier", "CFBundleExecutable", "Container"});
        clientOptions.put("BundleIDs", new String[]{bundleID});

        request.put("ClientOptions",clientOptions);




        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();

        if (!response.get("Status").toString().equalsIgnoreCase("Complete")) {
            logger.error("Failed to get Container");
            return null;
        }
        NSDictionary result = (NSDictionary) response.get("LookupResult");

        return result;
    }

    public boolean uninstallApp(String bundleId) throws IOException, DeviceScreenLockException {
        return this.installationProxyStream.uninstallApp(bundleId);
    }

    public boolean install(String binaryPath) throws IOException, DeviceScreenLockException {
        installationProxyStream.setAdditionaLogger(additionaLogger);

        File file = new File(binaryPath);
        if (!file.exists()) {
            throw new FileNotFoundException(binaryPath);
        }
        Map<String, Object> packageInfo = new HashMap<>();
        String packagePath = copyToDevice(file, packageInfo);
        return this.installationProxyStream.installApp(packagePath, packageInfo);
    }

    public InstallationProxyResponse lookup(NSArray bundleIds) throws IOException, LockdownException, DeviceScreenLockException {
        return installationProxyStream.lookup(bundleIds);
    }

    private String copyToDevice(File f, Map<String, Object> info) throws IOException, DeviceScreenLockException {
        try (AfcLockdownClient afc = AfcLockdownClient.create(device)) {
            if (!afc.isFileExist(PKG_PATH)) {
                afc.makeDirectory(PKG_PATH);
            }
            String result;
            if (f.isDirectory() && f.getName().endsWith(".app")) {
                result = copyFolderToDevice(afc, f, info);
            } else if (f.getName().endsWith(".ipcc")) {
                result = copyIpccFileToDevice(afc, f, info);
            } else {
                result = copyIpaFileToDevice(afc, f, info);
            }

            return result;
        }
    }

    // TODO
    private String copyIpccFileToDevice(AfcLockdownClient afc, File f, Map<String, Object> infos) {
        logger.error("No one uses this! afc = {}, file = {}, infos = {}", afc, f, infos);
        return null;
    }

    private String copyIpaFileToDevice(AfcLockdownClient afc, File f, Map<String, Object> infos) throws IOException {
        extractIpaInfos(f, infos);
        String devicePath = PKG_PATH + FILE_SEPARATOR_MARK + infos.get(CF_BUNDLE_IDENTIFIER);
        try (InputStream is = new FileInputStream(f); OutputStream os = afc.createUploadFileStream(devicePath)) {
            IOUtils.copyLarge(is, os, new byte[1024 * 1024]);
        }
        return devicePath;
    }

    private void readInfos(File f, Map<String, Object> infos) {
        File infoPlist = new File(f.getAbsolutePath() + "/Info.plist");
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream((int) infoPlist.length());
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(infoPlist))) {
            int size = 1024;
            byte[] buffer = new byte[size];
            int length;
            while ((length = bufferedInputStream.read(buffer, 0 , size)) != -1) {
                byteArrayOutputStream.write(buffer, 0, length);
            }
        } catch (IOException e) {
            logger.error("Failed to read the info.plist from {}",infoPlist.getAbsolutePath());
        }

        NSDictionary infoDict = PlistUtils.plist(byteArrayOutputStream.toByteArray());

        String bundleExecutable = (String) PlistUtils.extractPlistNode(infoDict, CF_BUNDLE_EXECUTABLE);
        String bundleIdentifier = (String) PlistUtils.extractPlistNode(infoDict, CF_BUNDLE_IDENTIFIER);
        infos.put(CF_BUNDLE_EXECUTABLE, bundleExecutable);
        infos.put(CF_BUNDLE_IDENTIFIER, bundleIdentifier);
    }

    // maybe get appName is first step
    private void extractIpaInfos(File f, Map<String, Object> infos) throws IOException {
        try(ZipFile ipaFile = new ZipFile(f)) {
            // extract iTunesMetadata.plist from package
            byte[] metaBin = IpaUtils.extractFile(ipaFile, ITUNES_METADATA_PLIST_FILENAME);
            if (metaBin != null) {
                NSDictionary metaDict = PlistUtils.plist(metaBin);
                infos.put("iTunesMetadata", metaDict);
            }

            // Extract Info.plist
            byte[] infoBin = IpaUtils.extractInfoPlist(ipaFile);
            NSDictionary infoDict = PlistUtils.plist(infoBin);

            String bundleExecutable = (String) PlistUtils.extractPlistNode(infoDict, CF_BUNDLE_EXECUTABLE);
            String bundleIdentifier = (String) PlistUtils.extractPlistNode(infoDict, CF_BUNDLE_IDENTIFIER);
            infos.put(CF_BUNDLE_EXECUTABLE, bundleExecutable);
            infos.put(CF_BUNDLE_IDENTIFIER, bundleIdentifier);

            // extract .sinf from package
            String sinfPath = "Payload/" + bundleExecutable + ".app/SC_Info/" + bundleIdentifier + ".sinf";
            byte[] sinfBin = IpaUtils.extractFile(ipaFile, sinfPath);
            if (sinfBin != null) {
                NSDictionary sinfDict = PlistUtils.plist(sinfBin);
                infos.put("ApplicationSINF", sinfDict);
            }
        }
    }

    //    Copy the whole app to device
    private String copyFolderToDevice(AfcLockdownClient afc, File f, Map<String, Object> infos) throws IOException {
        readInfos(f, infos);
        String appName = f.getName();
        String devicePath = PKG_PATH + FILE_SEPARATOR_MARK + appName;
        copyFolderToDevice(afc,f,devicePath);
        return devicePath;
    }

    private void copyFolderToDevice(AfcLockdownClient afc, File f, String target) throws IOException {
        afc.makeDirectory(target);
        for (File item : Objects.requireNonNull(f.listFiles())) {
            String fileName = item.getName();
            if (item.isDirectory()) {
                copyFolderToDevice(afc, item, target + FILE_SEPARATOR_MARK + fileName);
            } else {
                copyFileToDevice(afc, item, target + FILE_SEPARATOR_MARK + fileName);
            }
        }
    }

    private void copyFileToDevice(AfcLockdownClient afc, File f, String target) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(f))) {
            int size = 1024;
            byte[] buffer = new byte[size];
            int length;
            while ((length = bufferedInputStream.read(buffer, 0 , size)) != -1) {
                byteArrayOutputStream.write(buffer, 0, length);
            }
        } catch (IOException e) {
            logger.error("Failed to read the file {}",f.getAbsolutePath());
        }
        afc.writeFile(target,byteArrayOutputStream.toByteArray());
    }

    public String findInfoPlist(File f) throws IOException {
        if (!f.isDirectory()) {
            logger.error("File {}  is not Directory", f.getAbsolutePath());
            throw new IOException("File" + f.getAbsolutePath() + "is not Directory");
        }

        for (File temp : f.listFiles()) {
            if (temp.getName().equalsIgnoreCase("info.plist")) {
                byte[] payload = FileUtils.readFileToByteArray(temp);
                NSDictionary infoDict = PlistUtils.plist(payload);
                return (String) PlistUtils.extractPlistNode(infoDict, CF_BUNDLE_IDENTIFIER);
            }
        }
        logger.error("could find the bundle executable.");
        return "";
    }
}
