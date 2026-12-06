package com.xiao.ios.lockdown.lockdownService.imageMount;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.lockdownService.imageMount.message.*;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.NoNetworkConnectionException;
import com.xiao.ios.exceptions.QueryPersonalizationManifestException;
import com.xiao.ios.services.TSSRequest;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.ParseException;
import java.util.Objects;

public class ImageMountLockdownClient extends BaseLockdownClient {
    private static final Logger logger = LoggerFactory.getLogger(ImageMountLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.mobile.mobile_image_mounter";
    private static final String DEVELOPER_IMAGE_TYPE = "Developer";
    private static final String PERSONALIZED_IMAGE_TYPE = "Personalized";
    private static final String COMMAND = "Command";
    private static final String RECEIVE_BYTES_ACK = "ReceiveBytesAck";
    private static final String DEVICE_LOCKED = "DeviceLocked";
    private static final String COMPLETE = "Complete";
    private static final String PERSONALIZED_DMG = "PersonalizedDMG";
    private static final String LOADABLE_TRUST_CACHE = "LoadableTrustCache";
    private static final String DEVELOPER_IMAGE_PATH = "/private/var/mobile/Media/PublicStaging/staging.dimage";

    public static ImageMountLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        return new ImageMountLockdownClient(LockdownClient.connectService(device, SERVICE_NAME,muxdClient));
    }

    private ImageMountLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public String getImageType() {
        if (isOverThan(new Version(17,0,0))) {
            return PERSONALIZED_IMAGE_TYPE;
        } else {
            return DEVELOPER_IMAGE_TYPE;
        }
    }

    public void mountImage(String path, boolean useTSS) throws LockdownException, IOException, NoSuchAlgorithmException, QueryPersonalizationManifestException, NoNetworkConnectionException, DeviceScreenLockException {
        String imageType = getImageType();
        if (imageType.equals(PERSONALIZED_IMAGE_TYPE)) {
            PersonalizedImage personalizedImage = new PersonalizedImage(
                    path + "/PersonalizedDiskImage.dmg",
                    path + "/PersonalizedDiskImage.dmg.trustcache",
                    path + "/Manifest.plist"
            );
            prepareManifest(personalizedImage, useTSS);
        } else {
            DeveloperImage developerImage = new DeveloperImage(
                    path + "/DeveloperDiskImage.dmg",
                    path + "/DeveloperDiskImage.dmg.signature"
            );
            mountDevelopImage(developerImage);
        }
    }

    public void mountDevelopImage(DeveloperImage image) throws IOException, LockdownException, DeviceScreenLockException {
        byte[] signature = FileUtils.readFileToByteArray(new File(image.signaturePath));
        if (uploadImage(new File(image.imagePath), signature, DEVELOPER_IMAGE_TYPE)) {
            mountImage(DEVELOPER_IMAGE_TYPE, signature);
        }
    }

    private void prepareManifest(PersonalizedImage image, boolean useTSS) throws IOException, LockdownException, NoSuchAlgorithmException, QueryPersonalizationManifestException, NoNetworkConnectionException, DeviceScreenLockException {

        MessageDigest messageDigest = MessageDigest.getInstance("SHA-384");
        image.signature = messageDigest.digest(Files.readAllBytes(Paths.get(image.imagePath)));
        NSData manifest;

        if (useTSS) {
            manifest = getManifestFromTSS(image);
        } else {
            manifest = queryPersonalizationManifest("DeveloperDiskImage", image.signature);
            if (manifest == null) {
                throw new QueryPersonalizationManifestException("Failed to load cached manifest file on the device!");
            }
        }
        if (manifest != null) {
            mountPersonalizedImage(image, manifest);
        } else {
            throw new LockdownException("Failed to request manifest!");
        }
    }

    public void mountPersonalizedImage(PersonalizedImage image, NSData manifest) throws IOException, LockdownException, DeviceScreenLockException {
        if (uploadImage(new File(image.imagePath), manifest.bytes(), PERSONALIZED_IMAGE_TYPE)) {
            MountImageRequest request = new MountImageRequest();
            request.imageSignature = manifest;
            request.imageType = PERSONALIZED_IMAGE_TYPE;
            request.imageTrustCache = new NSData(Files.readAllBytes(Paths.get(image.cachePath)));

            getLockdownStream().writeLockdownMessage(request);
            ImageMountResponse response = getLockdownStream().readLockdownResponse(ImageMountResponse.class);
            if (response.status != null && (response.status.contentEquals(RECEIVE_BYTES_ACK) || response.status.contentEquals(COMPLETE))) {
                logger.info("Mount personalized image is successfully finished.");
            } else {
                logger.info("Failed to mount personalized image.");
            }
        }
    }

