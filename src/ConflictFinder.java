import java.io.IOException;
import java.nio.file.*;  // This is necessary for paths, it allows me to do all the recursive folder scans
import java.util.*;  // this brings in all the utils, especially ones I need like Map, List, LinkedHashMap, Array:List,etc.
import java.util.stream.Stream; // I need this for Files.walk
// New Imports for making a Log section in code
import java.nio.charset.StandardCharsets;  // for file encoding
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
// Last two are just used to give a time stamp
import java.net.URISyntaxException; // We use this import to make JAR's web location into a file path location so we can actually save the log correctly
// IMPORT FOR NEW SCHEDULE FEATURE ON BRANCH: ALLOW USERS TO MARK/FLAG A FILE AS A NON CONFLICT
import java.util.stream.Collectors; // This will help me write the ignoring list

public class ConflictFinder {
    // This method works just like my log, and just finds where the JAR/EXE is at. (BRANCH)
    private static Path getFolder(Path lml) {
        try {
            Path code = Paths.get(ConflictFinder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.isRegularFile(code) ? code.getParent() : lml.getParent();
        } catch (URISyntaxException e) {
            return lml.getParent();
        }
    }

    public static void main(String[] args) throws IOException {
        Path lml = Paths.get("LML").toAbsolutePath().normalize();
        // Setting lml stored in a variable because I use it more than once
        // Using normalize to clean up stray periods within the path
        if (!Files.isDirectory(lml)) {
            IO.println("LML directory not found");
            IO.readln("\nPress ENTER to exit.");
            return;
        }
        // This just says that if there is no files in the directory, we print that LML directory isn't found
        // If LML wasn't here in V1 I'm pretty sure it would have crashed. (NoSuchFileException)

        // After we check with lml, we load the ignored list right after (BRANCH)
        Path ignoreFile = getFolder(lml).resolve("ignored-conflicts.txt");
        Set<String> ignored = new HashSet<>();
        if (Files.isRegularFile(ignoreFile)) {
            for (String line : Files.readAllLines(ignoreFile, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    ignored.add(trimmed.toLowerCase()); // lowercase because Windows filenames aren't case sensitive
                }
            }
        }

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
        // Remembers which file name each number will refer to (BRANCH)
        List<String> conflictNames = new ArrayList<>();

        boolean foundConflict = false;
        for (String name : byName.keySet()) {
            // THIS SKIPS ANYTHING ON THE IGNORED LIST . . . VERY IMPORTANT (BRANCH)
            if (ignored.contains(name.toLowerCase())) {
                continue;
            }
            List<String> paths = byName.get(name);
            if (paths.size() > 1) {
                if (!foundConflict) {
                    report.add("The following files have conflicts:");
                    foundConflict = true;
                }

                conflictNames.add(name);
                report.add("[" + conflictNames.size() + "] " + name); // I am now making this numbered so that the user is able to pick
                for (String path : paths) {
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
                // Same code as before, importance for replace folder as it ignores it so that things don't get messed up. (BRANCH)
                if (ignored.contains(name.toLowerCase())) {
                    continue;
                }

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

        // IMPORTANT SECTION FOR BRANCH: CODE FOR USER TO PICK CONFLICTS TO IGNORE
        if (!conflictNames.isEmpty()) { // So this code will only run if a conflict was found
            String input = IO.readln("\nEnter numbers for conflicts to ignore (e.g. 1,2), or press ENTER to skip: ");
            if (input != null && !input.isBlank()) { // After prompt this if statement checks their input, if it was null or blank we skip the rest
                List<String> newIgnores = new ArrayList<>(); // Makes an empty list to collect the file names they'd like to ignore
                for (String part : input.split(",")) { // I use .split to "split" the input at each comma, so like "1,2" becomes "1","2"
                    try {
                        int num = Integer.parseInt(part.trim()); // Removes stray spaces and converts string to an actual integer, throws an error if it was not a number
                        if (num >= 1 && num <= conflictNames.size()) { // So what happens here is that we check that the number we inputed is an actual number on the screen, then if it was, we add it to the ignore list. We use -1 since java counts from 0, how indexing works
                            newIgnores.add(conflictNames.get(num - 1));
                        } else {
                            IO.println("Skipping invalid number: " + num); // This is for when the input was out of range
                        }
                    } catch (NumberFormatException e) {
                        IO.println("Skipping invalid entry: " + part.trim()); // Catches an exception, and we carry on to the next piece
                    }
                }
                if (!newIgnores.isEmpty()) { // This is saying we will only save if one of the user inputs was collected
                    try {
                        Files.write(ignoreFile,
                                newIgnores.stream().map(n -> n + System.lineSeparator()).collect(Collectors.toList()), // This writes to the ignored-list.txt, while adding a line break (System.lineSeparator) to the new file
                                StandardCharsets.UTF_8,
                                StandardOpenOption.CREATE, StandardOpenOption.APPEND); // CREATE makes the file if it doesn't exist, and APPEND adds to it, so that it doesn't copy over and over allows it to actually grow
                        IO.println("Added " + newIgnores.size() + " file(s) to ignore list.");
                    } catch (IOException e) {
                        IO.println("Failed to save ignore list: " + e.getMessage()); // This is an exception fo if the writing fails (could be if the folder was read only)
                    }
                }
            }
        }

        // Offer log feature, needs to be varied on results
        if(foundConflict || replaceMessage) {
            String question = IO.readln("\nCreate report log? (y/n): ");
            if (question != null && (question.trim().equalsIgnoreCase("y") || question.trim().equalsIgnoreCase("yes"))) {
                try {
                    String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")); // Using recommended time format, I might shorten it later?
                    // So V5 doesn't work because when I ran it from the batch it was checking it as if it started somewhere else
                    // New version (checking folder where Jar/Exe lives in)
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
