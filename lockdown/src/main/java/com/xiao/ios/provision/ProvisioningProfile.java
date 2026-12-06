package com.xiao.ios.provision;

import com.dd.plist.*;
import org.apache.commons.io.FileUtils;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.asn1.cms.ContentInfo;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.CMSSignedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.ParseException;
import java.util.*;

public class ProvisioningProfile implements Comparable<ProvisioningProfile> {

    private static final Logger logger = LoggerFactory.getLogger(ProvisioningProfile.class);

    public enum Type {
        Development, AppStore, AdHoc
    }

    private static final String HEX_DIGITS = "0123456789ABCDEF";
    private final Type type;
    private final String file;
    private final NSDictionary dict;
    private final String uuid;
    private final String name;
    private final String appIdName;
    private final String appIdPrefix;
    private final String appId;
    private final Date creationDate;
    private final Date expirationDate;
    private final NSDictionary entitlements;
    private final List<String> certFingerprints = new ArrayList<>();
    private List<String> deviceUdid = new ArrayList<>();
    private boolean forAllDevice = false;
    private final List<X509Certificate> certs = new ArrayList<>();
    private byte[] cmsData;

    ProvisioningProfile(String file, NSDictionary dict) throws CertificateException, NoSuchAlgorithmException {
        this.file = file;
        this.dict = dict;
        uuid = dict.objectForKey("UUID").toString();
        name = dict.objectForKey("Name").toString();
        appIdName = dict.objectForKey("AppIDName") != null
                ? dict.objectForKey("AppIDName").toString() : null;
        appIdPrefix = ((NSArray) dict.objectForKey("ApplicationIdentifierPrefix"))
                .objectAtIndex(0).toString();
        creationDate = ((NSDate) dict.objectForKey("CreationDate")).getDate();
        expirationDate = ((NSDate) dict.objectForKey("ExpirationDate")).getDate();
        entitlements = (NSDictionary) dict.objectForKey("Entitlements");
        appId = entitlements.objectForKey("application-identifier").toString();

        NSNumber provisionsAllDevices = (NSNumber) dict.objectForKey("ProvisionsAllDevices");
        if (provisionsAllDevices != null) {
            this.forAllDevice = provisionsAllDevices.boolValue();
        }

        NSObject provisionedDevices = dict.objectForKey("ProvisionedDevices");
        if (provisionedDevices != null) {
            NSArray udids = (NSArray) provisionedDevices;
            List<String> list = new ArrayList<>();
            for (NSObject o : udids.getArray()) {
                if (o instanceof NSString) {
                    list.add(o.toString().toLowerCase());
                }
            }
            this.deviceUdid = list;
        }

        for (NSObject o : ((NSArray) dict.objectForKey("DeveloperCertificates")).getArray()) {
            NSData data = (NSData) o;
            X509Certificate certificate = getCert(data.bytes());
            certs.add(certificate);
            certFingerprints.add(getCertFingerprint(certificate));
        }

        boolean getTaskAllow = ((NSNumber) entitlements.objectForKey("get-task-allow")).boolValue();

        if (getTaskAllow) {
            type = Type.Development;
        } else if (provisionedDevices != null) {
            type = Type.AdHoc;
        } else {
            type = Type.AppStore;
        }
    }

    public void setCmsData(byte[] cmsData) {
        this.cmsData = cmsData;
    }

    public byte[] getCmsData() {
        return cmsData;
    }

    @Override
    public int compareTo(ProvisioningProfile o) {
        return this.name.compareToIgnoreCase(o.name);
    }

    private static X509Certificate getCert(byte[] certData) throws CertificateException {
        CertificateFactory x509CertFact = CertificateFactory.getInstance("X.509");
        return (X509Certificate) x509CertFact.generateCertificate(new ByteArrayInputStream(certData));
    }

    private static String getCertFingerprint(X509Certificate certificate) throws NoSuchAlgorithmException, CertificateEncodingException {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        return toHexString(md.digest(certificate.getEncoded()));
    }

    public static String getCertFingerprint(byte[] certData) throws CertificateException, NoSuchAlgorithmException {
        CertificateFactory x509CertFact = CertificateFactory.getInstance("X.509");
        X509Certificate cert = (X509Certificate) x509CertFact.generateCertificate(new ByteArrayInputStream(certData));
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        return toHexString(md.digest(cert.getEncoded()));
    }

