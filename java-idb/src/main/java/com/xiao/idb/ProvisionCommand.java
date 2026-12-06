package com.xiao.idb;

import com.xiao.idb.utils.MyLogger;
import com.xiao.ios.provision.ProvisioningProfile;
import com.xiao.ios.tools.Ideviceprovision;
import org.apache.commons.io.FileUtils;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;
import java.util.List;

@CommandLine.Command(
        name = "provision",
        description = "Manage provisioning profiles on a device."
)

public class ProvisionCommand extends BaseCommand {


//    install FILE  Installs the provisioning profile specified by FILE.
//    A valid .mobileprovision file is expected.
//    list          Get a list of all provisioning profiles on the device.
//    copy PATH     Retrieves all provisioning profiles from the device and
//    stores them into the existing directory specified by PATH.
//    The files will be stored as UUID.mobileprovision
//    copy UUID PATH  Retrieves the provisioning profile identified by UUID
//    from the device and stores it into the existing directory
//    specified by PATH. The file will be stored as UUID.mobileprovision.
//    remove UUID   Removes the provisioning profile identified by UUID.
//            remove-all    Removes all installed provisioning profiles.
//    dump FILE     Prints detailed information about the provisioning profile
//    specified by FILE.

    @CommandLine.Option(
            names = {"-l", "--list"},
            description = "List all installed apps.")
    private boolean listApps;


    @CommandLine.Option(
            names = {"-i", "--install"},
            description = "Install aprovision to devices",
            paramLabel = "provisoon PATH")
    private String installPath;



    @CommandLine.Option(
            names = {"-c", "--copy"},
            description = "Retrieves the provisioning profile identified by UUID",
            paramLabel = "IPA_PATH")
    private String copyPath;

    @CommandLine.Option(
            names = {"-C", "--copyOne"},
            description = "Install an APK on the device.",
            paramLabel = "IPA_PATH")
    private String copyId;


    @Override
    public void run() {
        super.run();
        if (listApps) {
            list();
        } else if (copyPath != null) {
            try {
                copy(copyPath);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        } else if (installPath != null) {
            install(installPath);
        }

    }

    private  List<ProvisioningProfile> getAllProvision() {
        try (Ideviceprovision ideviceprovision = new Ideviceprovision(deviceId)) {
            List<ProvisioningProfile> list = ideviceprovision.getAllProvisions();
            return  list;
        } catch (Exception e) {

        }

        return null;
    }

    private void list() {
        List<ProvisioningProfile> list = getAllProvision();
        if (list.isEmpty() ){
            MyLogger.logError("no provision installed on devices");
        } else {
            MyLogger.logInfo("Device has " + list.size() + " provisioning profiles installed:");

            for (ProvisioningProfile p: list) {
                MyLogger.logInfo(p.getUuid());
            }
        }

    }

    private void copy(String fileId,String targetPath) throws IOException {
        var file = new File(copyPath);
        if (!file.isDirectory()) {
            MyLogger.logError("target is not folder");
            return;
        }

         List<ProvisioningProfile> list = getAllProvision();

        for (ProvisioningProfile p: list) {
            var uuid = p.getUuid();
            if (uuid.equalsIgnoreCase(fileId)) {
                var pName = uuid + ".mobileprovision";
                var cmdData = p.getCmsData();
                var fileName = targetPath + File.separator + pName;

                FileUtils.writeByteArrayToFile(new File(fileName), cmdData);
                return;
            }

        }

    }

    private void copy(String targetPath) throws IOException {
        var file = new File(copyPath);
        if (!file.isDirectory()) {
            MyLogger.logError("target is not folder");
            return;
        }

        List<ProvisioningProfile> list = getAllProvision();

        for (ProvisioningProfile p: list) {
            var uuid = p.getUuid();
            var pName = uuid + ".mobileprovision";
            var cmdData = p.getCmsData();
            var fileName = targetPath + File.separator + pName;

            FileUtils.writeByteArrayToFile(new File(fileName), cmdData);


        }

    }

    private void remove(String id) {
        try (Ideviceprovision ideviceprovision = new Ideviceprovision(deviceId)) {
            ideviceprovision.remove(id);
        } catch (Exception e) {

        }
    }

    private void removeAll() {
        try (Ideviceprovision ideviceprovision = new Ideviceprovision(deviceId)) {
             ideviceprovision.removeAll();

        } catch (Exception e) {

        }
    }

    private void install(String filePath) {
        try (Ideviceprovision ideviceprovision = new Ideviceprovision(deviceId)) {
            ideviceprovision.installProvision(filePath);

        } catch (Exception e) {

        }
    }

    private void dump(String id) {
        List<ProvisioningProfile> list = getAllProvision();
        for (ProvisioningProfile p: list) {
            var uuid = p.getUuid();
            if (id.equals(uuid)) {
                var message = p.toString();
                MyLogger.logInfo(message);
                return;
            }
        }

    }



}
