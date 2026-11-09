package depviz;

import java.util.List;

public interface DependencySource {
    List<String> directDependencies(String name) throws DependencyException;

    List<String> dependencies(String name);
}
