package com.xiao.ios.lockdown.lockdownService.ostrace;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public class SyslogEntryTest {


    private String entry1;
    private String entry2;
    private String entry3;

    private String debug;
    private String notice;
    private String info;
    private String warning;
    private String error;
    private String fault;
    private String critical;
    private String trace;

    private String test1;


    @BeforeMethod
    public void setup() {
        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        String entrysBinFolder = mockResourcesPath + File.separator + "osEntry" + File.separator;

        entry1 = entrysBinFolder + "entry01.bin";
        entry2 = entrysBinFolder + "entry02.bin";
        entry3 = entrysBinFolder + "entry03.bin";

        debug = entrysBinFolder + "debug" + ".bin";
        notice = entrysBinFolder + "notice" + ".bin";
        info = entrysBinFolder + "info"  + ".bin";
        warning = entrysBinFolder + "warning"  + ".bin";
        error = entrysBinFolder + "error"  + ".bin";
        fault = entrysBinFolder + "fault"  + ".bin";
        critical = entrysBinFolder + "critical"  + ".bin";
        trace = entrysBinFolder + "trace"  + ".bin";


        test1 = entrysBinFolder + "test1" + ".bin";
    }

    @Test
    public void test_fromBytes1() throws Exception {

       byte[] data1 = Files.readAllBytes(Path.of(entry1));
       SyslogEntry entry1 = SyslogEntry.fromBytes(data1);


    }

    @Test
    public void test_fromBytes2() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(entry2));
        SyslogEntry entry1 = SyslogEntry.fromBytes(data1);


    }


    @Test
    public void test_fromBytes3() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(entry3));
        SyslogEntry entry1 = SyslogEntry.fromBytes(data1);


    }

    @Test
    public void test1() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(test1));
        SyslogEntry debug = SyslogEntry.fromBytes(data1);

        var time = debug.timestamp.toFormattedString();
        var AppName = Path.of(debug.filename).getFileName();
        var imageName = Path.of(debug.imageName).getFileName();

        Assert.assertEquals(AppName.toString(),"locationd");
        Assert.assertEquals(imageName.toString(),"locationd");

        Assert.assertEquals(debug.message, "CL: notifyClientsWithData (Fallback)");
        Assert.assertEquals(debug.pid, 70);


        Assert.assertEquals(time,"2025-03-22 12:52:06.196833");
        Assert.assertEquals(debug.level, SyslogEntry.Level.Info);
        Assert.assertEquals(debug.toLog(),"2025-03-22 12:52:06.196833 locationd{locationd}[70] <Info>: CL: notifyClientsWithData (Fallback)");

    }

    @Test
    public void test_debug() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(debug));
        SyslogEntry debug = SyslogEntry.fromBytes(data1);

        var time = debug.timestamp.toFormattedString();
        var AppName = Path.of(debug.filename).getFileName();
        var imageName = Path.of(debug.imageName).getFileName();

        Assert.assertEquals(AppName.toString(),"TestLog");
        Assert.assertEquals(imageName.toString(),"TestLog.debug.dylib");

        Assert.assertEquals(debug.message, "this is an debug message");
        Assert.assertEquals(debug.pid, 1680);

        Assert.assertEquals(debug.subsystem, "subsystem");
        Assert.assertEquals(debug.category, "category");
        Assert.assertEquals(time,"2025-03-20 16:46:58.164257");
        Assert.assertEquals(debug.level, SyslogEntry.Level.Debug);
        Assert.assertEquals(debug.toLog(),"2025-03-20 16:46:58.164257 TestLog{TestLog.debug.dylib}[1680] <Debug>: this is an debug message");

    }

    @Test
    public void test_notice() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(notice));
        SyslogEntry debug = SyslogEntry.fromBytes(data1);

        var time = debug.timestamp.toFormattedString();
        var AppName = Path.of(debug.filename).getFileName();
        var imageName = Path.of(debug.imageName).getFileName();

        Assert.assertEquals(AppName.toString(),"TestLog");
        Assert.assertEquals(imageName.toString(),"TestLog.debug.dylib");

        Assert.assertEquals(debug.message, "this is an notice message");
        Assert.assertEquals(debug.pid, 1680);

        Assert.assertEquals(debug.subsystem, "subsystem");
        Assert.assertEquals(debug.category, "category");
        Assert.assertEquals(time,"2025-03-20 16:46:59.433852");
        Assert.assertEquals(debug.level, SyslogEntry.Level.Notice);
        Assert.assertEquals(debug.toLog(),"2025-03-20 16:46:59.433852 TestLog{TestLog.debug.dylib}[1680] <Notice>: this is an notice message");


    }


    @Test
    public void test_error() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(error));
        SyslogEntry debug = SyslogEntry.fromBytes(data1);

        var time = debug.timestamp.toFormattedString();
        var AppName = Path.of(debug.filename).getFileName();
        var imageName = Path.of(debug.imageName).getFileName();

        Assert.assertEquals(AppName.toString(),"TestLog");
        Assert.assertEquals(imageName.toString(),"TestLog.debug.dylib");

        Assert.assertEquals(debug.message, "this is an error message");
        Assert.assertEquals(debug.pid, 1680);

        Assert.assertEquals(debug.subsystem, "subsystem");
        Assert.assertEquals(debug.category, "category");
        Assert.assertEquals(time,"2025-03-20 16:47:00.038508");
        Assert.assertEquals(debug.level, SyslogEntry.Level.Error);
        Assert.assertEquals(debug.toLog(),"2025-03-20 16:47:00.038508 TestLog{TestLog.debug.dylib}[1680] <Error>: this is an error message");

    }

    @Test
    public void test_info() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(info));
        SyslogEntry debug = SyslogEntry.fromBytes(data1);

        var time = debug.timestamp.toFormattedString();
        var AppName = Path.of(debug.filename).getFileName();
        var imageName = Path.of(debug.imageName).getFileName();

        Assert.assertEquals(AppName.toString(),"TestLog");
        Assert.assertEquals(imageName.toString(),"TestLog.debug.dylib");

        Assert.assertEquals(debug.message, "this is an info message");
        Assert.assertEquals(debug.pid, 1680);

        Assert.assertEquals(debug.subsystem, "subsystem");
        Assert.assertEquals(debug.category, "category");
        Assert.assertEquals(time,"2025-03-20 16:46:56.743943");
        Assert.assertEquals(debug.level, SyslogEntry.Level.Info);
        Assert.assertEquals(debug.toLog(),"2025-03-20 16:46:56.743943 TestLog{TestLog.debug.dylib}[1680] <Info>: this is an info message");

    }

    @Test
    public void test_warning() throws Exception {

        byte[] data1 = Files.readAllBytes(Path.of(warning));
        SyslogEntry debug = SyslogEntry.fromBytes(data1);

        var time = debug.timestamp.toFormattedString();
        var AppName = Path.of(debug.filename).getFileName();
        var imageName = Path.of(debug.imageName).getFileName();

        Assert.assertEquals(AppName.toString(),"TestLog");
        Assert.assertEquals(imageName.toString(),"TestLog.debug.dylib");

        Assert.assertEquals(debug.message, "this is an warning message");
        Assert.assertEquals(debug.pid, 1680);

        Assert.assertEquals(debug.subsystem, "subsystem");
        Assert.assertEquals(debug.category, "category");
        Assert.assertEquals(time,"2025-03-20 16:47:01.373902");
        Assert.assertEquals(debug.level, SyslogEntry.Level.Error);
        Assert.assertEquals(debug.toLog(),"2025-03-20 16:47:01.373902 TestLog{TestLog.debug.dylib}[1680] <Error>: this is an warning message");

    }


}
