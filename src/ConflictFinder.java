import java.io.IOException;  // This is just used for the checked exceptions that my operations COULD throw
import java.nio.file.*;  // This is necessary for paths, it allows me to do all the recursive folder scans
import java.util.*;  // this brings in all the utils, especially ones I need like Map, List, LinkedHashMap, Array:List,etc.

public class ConflictFinder {
    public static void main(String[] args) throws IOException {
        Map<String, List<String>> byName = new HashMap<>();

        List<Path> all = Files.walk(Paths.get("LML"))
                .filter(Files::isRegularFile)
                .toList();
        for (Path p : all) {
            String name = p.getFileName().toString();
            if (!byName.containsKey(name)) {
                byName.put(name, new ArrayList<>());
            }
            byName.get(name).add(p.toString());
        }

        for (String name : byName.keySet()) {
            List<String> paths = byName.get(name);
            if(paths.size() > 1) {
                IO.println(name);
                for (String path : paths) {
                    IO.println("\t" + path);
                }
            }
        }
    }
}
