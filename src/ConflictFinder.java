import java.io.IOException;  // This is just used for the checked exceptions that my operations COULD throw
import java.nio.file.*;  // This is necessary for paths, it allows me to do all the recursive folder scans
import java.util.*;  // this brings in all the utils, especially ones I need like Map, List, LinkedHashMap, Array:List,etc.
import java.util.stream.Stream; // I need this for Files.walk
// New Imports for making a Log section in code
import java.nio.charset.StandardCharsets;  // for file encoding
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
// Last two are just used to give a time stamp
import java.net.URISyntaxException; // We use this import to make JAR's web location into a file path location so we can actually save the log correctly

public class ConflictFinder {
    public static void main(String[] args) throws IOException {
        Path lml = Paths.get("LML").toAbsolutePath().normalize();
        // Setting lml stored in a variable because I use it more than once
        // Using normalize to clean up stray periods within the path
        if (!Files.isDirectory(lml)) {
            // System.out.println("LML directory not found.");
            // System.in.read();
            IO.println("LML directory not found");
            IO.readln("\nPress ENTER to exit.");
            return;
        }
        // This just says that if there is no files in the directory, we print that LML directory isn't found
        // If LML wasn't here in V1 I'm pretty sure it would have crashed. (NoSuchFileException)
        Map<String, List<String>> byName = new LinkedHashMap<>();
        // Linked just prints the conflicts in the order it was found (better for structure)
        List<Path> all;
        try (Stream<Path> stream = Files.walk(lml)) {
            all = stream.filter(Files::isRegularFile).toList();
        }
        // I never closed the stream in version 1 (closing it with "try" automatically)
        // Using the new stream import for this
        for (Path p : all) {
            String name = p.getFileName().toString();
            String dir = p.getParent().getFileName().toString(); // Looking back I should've just added this earlier, but here we get the folder a file sits in
            // toString just turns that into text to search it, and lower case makes everything lowercase, really just makes all my checking easier.
            if (name.equals("install.xml") // every RDR2 mod uses this to stream its files
                    || name.equals("desktop.ini") // windows automatically makes this for some reason
                    || dir.contains("holstering animation") // this is a specific edge case for a few mods that use this name (not sure why it is used but just covering it)
                    || dir.contains("stream")
                    || dir.contains("replace")) {
                // Stream and Replace are priority folders within LML, will explain later
                continue; // we just skip these files
            }
            if (!byName.containsKey(name)) {
                byName.put(name, new ArrayList<>());
            }
            byName.get(name).add(p.toString());
        }

        // Changes being made for log, using Arraylist
        // Going to use a method where the lines shown will be listed AND saved to a file
        List<String> report = new ArrayList<>();

        boolean foundConflict = false;
        for (String name : byName.keySet()) {
            List<String> paths = byName.get(name);
            if (paths.size() > 1) {
                if (!foundConflict) {
                    // System.out.println("The following files have conflicts:");
                    report.add("The following files have conflicts:");
                    foundConflict = true;
                }

                // System.out.println(name);
                report.add(name);
                for (String path : paths) {
                    // System.out.println("\t" + path);
                    report.add("\t" + path);
                }
            }
        }
        // Prints the header once if there is one, and I make flag start as false so that when I print the header it flips to true
        if (!foundConflict) {
            report.add("No conflicts found.");
        }

        // New Section
        boolean replaceMessage = false; // This is just to track the replace warnings
        Path replace = lml.resolve("replace"); // This section just detects the replace folder (a special folder used for certain files within LML)
        if (Files.isDirectory(replace)) {
            List<Path> replaceFiles;
            try (Stream<Path> stream = Files.walk(replace)) {
                replaceFiles = stream.filter(Files::isRegularFile).toList();
            }
            // Walks through or "scans" the folder (no exclusion rules)
            for (Path rf : replaceFiles) {
                String name = rf.getFileName().toString();

                if (!byName.containsKey(name)) {
                    continue;
                }
                // this is asking, is there any file within the replace folder that can be found outside of it
                List<String> existing = byName.get(name);

                boolean alreadyInReplace = false;
                for (String path : existing) {
                    if (path.contains("replace")) {
                        alreadyInReplace = true;
                    }
                }
                if (alreadyInReplace) {
                    continue;
                }
                // So if any of the matching paths contain 'replace', I'm just skipping the warning

                replaceMessage = true;
                report.add("Potential conflict with file " + name + " in replace folder:"); // using report.add for this section
                report.add("\t" + rf);
                for (String path : existing) {
                    report.add("\t" + path);
                }
                // This final section of code prints a warning message if a file in 'replace' conflicts with something outside of it
            }
        }

        for (String line: report) {
            IO.println(line);
        }
        // This now just shows the collected report to our screen

        // Offer log feature, needs to be varied on results
        if(foundConflict || replaceMessage) {
            String question = IO.readln("\nCreate report log? (y/n): ");
            if (question != null && (question.trim().equalsIgnoreCase("y") || question.trim().equalsIgnoreCase("yes"))) {
                try {
                    String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")); // Using recommended time format, I might shorten it later?
                    // Path reportLog = lml.getParent().resolve("report-log-" + time + ".txt"); //  lml.getParent() gets the directory of where this EXE is located, then puts this log there
                    // So this doesn't work because when I ran it from the batch it was checking it as if it started somewhere else
                    // New version (checking folder where Jar/Exe lives in
                    Path code = Paths.get(ConflictFinder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                    Path reportFolder = Files.isRegularFile(code) ? code.getParent() : lml.getParent(); // Uses the working folder
                    Path reportLog = reportFolder.resolve("report-log-" + time + ".txt");
                    //Writes all the reports down
                    List<String> line = new ArrayList<>();
                    line.add("ConflictFinder report - " + time);
                    line.add("");
                    line.addAll(report);
                    Files.write(reportLog, line, StandardCharsets.UTF_8);
                    IO.println("Report saved to: " + reportLog);
                } catch (IOException | URISyntaxException e) {  // Now I have to catch URI exception
                    IO.println("Failed to save report log: " + e.getMessage()); // Exception throw
                }
            }
        }

        IO.readln("\nPress Enter to exit...");
    }
}
