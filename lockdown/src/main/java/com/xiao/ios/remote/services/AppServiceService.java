package com.xiao.ios.remote.services;


import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSDictionary;
import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.remote.RsdDevice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;

public class AppServiceService extends CoreDeviceService {
    public static final String ServerName = "com.apple.coredevice.appservice";
    public static final String Feature_Launchapplication = "com.apple.coredevice.feature.launchapplication";
    public static final String Feature_Listprocess = "com.apple.coredevice.feature.listprocesses";

    public static final String Feature_ListRoots= "com.apple.coredevice.feature.listroots";

    public static final String Feature_Rebootdevices = "com.apple.coredevice.feature.rebootdevice";
    public static final String Feature_SendSignal = "com.apple.coredevice.feature.sendsignaltoprocess";
    public static final String Feature_Monitorprocesstermination= "com.apple.coredevice.feature.monitorprocesstermination";
    public static final String Feature_Uninstallappn= "com.apple.coredevice.feature.uninstallapp";

    public static final String Feature_Listapps = "com.apple.coredevice.feature.listapps";

    public static final String Feature_Spanexecutable = "com.apple.coredevice.feature.spawnexecutable";



    private static final Logger logger = LoggerFactory.getLogger(AppServiceService.class);

//    private RemoteXPCConnection connection;



    public AppServiceService(RsdDevice rsdDevice) throws IOException {
        super(ServerName,rsdDevice.trustedRsd);
    }

    /*
    {
    "isInternal": false,
    "path": "/System/Library/CoreServices/AssistiveTouch.app",
    "isAppClip": false,
    "bundleVersion": "1.0",
    "name": "AssistiveTouch",
    "isFirstParty": true,
    "isRemovable": false,
    "bundleIdentifier": "com.apple.assistivetouchd",
    "isDeveloperApp": false,
    "version": "1.0",
    "isHidden": false
    }
     */

    public void listApps() throws XPCException, InterruptedException {
        Map<String,Object> inputs = Map.of(
                "includeAppClips", false,
                "includeRemovableApps", false,
                "includeHiddenApps", false,
                "includeInternalApps", false,
                "includeDefaultApps", true);

        HashMap<String,Object> response = (HashMap<String,Object>)invoke(Feature_Listapps,inputs);

        ArrayList<HashMap<String,Object>> output =  (ArrayList<HashMap<String,Object>>)response.get("CoreDevice.output");
        logger.info("get response.output = {}",output);
        for (HashMap<String,Object> map : output ) {
           logger.info("{");
             for (Map.Entry<String,Object> entry : map.entrySet()) {
                 String key = entry.getKey();
                 Object value = entry.getValue();
                 logger.info("{} : {}",key,value);
             }
           logger.info("}");
        }

    }

    public void launchApp(String bundleId) throws XPCException, InterruptedException, IOException {
        var options = new NSDictionary();
        byte[] bytes = BinaryPropertyListWriter.writeToArray(options);


        Map<String,Object> inputs = Map.of(
                "applicationSpecifier", Map.of(
                        "bundleIdentifier", Map.of(
                                "_0",bundleId
                                )
                        ),
                "options", Map.of(
                        "arguments", List.of(),
                        "environmentVariables", Map.of(),
                        "standardIOUsesPseudoterminals",true,
                        "startStopped",false,
                        "terminateExisting",true,
                        "user", Map.of(
                                "shortName","mobile"
                        ),
                        "platformSpecificOptions",bytes //  need a plist as data
                ),
                "standardIOIdentifiers", Map.of()
                );

        var response = invoke(Feature_Launchapplication,inputs);
        Map<String,Object> output =  (Map<String,Object>)response.get("CoreDevice.output");
        logger.info("get response.output = {}",output);

    }

    // using this one for launch iOS17+
    public long launchApp(String bundleId,List arguments,Map environmentVariables,UUID uuid,NSDictionary options) throws XPCException, InterruptedException, IOException {

        byte[] bytes = BinaryPropertyListWriter.writeToArray(options);


        Map<String,Object> inputs = Map.of(
                "applicationSpecifier", Map.of(
                        "bundleIdentifier", Map.of(
                                "_0",bundleId
                        )
                ),
                "options", Map.of(
                        "arguments", arguments,
                        "environmentVariables", environmentVariables,
                        "platformSpecificOptions",bytes,
                        "standardIOUsesPseudoterminals",true,
                        "startStopped",false,
                        "terminateExisting",true,
                        "user", Map.of(
                                "active",true
                        )
//                        "workingDirectory",new XPCNull()
                ),
                "standardIOIdentifiers", Map.of(
                        "standardInput",uuid,
                        "standardOutput",uuid,
                        "standardError",uuid
                )
        );

        var response = invoke(Feature_Launchapplication,inputs);
        Map<String,Object> output = (Map<String,Object>)response.get("CoreDevice.output");
        logger.info("get response.output = {}",output);

        Map<String,Long> processToken = (Map<String, Long>) output.get("processToken");
        long pid = processToken.get("processIdentifier");

        return pid;
    }


    public void sendSignalToProcess(int pid,int signal) throws XPCException, InterruptedException {
        Map input = Map.of(
                "process", Map.of(
                        "processIdentifier", pid
                ),
        "signal",signal
        );
        var response = invoke(Feature_SendSignal,input);
        List<Map<String,Object>> output =  (List<Map<String,Object>>) response.get("CoreDevice.output");

        logger.info("get response.output = {}",output);
    }

    public void monitorProcessTermination(int pid) throws XPCException, InterruptedException {
        Map input = Map.of(
                "processToken", Map.of(
                        "processIdentifier", pid
                )
        );
        var response = invoke(Feature_Monitorprocesstermination,input);
        List<Map<String,Object>> output =  (List<Map<String,Object>>) response.get("CoreDevice.output");

        logger.info("get response.output = {}",output);
    }

    public void uninstallApp(String bundleId) throws XPCException, InterruptedException {
        Map input = Map.of(
                "bundleIdentifier",bundleId
        );
        var response = invoke(Feature_Uninstallappn,input);
        List<Map<String,Object>> output =  (List<Map<String,Object>>) response.get("CoreDevice.output");

        logger.info("get response.output = {}",output);
    }


    public List<String> listProcesses() throws XPCException, InterruptedException {
        var response = invoke(Feature_Listprocess,Map.of());
        Map<String,Object> output1 =  (Map<String,Object>) response.get("CoreDevice.output");


        List<Map<String,Object>> processTokens =  (List<Map<String,Object>>) output1.get("processTokens");
        //processTokens
        logger.info("get response.output = {}",processTokens);
        return null;
    }


    public List<String> listRoots() throws XPCException, InterruptedException {
        var response = invoke(Feature_ListRoots,Map.of());
        List<Map<String,Object>> output = (List<Map<String,Object>>) response.get("CoreDevice.output");
        //processTokens
        logger.info("get response.output = {}",output);
        return null;
    }




}
