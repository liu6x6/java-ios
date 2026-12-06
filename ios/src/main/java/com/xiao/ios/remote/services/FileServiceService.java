package com.xiao.ios.remote.services;

import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

/*
should be the new AFC services to upload and download file

 */
public class FileServiceService extends CoreDeviceService {

    private static final Logger logger = LoggerFactory.getLogger(FileServiceService.class);

    private static final String ServerName = "com.apple.coredevice.fileservice.control";
    public static final String Feature_GetDispalyInfo = "com.apple.coredevice.feature.getdisplayinfo";
    public static final String Feature_GetDeviceInfo = "com.apple.coredevice.feature.getdeviceinfo";

    private String session;
    private String domain;
    private String identifier;

    public FileServiceService(RsdDevice rsdDevice, String domain, String identifier) throws IOException {
        super(ServerName, rsdDevice.trustedRsd);
        this.domain = domain;
        this.identifier = identifier;

    }

    @Override
    public void connect() throws IOException {
        super.connect();
        // will get a new SessionId
        Map input = Map.of(
                "Cmd", "CreateSession",
                "Domain", domain,
                "Identifier", this.identifier,
                "Session", "",
                "User","mobile"
        );
        Map<String,Object> response = null;
        try {
            response = (Map<String,Object>)sendReceiveRequest(input);
        } catch (XPCException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        this.session = (String) response.get("NewSessionID");

    }


    public void retrieve_directory_list(String path) throws XPCException, InterruptedException {
        Map input = Map.of(
            "Cmd","RetrieveDirectoryList",
                "MessageUUID", UUID.randomUUID().toString(),
            "Path",path,
            "SessionID", this.session
         );

        Map<String,Object> response = (Map<String,Object> )sendReceiveRequest(input);
        var fileList = response.get("FileList");

    }

    public byte[] retrieveFile(String path) throws IOException, XPCException, InterruptedException {
        Map input = Map.of(
                "Cmd","RetrieveFile",
                "Path",path,
                "SessionID",this.session
        );

        Map<String,Object> response = (Map<String,Object> )sendReceiveRequest(input);



    var data_service = rsd.getServicePort("com.apple.coredevice.fileservice.data");
    // start a tcp connect and read and write data?
//    reader,writer =
//    await asyncio.
//
//    open_connection(self.service.address[0], data_service)
//        writer.write(b"rwb!FILE"+struct.pack(">QQQQ",response["Response"],0,response["NewFileID"],0))
//    await writer.
//
//    drain()
//
//    await reader.
//
//    readexactly(0x24)
//        return
//    await reader.
//
//    readexactly(struct.unpack(">I", await reader.readexactly(4))[0])
        return null;
}

    public  void propose_empty_file(String path, int file_permissions, int uid, int gid,int creation_time, int last_modification_time) throws XPCException, InterruptedException {
        Map input = Map.of(
                "Cmd", "ProposeEmptyFile",
                "FileCreationTime", creation_time,
                "FileLastModificationTime", last_modification_time,
                "FilePermissions", file_permissions,
                "FileOwnerUserID", uid,
                "FileOwnerGroupID", gid,
                "Path", path,
                "SessionID", this.session
        );

        Map<String,Object> response = (Map<String,Object> )sendReceiveRequest(input);


    }

    public Map sendReceiveRequest(Map request) throws XPCException, InterruptedException {
        Map response= this.service.sendAndReceive(request);

        var encoded_error = response.get("EncodedError");
        if (encoded_error != null) {
            var localized_description=response.get("LocalizedDescription");
            logger.error("error");
        }

//        if localized_description is not None:
//        raise CoreDeviceError(localized_description)
//        raise CoreDeviceError(encoded_error)
        return response;

        }


}