    private NSData getManifestFromTSS(PersonalizedImage image) throws IOException, LockdownException, NoNetworkConnectionException, DeviceScreenLockException {
        NSDictionary personalizedIdentifiers = queryPersonalizationIdentifiers();

        TSSRequest tss = new TSSRequest();
        personalizedIdentifiers.forEach((key, value) -> {
            if (key.startsWith("Ap,")) {
                tss.request.put(key, value);
            } else if (key.equals("ApSepNonce")) {
                tss.request.put("SepNonce", value);
            } else if (key.equals("ApSikaFuse")) {
                tss.request.put("Ap,SikaFuse", value);
            } else if (key.equals("RequiresUIDMode")) {
                tss.request.put("Ap,SikaFuse", 0);
            }
        });

        int boardId = personalizedIdentifiers.get("BoardId").toJavaObject(Integer.class);
        int chipId = personalizedIdentifiers.get("ChipID").toJavaObject(Integer.class);
        long uniqueChipId = personalizedIdentifiers.get("UniqueChipID").toJavaObject(Long.class);

        File manifestFile = new File(image.manifestPath);
        NSDictionary manifest = new NSDictionary();
        try {
            // Open the Manifest.plist file and collect related manifest NSDictionary object.
            NSDictionary root = (NSDictionary) PropertyListParser.parse(manifestFile);
            NSObject[] identities = ((NSArray) root.objectForKey("BuildIdentities")).getArray();
            for (NSObject identity : identities) {
                NSDictionary temp = (NSDictionary) identity;
                if (Integer.decode(temp.get("ApBoardID").toString()) == boardId &&
                        Integer.decode(temp.get("ApChipID").toString()) == chipId) {
                    manifest = (NSDictionary) temp.get("Manifest");
                    break;
                }
            }

            tss.request.put("@ApImg4Ticket", true);
            tss.request.put("@BBTicket", true);
            tss.request.put("ApBoardID", boardId);
            tss.request.put("ApChipID", chipId);
            tss.request.put("ApECID", uniqueChipId);
            tss.request.put("ApNonce", queryNonce().bytes());
            tss.request.put("ApProductionMode", true);
            tss.request.put("ApSecurityDomain", 1);
            tss.request.put("ApSecurityMode", true);
            tss.request.put("SepNonce", new byte[20]);
            tss.request.put("UID_MODE", false);

            if (manifest.containsKey(LOADABLE_TRUST_CACHE)) {
                NSDictionary loadableTrustCache = (NSDictionary) manifest.objectForKey(LOADABLE_TRUST_CACHE);
                loadableTrustCache.remove("Info");
                loadableTrustCache.put("EPRO", true);
                loadableTrustCache.put("ESEC", true);
                tss.request.put(LOADABLE_TRUST_CACHE, loadableTrustCache);
            }
            if (manifest.containsKey(PERSONALIZED_DMG)) {
                NSDictionary personalizedDMG = (NSDictionary) manifest.objectForKey(PERSONALIZED_DMG);
                personalizedDMG.remove("Info");
                personalizedDMG.put("EPRO", true);
                personalizedDMG.put("ESEC", true);
                tss.request.put(PERSONALIZED_DMG, personalizedDMG);
            }

            return tss.requestManifest();
        } catch (PropertyListFormatException | ParseException | ParserConfigurationException | SAXException e) {
            logger.error("Failed to build manifest.");
        }
        return null;
    }

    public boolean checkDevelopImageMounted() throws IOException, LockdownException, DeviceScreenLockException {
        String imageType = getImageType();
        LookupImageResponse response = lookupImage(imageType);
        if (response.Error != null && response.Error.equalsIgnoreCase(DEVICE_LOCKED)) {
            logger.error("device screen is locked");
            throw new DeviceScreenLockException(DEVICE_LOCKED);
        }
        boolean result  = response.imageSignature != null && response.imageSignature.getArray().length > 0;
        if (isOverThan(new Version(13,0,0))) { // if iOS version
            result  =  result && response.status != null && response.status.equalsIgnoreCase(COMPLETE);
        }
        return result;
    }

    public LookupImageResponse lookupImage(String imageType) throws IOException, LockdownException, DeviceScreenLockException {
        LookupImageRequest request = new LookupImageRequest();
        request.imageType = imageType;

        getLockdownStream().writeLockdownMessage(request);
        return getLockdownStream().readLockdownResponse(LookupImageResponse.class);
    }

