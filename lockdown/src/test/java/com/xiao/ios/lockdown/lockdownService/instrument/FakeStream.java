package com.xiao.ios.lockdown.lockdownService.instrument;

import com.xiao.ios.usbmuxd.muxdMessage.Stream;

import java.io.*;
import java.net.Socket;
import java.util.*;

/*
this class is only for test
 */
public class FakeStream extends Stream {

    private  String fileName;
    private File file;

    ByteArrayOutputStream byteArrayOutputStream;
    FileInputStream fileInputStream;
    SequenceInputStream sequenceInputStream;

    public FakeStream(String fileName) throws FileNotFoundException {
        super(new Socket(), "FakeStream", "FakeStream");
        this.fileName = fileName;
        file = new File(fileName);
        prepareStream();
    }
    public FakeStream() {
        super(new Socket(), "FakeStream", "FakeStream");
    }

    private void prepareStream() throws FileNotFoundException {
        byteArrayOutputStream = new ByteArrayOutputStream();
        fileInputStream = new FileInputStream(file);
    }

    public void reset() {
        // clean all of the streams
        file = null;
        fileInputStream = null;
        sequenceInputStream = null;
        byteArrayOutputStream.reset();
    }

    public int available() throws IOException {
       return sequenceInputStream.available();
    }
    @Override
    public InputStream getInputStream() throws IOException {

        if (sequenceInputStream != null) {
            return sequenceInputStream;
        }

         return fileInputStream;

    }

    public byte[] getWrittenMessage()  {
        return byteArrayOutputStream.toByteArray();
    }

    @Override
    public OutputStream getOutputStream() throws IOException {
        return byteArrayOutputStream;
    }

    public void addFiles(String [] files) throws FileNotFoundException {
        var inputStreams = new ArrayList<FileInputStream>();
        for (var f : files) {
            var fileInputStream = new FileInputStream(f);
            inputStreams.add(fileInputStream);
        }

        Enumeration<FileInputStream> enumeration = Collections.enumeration(inputStreams);

        sequenceInputStream = new SequenceInputStream(enumeration);
    }

    public void addFiles(List<String> files) throws FileNotFoundException {
        var inputStreams = new ArrayList<FileInputStream>();
        for (var f : files) {
            var fileInputStream = new FileInputStream(f);
            inputStreams.add(fileInputStream);
        }

        Enumeration<FileInputStream> enumeration = Collections.enumeration(inputStreams);

        sequenceInputStream = new SequenceInputStream(enumeration);
    }

}
