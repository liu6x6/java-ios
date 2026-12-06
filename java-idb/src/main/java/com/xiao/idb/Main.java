package com.xiao.idb;

import com.xiao.idb.utils.MyLogger;
import picocli.CommandLine;

import org.slf4j.LoggerFactory;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

@CommandLine.Command(name = "idb",
        mixinStandardHelpOptions = true,
        version = "1.0.0",
        description = "A command-line tool similar to adb. but for ios",
        subcommands = {DevicesCommand.class,
                RebootCommand.class,
                DeviceInfoCommand.class,
                AppCommand.class,
                ScreenshotCommand.class,
                WebInspectorCommand.class,
                DiagnosticsCommand.class,
                LogCommand.class,
                CrashreportCommand.class,
                ProvisionCommand.class,
                PSCommand.class,
                PortForward.class,
                RunTestCommand.class,
                ImageMounterCommand.class,
                FileShellCommand.class,
                OSLogCommand.class
})

public class Main implements Runnable {

    public static void disableIostoolsLogging() {

        Logger iOSToolLogger = (Logger) LoggerFactory.getLogger("com.xiao.ios");
        iOSToolLogger.setLevel(Level.OFF);

        Logger NettyLogger = (Logger) LoggerFactory.getLogger("io.netty");
        NettyLogger.setLevel(Level.OFF);
    }

    @CommandLine.Option(
            names = {"-d", "--debug"},
            description = "Enable debug mode.")
    boolean debug;

    public static void main(String[] args) {
        if (args.length == 0) {
            // Print help when no arguments are provided
            CommandLine.usage(new Main(), System.out);
            System.exit(0);
        }
        disableIostoolsLogging();

        int exitCode = new CommandLine(new Main()).execute(args);
        MyLogger.cleanup();
        System.exit(exitCode);
    }

    @Override
    public void run() {
        // This will be executed if no subcommand is provided
        MyLogger.logInfo("No subcommand provided. Use 'myapp --help' to see available options.");
    }
}