    private static String toHexString(byte[] bytes) {
        StringBuilder buf = new StringBuilder(bytes.length * 2);
        for (byte aByte : bytes) {
            buf.append(HEX_DIGITS.charAt((aByte & 0xf0) >> 4));
            buf.append(HEX_DIGITS.charAt(aByte & 0x0f));
        }
        return buf.toString();
    }

    public Type getType() {
        return type;
    }

    public String getFile() {
        return file;
    }

    public NSDictionary getDict() {
        return dict;
    }

    public String getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getAppIdName() {
        return appIdName;
    }

    public String getAppIdPrefix() {
        return appIdPrefix;
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public Date getExpirationDate() {
        return expirationDate;
    }

    public NSDictionary getEntitlements() {
        return entitlements;
    }

    public List<String> getDeviceUdid() {
        return deviceUdid;
    }

    public static ProvisioningProfile create(File file) throws IOException {
        byte[] bytes = FileUtils.readFileToByteArray(file);
        return create(bytes, file.getAbsolutePath());
    }

    public static ProvisioningProfile create(byte[] bytes, String fileName) throws IOException {
        try {
            ContentInfo ci = ContentInfo.getInstance(ASN1Primitive.fromByteArray(bytes));
            CMSSignedData cmsSignedData = new CMSSignedData(ci);
            byte[] content = (byte[]) cmsSignedData.getSignedContent().getContent();
            NSDictionary dict = (NSDictionary) PropertyListParser.parse(content);
            var povision = new ProvisioningProfile(fileName, dict);
            povision.setCmsData(bytes);
            return povision;
        } catch (PropertyListFormatException | IOException | ParseException | ParserConfigurationException |
                 CMSException | SAXException | CertificateException | NoSuchAlgorithmException e) {
            logger.error("Provision profile exception: ", e);
            throw new IOException("Failed to create provision profile.");
        }
    }

    public static List<ProvisioningProfile> list() throws IOException {
        File dir = new File(new File(System.getProperty("user.home")), "Library/MobileDevice/Provisioning Profiles");
        if (!dir.exists() || !dir.isDirectory()) {
            return Collections.emptyList();
        }
        List<ProvisioningProfile> result = new ArrayList<>();
        for (File f : Objects.requireNonNull(dir.listFiles())) {
            if (f.getName().endsWith(".mobileprovision")) {
                ProvisioningProfile p = create(f);
                if (p.expirationDate.after(new Date())) {
                    result.add(p);
                }
            }
        }
        Collections.sort(result);
        return result;
    }

    public static ProvisioningProfile find(List<ProvisioningProfile> profiles, String search) {
        for (ProvisioningProfile p : profiles) {
            if (p.uuid.equals(search) || p.appIdPrefix.equals(search) || p.appIdName != null && p.appIdName.equals(search)
                    || p.name.equals(search)) {
                return p;
            }
        }
        throw new IllegalArgumentException("No provisioning profile found matching '" + search + "'");
    }

    @Override
    public String toString() {
        return "ProvisioningProfile [type=" + type + ", file=" + file
                + ", uuid=" + uuid + ", name=" + name + ", appIdName="
                + appIdName + ", appIdPrefix=" + appIdPrefix + ", appId="
                + appId + ", creationDate=" + creationDate
                + ", expirationDate=" + expirationDate + ", certFingerprints="
                + certFingerprints + "]";
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((uuid == null) ? 0 : uuid.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        ProvisioningProfile other = (ProvisioningProfile) obj;
        if (uuid == null) {
            if (other.uuid != null)
                return false;
        } else if (!uuid.equals(other.uuid))
            return false;
        return true;
    }

    public boolean isDeveloper() {
        return this.type == Type.Development;
    }

    public boolean isUdidInclude(String udid) {
        return this.deviceUdid.contains(udid.toLowerCase());
    }

    public boolean isExpired() {
        long now = System.currentTimeMillis();
        return this.expirationDate.getTime() < now;
    }

    public boolean isforAllDevice() {
        return forAllDevice;
    }
}