package com.xiao.idb;


import com.xiao.idb.utils.HexDump;
import com.xiao.idb.utils.MyLogger;
import com.xiao.ios.lockdown.lockdownService.afc.AFCException;
import com.xiao.ios.lockdown.lockdownService.afc.message.FileInfo;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.tools.IdeviceAddDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.List;
import java.util.Scanner;

@CommandLine.Command(
        name = "shell",
        description = """
                go to path like shell
                supported ls cd cd mv tree
                use help to show all commands
                use exit to stop
                """
)

public class FileShellCommand  extends  BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(FileShellCommand.class);

    @CommandLine.Option(
            names = {"-c","--container"},
            description = "Access container of given app",
            paramLabel = "BUNDLE_ID"
    )
    private String appid2;

    @CommandLine.Option(
            names = {"-d","--documents"},
            description = "Access Documents directory of given app.",
            paramLabel = "BUNDLE_ID"
    )
    private String appid;

    private String deviceBasePath = "/";
    private String bundleId ;
    private List<String> currentFileList;


    @Override
    public void run() {
        super.run();
        if (appid == null && appid2 == null) {

        }
        else if (appid != null) {
            // document
            deviceBasePath = "/Documents";
            bundleId = appid;

        } else if (appid2 != null) {
            deviceBasePath = "/";
            bundleId = appid2;
        }

        try {
            gotoFolder(deviceBasePath);
        } catch (Exception e) {
            logger.error("failed to start the shell for {}",deviceBasePath,e);
        }

    }

    private IdeviceAddDocument document;

    public void gotoFolder(String folder) throws DeviceScreenLockException, IOException, LockdownException {
        document = new IdeviceAddDocument(deviceId,bundleId);
        List<String> list = document.list(deviceBasePath);
        logger.debug("{}",list);

        shell();

    }

    private String getList(String path) {
        var result = "";
        try {
            List<String> list = document.list(deviceBasePath);
            currentFileList = list;
            for (String s : list) {
                if (s.equalsIgnoreCase(".") || s.equalsIgnoreCase("..")) {
                    continue;
                }
                result +=  s + "\n";
            }
            return result;
        } catch (Exception e) {
            logger.error("Could not get list for {}",path);
        }
        return "";
    }

    public void shell() {
        MyLogger.logInfo("welcome enter Shell mode. deviceID: " + deviceId);
        MyLogger.logInfo("type 'help' to chcek more，type 'exit' out");


        File currentDir = new File(System.getProperty("user.dir"));
        Scanner scanner = new Scanner(System.in);

        while (true) {

            MyLogger.logInfo(deviceBasePath + " $:");
            String input = scanner.nextLine().trim();
//            String list = getList(deviceBasePath);
//            MyLogger.logInfo(list);
            if (input.isEmpty()) {
                continue;
            }

            String[] tokens = input.split("\\s+");
            String command = tokens[0];

            switch (command) {
                case "exit":
                    MyLogger.logInfo("exit Shell 模式");
                    return;
                case "help":
                    printHelp();
                    break;
                case "pwd":
                    MyLogger.logInfo(deviceBasePath);
                    break;
                case "ls":
                    listFiles();
                    break;
                case "cd":
                    if (tokens.length < 2) {
                        MyLogger.logError("cd need one parameter");
                    } else {
                        String target = tokens[1];
                        cd(target);
                    }
                    break;
                case "get":
                    if (tokens.length < 2) {
                        MyLogger.logError("get need sources target");
                    } else {
                        String sourcePath = tokens[1];
                        String targetPath = tokens.length > 2 ? tokens[2] : Paths.get("").toAbsolutePath().toString();
                        getFile(sourcePath, targetPath);
                    }
                    break;
                case "put":
                    if (tokens.length < 2) {
                        MyLogger.logError("put need one parameter");
                    } else {
                        String localFile = tokens[1];
                        putFile(localFile);
                    }
                    break;
                case "tree":
                    tree();
                    break;
                case "mv":
                    if (tokens.length < 3) {
                        MyLogger.logError("mv need the source and target");
                    } else {
                        String source = tokens[1];
                        String target = tokens[2];
                        moveFile(source, target);
                    }
                    break;
                case "rm":
                    if (tokens.length < 2) {
                        MyLogger.logError("rm need one parameter");
                    } else {
                        String target = tokens[1];
                        removeFileOrDir(target);
                    }
                    break;
                case "mkdir":
                    if (tokens.length < 2) {
                        MyLogger.logError("mkdir meed one parameter");
                    } else {
                        String target = tokens[1];
                        mkdir(target);
                    }
                    break;
                case "info":
                        info();
                    break;
                case "cat":
                    if (tokens.length < 2) {
                        MyLogger.logError("cat need a file name");
                    } else {
                        String target = tokens[1];
                        cat(target);
                    }
                    break;
                case "hexdump":
                    if (tokens.length < 2) {
                        MyLogger.logError("hexdump need a file name");
                    } else {
                        String target = tokens[1];
                        dump(target);
                    }
                    break;

                default:
                    MyLogger.logWarning("unknown: " + command + "，type 'help' to check more");
                    break;
            }
        }
    }

    private void dump(String fileName) {
        if (!currentFileList.contains(fileName)) {
            logger.error("Target is not exist");
            MyLogger.logError("target is not exist");
            return;
        }
        String target = resolve(fileName);

        FileInfo fileInfo = null;
        try {
            fileInfo = document.info(target);
        } catch (Exception e) {
            logger.error("Could not get fileInfo",e);
            MyLogger.logError("Could not get fileInfo");
            return;
        }
        if (fileInfo.isDir()) {
            logger.error("{} is a folder",fileName);
            MyLogger.logError("target is a folder");
        } else {
            try {
                byte[] data = document.pullFile(target);

                String decodedString = HexDump.hexDump(data);
                MyLogger.logInfo(decodedString);

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

    }

    private void cat(String fileName) {
        if (!currentFileList.contains(fileName)) {
            logger.error("target is not exist");
            MyLogger.logError("target is not exist");
            return;
        }
        String target = resolve(fileName);

        FileInfo fileInfo = null;
        try {
            fileInfo = document.info(target);
        } catch (Exception e) {
             logger.error("Could not get fileInfo",e);
             MyLogger.logError("Could not get fileInfo");
             return;
        }
        if (fileInfo.isDir()) {
            logger.error("{} is a folder",fileName);
            MyLogger.logError("target is a folder");
        } else {
            try {
                byte[] data = document.pullFile(target);
                String decodedString = new String(data, StandardCharsets.UTF_8);
                MyLogger.logInfo(decodedString.trim());

            } catch (Exception e) {
                throw new RuntimeException(e);
            }

        }

    }

    private void info() {
        try {
           FileInfo info = document.info(deviceBasePath);
           MyLogger.logInfo("info: \n " + info.toString());
        } catch (DeviceScreenLockException | IOException | LockdownException | AFCException e) {
            logger.error("Could not get info {} ",deviceBasePath,e);
        }
    }

    private void cd(String target) {
        if ("..".equalsIgnoreCase(target)) {
            logger.debug("need go to parent folder");

            if (!deviceBasePath.equalsIgnoreCase( "/")) {

                Path p = Paths.get(deviceBasePath);
                String parentDirectory = p.getParent().toString();
                //deviceBasePath.substring(0, target.lastIndexOf("/"));
                logger.debug(parentDirectory);
                deviceBasePath = parentDirectory;

            } else {
                MyLogger.logWarning("Already /");
            }
            listFiles();
        } else {
            logger.debug("need cd to {}",target);
            var temp = resolve(target);
            FileInfo info;
            try {
                info = document.info(temp);
                if (!info.isDir()) {
                    MyLogger.logError("Not a dir: " + target);
                    return;
                }
            }  catch (DeviceScreenLockException | IOException | LockdownException | AFCException e) {
                logger.error("Could not get info {} ",temp,e);
                MyLogger.logError("Folder is not exit: " + target);
                return;
            }

            if (currentFileList.contains(target)) {
                deviceBasePath = resolve(target);
                listFiles();
            } else {
                MyLogger.logError("Folder is not exit: " + target);
            }
        }
    }

    private void mkdir(String name){
        var target = resolve(name);
        try {
            document.mkdir(target);
        } catch ( DeviceScreenLockException | IOException | LockdownException  e){
            logger.error("Could create folder {} at {}",name, deviceBasePath,e);
        }

    }

    private void removeFileOrDir(String target) {
        if (!currentFileList.contains(target)) {
            MyLogger.logError("file is not exist: " + target);
            return;
        }
        try {
            var file = resolve(target);
            document.remove(file);
        } catch (DeviceScreenLockException | IOException | LockdownException e) {
            logger.error("Could not remove file {}", target,e);
        }

    }

    private String resolve(String source) {
         var deviceTarget = deviceBasePath;
        if (!deviceBasePath.equalsIgnoreCase("/")) {
             deviceTarget += "/";
        }
        deviceTarget += source;
        return deviceTarget;
    }

    private void moveFile(String source, String target) {
        if (!currentFileList.contains(source)) {
            MyLogger.logError("no source file " + source);
            return;
        }

        if (currentFileList.contains(target)) {
            MyLogger.logError("current file already has " + target);
            return;
        }
        try {
            var deviceSource = resolve(source);
            var deviceTarget = resolve(target);

            document.rename(deviceSource,deviceTarget);
        } catch (DeviceScreenLockException | IOException | LockdownException  e) {
            logger.error("could not rename {}  at {}",source,deviceBasePath,e);
        }

    }

    private void tree() {
        try {
           String treeString = document.tree(deviceBasePath);
           MyLogger.logInfo(treeString);
        } catch (DeviceScreenLockException | IOException | LockdownException | AFCException e) {

            logger.error("could not get tree for {}",deviceBasePath,e);
        }
    }


    private void printHelp() {
        MyLogger.logInfo("all commands：");
        MyLogger.logInfo("  ls         : list all files and dirs");
        MyLogger.logInfo("  cd <dir>   : eg cd folder");
        MyLogger.logInfo("  cd ..      : cd to parent folder");
        MyLogger.logInfo("  pwd        : show the full path");
        MyLogger.logInfo("  mkdir <dir>: create a folder");
        MyLogger.logInfo("  rm <file>  :  ");
        MyLogger.logInfo("  get <file> [target]  : pull a file form device to local");
        MyLogger.logInfo("  put <file> [target]  : push a file from local to device");
        MyLogger.logInfo("  help       : show help info");
        MyLogger.logInfo("  exit       : exit Shell mode");
    }

    private void listFiles() {
       String result = getList(deviceBasePath);
        MyLogger.logInfo(result);
    }

    private void listFiles(File directory) {
        File[] files = directory.listFiles();
        if (files != null && files.length > 0) {
            for (File file : files) {

                if (file.isDirectory()) {
                    MyLogger.logInfo(file.getName() + "/");
                } else {
                    MyLogger.logInfo(file.getName());
                }
            }
        } else {
            MyLogger.logWarning("file not exist ot other error");
        }
    }

    private void getFile(String source, String targetPath) {
        // Simulate device file path (this would be replaced with actual device logic)
        String fullPath = resolve(source);

        if (!currentFileList.contains(source)) {
            MyLogger.logError("file not exit " + source);
            return;
        }

        try {
            FileInfo fileInfo = document.info(fullPath);
            if (fileInfo.isDir()) {
                document.copyFiles(fullPath,targetPath);
            } else {
                document.pullFile(fullPath,targetPath);
            }

        } catch (DeviceScreenLockException | IOException | LockdownException | AFCException e) {
            logger.error("could not get fileInfo or could not pull file",e);
        }

    }


    private void putFile(String local)  {
        if (appid == null) {
            logger.error("push file only support for APP Documents");
            MyLogger.logError("push file only support for Document");
            return;
        }
        var localFile =  new File(local);
        if (!localFile.exists() || !localFile.isFile()) {
            MyLogger.logError("file not exit " + localFile);
            return;
        }

        try {
            document.pushFileToDocument(local);
        } catch ( DeviceScreenLockException | IOException | LockdownException e) {
            logger.error("Could not push file to document");
        }
    }
}

