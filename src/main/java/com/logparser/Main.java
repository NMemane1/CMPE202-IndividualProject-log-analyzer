package com.logparser;

/**
 * CLI entry point.
 *
 * Usage:
 *   java -jar log-parser.jar --file <input.txt>
 *
 * Output files (apm.json, application.json, request.json) are written
 * to the current working directory.
 */
public class Main {

    public static void main(String[] args) {
        String inputFile = parseFileArgument(args);
        if (inputFile == null) {
            System.err.println("Usage: java -jar log-parser.jar --file <filename.txt>");
            System.exit(1);
        }

        try {
            LogParserService service = new LogParserService();
            service.process(inputFile, ".");
        } catch (Exception e) {
            System.err.println("Error processing log file: " + e.getMessage());
            System.exit(2);
        }
    }

    /**
     * Extract the value of --file from the args array.
     * Returns null if --file is missing or has no value.
     */
    static String parseFileArgument(String[] args) {
        for (int i = 0; i < args.length - 1; i++) {
            if ("--file".equals(args[i])) {
                return args[i + 1];
            }
        }
        return null;
    }
}
