package depviz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class AptPackageIndex implements DependencySource {
    private static final Pattern STANZA_SEPARATOR = Pattern.compile("\\n[ \\t]*\\n");
    private static final Pattern VERSION_OR_ARCH = Pattern.compile("\\(.*?\\)|\\[.*?\\]|<.*?>");
    private static final String ALTERNATIVE_SEPARATOR = "\\|";
    private static final String LIST_SEPARATOR = ",";
    private static final char FIELD_SEPARATOR = ':';
    private static final char ARCH_QUALIFIER = ':';
    private static final int NOT_FOUND = -1;
    private static final List<String> DEPENDENCY_FIELDS = List.of("Pre-Depends", "Depends");

    private final Map<String, List<String>> dependencies = new HashMap<>();
    private final Map<String, List<String>> providers = new HashMap<>();

    private AptPackageIndex() {
    }

    public static AptPackageIndex parse(String text) {
        AptPackageIndex index = new AptPackageIndex();
        for (String stanza : STANZA_SEPARATOR.split(text.replace("\r", ""))) {
            index.addStanza(parseFields(stanza));
        }
        return index;
    }

    public boolean contains(String name) {
        return dependencies.containsKey(name);
    }

    public List<String> providersOf(String name) {
        return providers.getOrDefault(name, List.of());
    }

    @Override
    public List<String> dependencies(String name) {
        if (contains(name)) {
            return dependencies.get(name);
        }
        List<String> provided = providersOf(name);
        return provided.isEmpty() ? List.of() : List.of(provided.get(0));
    }

    @Override
    public List<String> directDependencies(String name) throws DependencyException {
        if (contains(name)) {
            return dependencies.get(name);
        }
        List<String> provided = providersOf(name);
        if (provided.isEmpty()) {
            throw new DependencyException("Пакет '" + name + "' не найден в репозитории");
        }
        throw new DependencyException("Пакет '" + name + "' виртуальный, его предоставляют: "
                + String.join(", ", provided));
    }

    static List<String> parseDependencyField(String value) {
        List<String> result = new ArrayList<>();
        if (value == null) {
            return result;
        }
        for (String item : value.split(LIST_SEPARATOR)) {
            String name = cleanName(item.split(ALTERNATIVE_SEPARATOR)[0]);
            if (!name.isEmpty() && !result.contains(name)) {
                result.add(name);
            }
        }
        return result;
    }

    private static String cleanName(String item) {
        String name = VERSION_OR_ARCH.matcher(item).replaceAll("").trim();
        int qualifier = name.indexOf(ARCH_QUALIFIER);
        return qualifier == NOT_FOUND ? name : name.substring(0, qualifier);
    }

    private static Map<String, String> parseFields(String stanza) {
        Map<String, String> fields = new LinkedHashMap<>();
        String lastField = null;
        for (String line : stanza.split("\n")) {
            if (line.isBlank()) {
                continue;
            }
            if (Character.isWhitespace(line.charAt(0)) && lastField != null) {
                fields.merge(lastField, " " + line.trim(), String::concat);
                continue;
            }
            int separator = line.indexOf(FIELD_SEPARATOR);
            if (separator != NOT_FOUND) {
                lastField = line.substring(0, separator).trim();
                fields.put(lastField, line.substring(separator + 1).trim());
            }
        }
        return fields;
    }

    private void addStanza(Map<String, String> fields) {
        String name = fields.get("Package");
        if (name == null || dependencies.containsKey(name)) {
            return;
        }
        List<String> result = new ArrayList<>();
        for (String field : DEPENDENCY_FIELDS) {
            parseDependencyField(fields.get(field)).stream()
                    .filter(dependency -> !result.contains(dependency))
                    .forEach(result::add);
        }
        dependencies.put(name, List.copyOf(result));
        for (String provided : parseDependencyField(fields.get("Provides"))) {
            providers.computeIfAbsent(provided, key -> new ArrayList<>()).add(name);
        }
    }
}