    public NSData queryPersonalizationManifest(String imageType, byte[] signature) throws IOException, LockdownException, DeviceScreenLockException {
        QueryPersonalizationManifestRequest request = new QueryPersonalizationManifestRequest();
        request.imageType = imageType;
        request.imageSignature = new NSData(signature);

        getLockdownStream().writeLockdownMessage(request);
        QueryPersonalizationManifestResponse response = getLockdownStream().readLockdownResponse(QueryPersonalizationManifestResponse.class);
        if (response.imageSignature != null) {
            return response.imageSignature;
        }
        return null;
    }

    public NSDictionary queryPersonalizationIdentifiers() throws IOException, LockdownException, DeviceScreenLockException {
        QueryPersonalizationIdentifiersRequest request = new QueryPersonalizationIdentifiersRequest();
        getLockdownStream().writeLockdownMessage(request);
        QueryPersonalizationIdentifiersResponse response = getLockdownStream().readLockdownResponse(QueryPersonalizationIdentifiersResponse.class);
        return Objects.requireNonNullElseGet(response.personalizationIdentifiers, NSDictionary::new);
    }

    public boolean uploadImage(File imageFile, byte[] signature, String imageType) throws IOException, LockdownException, DeviceScreenLockException {
        UploadImageRequest request = new UploadImageRequest();
        request.setImageSize(imageFile.length());
        request.setImageType(imageType);
        request.setImageSignature(new NSData(signature));

        getLockdownStream().writeLockdownMessage(request);
        ImageMountResponse response = getLockdownStream().readLockdownResponse(ImageMountResponse.class);

        if(response.Error != null && response.Error.equalsIgnoreCase(DEVICE_LOCKED)) {
            logger.error("device screen is locked");
            throw new DeviceScreenLockException(DEVICE_LOCKED);
        }
        if (!response.status.contentEquals(RECEIVE_BYTES_ACK)) {
            return false;
        }

        try(InputStream is = new FileInputStream(imageFile)) {
            IOUtils.copy(is, getLockdownStream().getRawStream().getOutputStream());
        }

        ImageMountResponse response2 = getLockdownStream().readLockdownResponse(ImageMountResponse.class);
        return response2.status.contentEquals(COMPLETE);
    }

    public void mountImage(String imageType, byte[] signature) throws IOException, LockdownException, DeviceScreenLockException {
        MountImageRequest request = new MountImageRequest();
        request.imagePath = DEVELOPER_IMAGE_PATH;
        request.imageSignature = new NSData(signature) ;
        request.imageType = imageType;

        getLockdownStream().writeLockdownMessage(request);
        ImageMountResponse response = getLockdownStream().readLockdownResponse(ImageMountResponse.class);
        if (response.status != null && response.status.contentEquals(RECEIVE_BYTES_ACK)) {
            logger.info("Mount developer image is successfully finished.");
        } else {
            logger.info("Failed to mount developer image.");
        }
    }

    public NSArray copyDevice() throws IOException, LockdownException {
        NSDictionary message = new NSDictionary();
        message.put(COMMAND,"CopyDevices");
        getLockdownStream().writeLockdownMessage(message);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        NSArray entryList = (NSArray)response.get("EntryList");
//        NSDictionary entry = (NSDictionary) entryList.get(0);

        logger.debug("entry = {}",entryList);
        return entryList;
    }

    //umount image (Added on iOS 14.0)
    public boolean umountImage(String mountPath) throws IOException, LockdownException {
        NSDictionary message = new NSDictionary();
        message.put(COMMAND,"UnmountImage");
        message.put("MountPath",mountPath);

        getLockdownStream().writeLockdownMessage(message);
        NSDictionary response = getLockdownStream().readLockdownResponse();

        if (response.containsKey("Error") || response.containsKey("DetailedError")) {
            logger.info("umount failed = {}",mountPath);
            return false;

        } else {
            logger.info("umount successes = {}",mountPath);
            return true;
        }
     }

     public NSData queryNonce() throws IOException, LockdownException {
         NSDictionary message = new NSDictionary();
         message.put(COMMAND,"QueryNonce");
         message.put("HostProcessName", "CoreDeviceService");
         message.put("PersonalizedImageType", "DeveloperDiskImage");
         getLockdownStream().writeLockdownMessage(message);
         NSDictionary response = getLockdownStream().readLockdownResponse();
         return (NSData) response.get("PersonalizationNonce");
     }

     public void rollPersonalizationNonce() throws IOException, LockdownException {
         NSDictionary message = new NSDictionary();
         message.put(COMMAND,"RollPersonalizationNonce");

         getLockdownStream().writeLockdownMessage(message);
         getLockdownStream().readLockdownResponse();
     }

    public void rollCryptexNonce() throws IOException, LockdownException {
        NSDictionary message = new NSDictionary();
        message.put(COMMAND,"RollCryptexNonce");

        getLockdownStream().writeLockdownMessage(message);
        getLockdownStream().readLockdownResponse();
    }
}
