import java.io.IOException;  // This is just used for the checked exceptions that my operations COULD throw
import java.nio.file.*;  // This is necessary for paths, it allows me to do all the recursive folder scans
import java.util.*;  // this brings in all the utils, especially ones I need like Map, List, LinkedHashMap, Array:List,etc.
import java.util.stream.Stream; // I need this for Files.walk

public class ConflictFinder {
    public static void main(String[] args) throws IOException {
        Path lml = Paths.get("LML").toAbsolutePath().normalize();
        // Setting lml stored in a variable because I use it more than once
        // Using normalize to clean up stray periods within the path
        if (!Files.isDirectory(lml)) {
            System.out.println("LML directory not found.");
            System.in.read();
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

        boolean foundConflict = false;
        for (String name : byName.keySet()) {
            List<String> paths = byName.get(name);
            if (paths.size() > 1) {
                if (!foundConflict) {
                    System.out.println("The following files have conflicts:");
                    foundConflict = true;
                }

                System.out.println(name);
                for (String path : paths) {
                    System.out.println("\t" + path);
                }
            }
        }
        // Prints the header once if there is one, and I make flag start as false so that when I print the header it flips to true
        if (!foundConflict) {
            System.out.println("No conflicts found.");
        }

        // New Section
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

                System.out.println("Potential conflict with file " + name + " in replace folder:");
                System.out.println("\t" + rf);
                for (String path : existing) {
                    System.out.println("\t" + path);
                }
                // This final section of code prints a warning message if a file in 'replace' conflicts with something outside of it
            }
        }
        // New Section

        // Pretty simple, ! negates foundConflict, so I just put No conflicts found
        System.in.read();

        // As in version 1, still using the run.bat to run the jar!!!! will change soon
    }
}
