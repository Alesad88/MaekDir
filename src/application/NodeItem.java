package application;

import java.nio.file.Path;

public class NodeItem {
    private final String name;
    private final boolean folder;
    private final Path sourcePath; // null for brand-new manually added items
    private final boolean existing; // true when loaded from the target directory

    public NodeItem(String name, boolean folder) {
        this(name, folder, null, false);
    }

    public NodeItem(String name, boolean folder, Path sourcePath) {
        this(name, folder, sourcePath, false);
    }

    public NodeItem(String name, boolean folder, Path sourcePath, boolean existing) {
        this.name = name;
        this.folder = folder;
        this.sourcePath = sourcePath;
        this.existing = existing;
    }

    public String getName() {
        return name;
    }

    public boolean isFolder() {
        return folder;
    }

    public Path getSourcePath() {
        return sourcePath;
    }

    public boolean isExisting() {
        return existing;
    }

    @Override
    public String toString() {
        return name;
    }
}
