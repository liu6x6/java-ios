package com.xiao.idb;


import com.xiao.idb.utils.MyLogger;
import com.xiao.ios.tools.IdeviceCrashreport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.File;
import java.nio.file.Paths;


@CommandLine.Command(name = "crashreport", description = "collect ios device crash log")
public class CrashreportCommand extends BaseCommand {


    private static final Logger logger = LoggerFactory.getLogger(CrashreportCommand.class);

    @CommandLine.Option(
            names = {"-k", "--keep"},
            description = "keep all crashreports")
    private boolean isKeep;


    @CommandLine.Option(
            names = {"-t", "--tree"},
            description = "List all crashreports")
    private boolean tree;


    @CommandLine.Option(
            names = {"-e", "--extract"},
            description = "extract raw crash report into separate '.crash' file",
            paramLabel = "isExtract")
    private boolean isExtract;

    @CommandLine.Option(
            names = {"-f", "--filter"},
            description = "filter crash reports by NAME (case sensitive)",
            paramLabel = "FILTER_NAME")
    private String filterName;

    @CommandLine.Parameters(
            paramLabel = "target folder",
            description = "Optional folder name to save the crashreports",
            arity = "0..1"
    )
    private String path;


    @Override
    public void run() {
        super.run();

        if (tree) {
            tree();
        } else if (path != null) {
            collectReports();
        }


    }

    private void tree() {
        try(IdeviceCrashreport ideviceCrashreport = new IdeviceCrashreport(deviceId);) {
            String treeString = ideviceCrashreport.treeReports();
            MyLogger.logInfo(treeString);
        }
        catch (Exception e) {
            logger.error("",e);
        }
    }

    private void collectReports() {
        String outputFileName = path != null ? path : Paths.get("").toAbsolutePath() + File.separator;
        File outputFile = new File(outputFileName);


        if (outputFile.isDirectory()) {
            try(IdeviceCrashreport ideviceCrashreport = new IdeviceCrashreport(deviceId);) {
                ideviceCrashreport.collectReports(path);
            }
            catch (Exception e) {
                logger.error("",e);
            }


        } else {
            logger.error("target folder is not a real folder");
        }
    }

}
