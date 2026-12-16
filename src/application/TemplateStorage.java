package application;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import javafx.scene.control.TreeItem;

public class TemplateStorage {

	private static final String INVALID_CHARS_REGEX = ".*[\\\\/:*?\"<>|].*";
	private static final String WINDOWS_RESERVED_REGEX = "(?i)^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?$";

	public void saveTemplate(Path file, TreeItem<NodeItem> rootNode) throws IOException {
		List<String> lines = new ArrayList<>();
		for (TreeItem<NodeItem> child : rootNode.getChildren()) {
			serializeNode(child, 0, lines);
		}
		Files.write(file, lines, StandardCharsets.UTF_8);
	}

	private void serializeNode(TreeItem<NodeItem> node, int depth, List<String> lines) {
		NodeItem item = node.getValue();
		if (item == null)
			return;

		boolean shouldWrite = !item.isExisting() || (item.isFolder() && hasNewDescendants(node));
		if (!shouldWrite) {
			return;
		}

		String indent = "  ".repeat(depth);
		String prefix = item.isFolder() ? "[D] " : "[F] ";
		lines.add(indent + prefix + item.getName());

		for (TreeItem<NodeItem> child : node.getChildren()) {
			serializeNode(child, depth + 1, lines);
		}
	}

	private boolean hasNewDescendants(TreeItem<NodeItem> node) {
		for (TreeItem<NodeItem> child : node.getChildren()) {
			NodeItem item = child.getValue();
			if (item != null && (!item.isExisting() || hasNewDescendants(child))) {
				return true;
			}
		}
		return false;
	}


	public void loadTemplate(Path file, TreeItem<NodeItem> rootNode) throws IOException {
		List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
		TreeItem<NodeItem> stagingRoot = new TreeItem<>(new NodeItem("Staging", true));

		Deque<TreeItem<NodeItem>> stack = new ArrayDeque<>();
		stack.push(stagingRoot);

		for (int lineNum = 1; lineNum <= lines.size(); lineNum++) {
			String rawLine = lines.get(lineNum - 1);
			if (rawLine.isBlank())
				continue;

			int spaces = 0;
			while (spaces < rawLine.length() && rawLine.charAt(spaces) == ' ') {
				spaces++;
			}
			int depth = spaces / 2;
			String content = rawLine.substring(spaces);

			boolean isFolder;
			String name;
			if (content.startsWith("[D] ")) {
				isFolder = true;
				name = content.substring(4).trim();
			} else if (content.startsWith("[F] ")) {
				isFolder = false;
				name = content.substring(4).trim();
			} else {
				continue;
			}

			validateTemplateEntryName(name, lineNum);

			if (depth > stack.size() - 1) {
				throw new IOException("Invalid indentation jump on line " + lineNum + ".");
			}

			while (stack.size() > depth + 1) {
				stack.pop();
			}

			TreeItem<NodeItem> parent = stack.peek();
			if (parent != null) {
				boolean duplicate = parent.getChildren().stream()
						.anyMatch(c -> c.getValue().getName().equalsIgnoreCase(name));
				if (duplicate) {
					throw new IOException("Duplicate entry \"" + name + "\" on line " + lineNum + ".");
				}

				TreeItem<NodeItem> newNode = new TreeItem<>(new NodeItem(name, isFolder));
				newNode.setExpanded(isFolder);
				parent.getChildren().add(newNode);

				if (isFolder) {
					stack.push(newNode);
				}
			}
		}

		// Validate merge compatibility against existing directory nodes before modifying the live tree
		validateMerge(stagingRoot, rootNode);

		// Remove previously staged items while preserving existing target directory items
		clearStagedItems(rootNode);

		// Merge staged template tree into the live rootNode
		mergeIntoTarget(stagingRoot, rootNode);
		rootNode.setExpanded(true);
	}

	private void validateMerge(TreeItem<NodeItem> stagedParent, TreeItem<NodeItem> targetParent) throws IOException {
		for (TreeItem<NodeItem> stagedChild : stagedParent.getChildren()) {
			NodeItem stagedItem = stagedChild.getValue();
			TreeItem<NodeItem> existingMatch = findExistingChild(targetParent, stagedItem.getName());

			if (existingMatch != null) {
				NodeItem existingItem = existingMatch.getValue();
				if (stagedItem.isFolder() && existingItem.isFolder()) {
					// Folders can merge; recursively check children
					validateMerge(stagedChild, existingMatch);
				} else {
					String existingType = existingItem.isFolder() ? "folder" : "file";
					throw new IOException("Template item \"" + stagedItem.getName()
							+ "\" conflicts with an existing " + existingType + " in the target directory.");
				}
			}
		}
	}

	private void clearStagedItems(TreeItem<NodeItem> parent) {
		parent.getChildren().removeIf(child -> !child.getValue().isExisting());
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			clearStagedItems(child);
		}
	}

	private void mergeIntoTarget(TreeItem<NodeItem> stagedParent, TreeItem<NodeItem> targetParent) {
		for (TreeItem<NodeItem> stagedChild : stagedParent.getChildren()) {
			NodeItem stagedItem = stagedChild.getValue();
			TreeItem<NodeItem> existingMatch = findExistingChild(targetParent, stagedItem.getName());

			if (existingMatch != null && existingMatch.getValue().isFolder() && stagedItem.isFolder()) {
				existingMatch.setExpanded(true);
				mergeIntoTarget(stagedChild, existingMatch);
			} else {
				targetParent.getChildren().add(stagedChild);
			}
		}
	}

	private TreeItem<NodeItem> findExistingChild(TreeItem<NodeItem> parent, String name) {
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			NodeItem item = child.getValue();
			if (item != null && item.isExisting() && item.getName().equalsIgnoreCase(name)) {
				return child;
			}
		}
		return null;
	}

	private void validateTemplateEntryName(String name, int lineNum) throws IOException {
		if (name.isEmpty() || name.equals(".") || name.equals("..") || name.matches(INVALID_CHARS_REGEX)) {
			throw new IOException("Invalid or unsafe item name \"" + name + "\" on line " + lineNum + ".");
		}
		if (name.matches(WINDOWS_RESERVED_REGEX)) {
			throw new IOException("Reserved Windows name \"" + name + "\" on line " + lineNum + ".");
		}
	}
}
