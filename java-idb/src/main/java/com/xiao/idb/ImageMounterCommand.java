package com.xiao.idb;

import com.dd.plist.NSDictionary;
import com.xiao.ios.tools.ImageMounter;
import com.xiao.idb.utils.MyLogger;
import com.xiao.idb.utils.XPCHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.File;
import java.util.List;


@CommandLine.Command(name = "imagemounter",
        description = "Mount, list, or unmount a disk image on the device.")
public class ImageMounterCommand extends BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(ImageMounterCommand.class);

    @CommandLine.Parameters(
            paramLabel = "FOLDER_NAME",
            description = "Image Folder name which should contain the i",
            arity = "0..1"
    )
    private String fileName;


    @CommandLine.Option(
            names = {"-l", "--list"},
            description = "List all installed apps.")
    private boolean list;

    @CommandLine.Option(
            names = {"-m", "--mount"},
            description = "List all installed apps.")
    private boolean mount;


    @CommandLine.Option(
            names = {"-U", "--umount"},
            description = "List all installed apps.")
    private boolean umount;


    @CommandLine.Option(
            names = {"-s", "--status"},
            description = "List all installed apps.")
    private boolean status;

    @Override
    public void run() {
        super.run();
        if (list) {
            listImage();
        } else if (mount) {
            mountImage();
        } else if (umount) {
            umount();
        } else if (status) {
            checkStatus();
        }
    }

    private void checkStatus() {
        try {
            ImageMounter imageMounter = new ImageMounter(deviceId);
            boolean isMount = imageMounter.isImageMounted();
            MyLogger.logError("device mount status: " + (isMount ? "mounted" : "not mounted"));
        } catch (Exception e) {
            logger.error("failed to checkStatus");
        }

    }

    private void umount() {
        String mountPath = "/Developer";
        if (XPCHelper.isVersionGreatThan17(deviceId)) {
            mountPath = "/System/Developer";
        }

        try(ImageMounter imageMounter = new ImageMounter(deviceId)) {
            imageMounter.umount(mountPath);
        } catch (Exception e) {
            logger.error("failed to list umount image");
        }
    }

    private void listImage() {
        try(ImageMounter imageMounter = new ImageMounter(deviceId)) {
           List<NSDictionary> list1 = imageMounter.list();
            MyLogger.logInfo(list1.stream().map(NSDictionary::toXMLPropertyList).toList().toString());
        } catch (Exception e) {
            logger.error("failed to list mount image");
        }
    }

    // developer-images folder
    private void mountImage() {
        if (fileName == null) {
            MyLogger.logError("need give the image folder");
            return;
        }
        File f = new File(fileName);
        if (!f.exists()) {
            MyLogger.logError("image folder is not exist");
            return;
        }
        if (!f.isDirectory()) {
            MyLogger.logError("image folder is not a folder");
            return;
        }

        try(ImageMounter imageMounter = new ImageMounter(deviceId)) {
            imageMounter.mountImage(fileName,false);
        } catch (Exception e) {
            logger.error("failed to mount image");
        }

    }


}
