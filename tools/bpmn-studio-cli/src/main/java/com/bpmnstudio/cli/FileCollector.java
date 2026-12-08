package com.bpmnstudio.cli;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Expands command-line inputs into BPMN files. Directories are scanned recursively for
 * {@code *.bpmn} and {@code *.bpmn2}; symlinks are never followed.
 */
final class FileCollector {

    private static final Set<String> SKIPPED_DIRECTORIES = Set.of("target", "node_modules", ".git");

    private FileCollector() {
    }

    static List<Path> collect(List<String> inputs) throws UsageException {
        Set<Path> files = new LinkedHashSet<>();
        for (String input : inputs) {
            Path path = toPath(input);
            if (!Files.exists(path)) {
                throw new UsageException("path does not exist: " + input);
            }
            if (!Files.isReadable(path)) {
                throw new UsageException("path is not readable: " + input);
            }
            if (Files.isDirectory(path)) {
                files.addAll(scanDirectory(path));
            } else {
                files.add(path);
            }
        }
        return new ArrayList<>(files);
    }

    private static Path toPath(String input) throws UsageException {
        try {
            return Path.of(input);
        } catch (InvalidPathException e) {
            throw new UsageException("invalid path: " + input);
        }
    }

    private static List<Path> scanDirectory(Path root) throws UsageException {
        List<Path> found = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (!dir.equals(root) && SKIPPED_DIRECTORIES.contains(String.valueOf(dir.getFileName()))) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    // attrs describe the link itself (no FOLLOW_LINKS), so symlinks are not regular files
                    if (attrs.isRegularFile() && isBpmnFile(file)) {
                        found.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new UsageException("cannot scan directory " + root + ": " + e.getMessage());
        }
        found.sort(null);
        return found;
    }

    private static boolean isBpmnFile(Path file) {
        String name = String.valueOf(file.getFileName()).toLowerCase(Locale.ROOT);
        return name.endsWith(".bpmn") || name.endsWith(".bpmn2");
    }
}
