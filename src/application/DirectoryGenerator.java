package application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javafx.scene.control.TreeItem;

public class DirectoryGenerator {

    public void generate(Path targetDirectory, TreeItem<NodeItem> rootNode) throws IOException {
        if (targetDirectory == null) {
            throw new IllegalArgumentException("Target directory cannot be null.");
        }
        if (!Files.exists(targetDirectory)) {
            Files.createDirectories(targetDirectory);
        }
        if (!Files.isDirectory(targetDirectory)) {
            throw new IllegalArgumentException("Target path is not a directory: " + targetDirectory);
        }
        if (rootNode == null) {
            return;
        }

        Path normalizedRoot = targetDirectory.toAbsolutePath().normalize();
        for (TreeItem<NodeItem> child : rootNode.getChildren()) {
            createRecursive(normalizedRoot, child);
        }
    }

    private void createRecursive(Path parentPath, TreeItem<NodeItem> currentTreeItem) throws IOException {
        NodeItem node = currentTreeItem.getValue();
        if (node == null || node.getName() == null || node.getName().isBlank()) {
            return;
        }

        String safeName = node.getName().trim();
        Path currentPath = parentPath.resolve(safeName).normalize();

        if (!currentPath.startsWith(parentPath) || currentPath.equals(parentPath)) {
            throw new IOException("Blocked unsafe path traversal entry: " + safeName);
        }

        if (node.isFolder()) {
            Files.createDirectories(currentPath);
            for (TreeItem<NodeItem> child : currentTreeItem.getChildren()) {
                createRecursive(currentPath, child);
            }
        } else {
            if (currentPath.getParent() != null) {
                Files.createDirectories(currentPath.getParent());
            }

            Path source = node.getSourcePath();
            if (source != null && Files.isRegularFile(source)) {
                if (!Files.exists(currentPath)) {
                    Files.copy(source, currentPath);
                }
            } else if (!Files.exists(currentPath)) {
                Files.createFile(currentPath);
            }
        }
    }

}
