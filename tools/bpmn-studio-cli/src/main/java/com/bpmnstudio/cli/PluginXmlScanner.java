package com.bpmnstudio.cli;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.bpmnstudio.core.xml.XmlSecurity;

/**
 * Finds target runtime classes declared in {@code plugin.xml} files, the same declarations the
 * Eclipse extension registry reads. Discovery is data-driven: no runtime class names are hard-coded.
 *
 * <p>Two sources are read. {@code ClassLoader.getResources("plugin.xml")} covers a plain classpath.
 * In the shaded jar the root-level {@code plugin.xml} files collide, so the build also copies each
 * runtime's {@code plugin.xml} under {@code bpmnstudio-plugins/<bundle>/} and this class reads those
 * entries from the CLI's own code source.
 */
final class PluginXmlScanner {

    static final String EXTENSION_POINT = "com.bpmnstudio.runtime.api.targetRuntime";
    static final String BUNDLED_PREFIX = "bpmnstudio-plugins/";

    private PluginXmlScanner() {
    }

    static Set<String> findRuntimeClassNames(ClassLoader loader, PrintStream err) {
        Set<String> classNames = new LinkedHashSet<>();
        try {
            for (URL url : Collections.list(loader.getResources("plugin.xml"))) {
                readRuntimeClassNames(url, classNames, err);
            }
        } catch (IOException e) {
            err.println("warning: cannot list plugin.xml resources: " + e.getMessage());
        }
        for (String resource : bundledPluginXmlResources()) {
            URL url = loader.getResource(resource);
            if (url != null) {
                readRuntimeClassNames(url, classNames, err);
            }
        }
        return classNames;
    }

    private static List<String> bundledPluginXmlResources() {
        List<String> resources = new ArrayList<>();
        try {
            URL location = PluginXmlScanner.class.getProtectionDomain().getCodeSource().getLocation();
            Path root = Path.of(location.toURI());
            if (Files.isDirectory(root)) {
                Path dir = root.resolve(BUNDLED_PREFIX.substring(0, BUNDLED_PREFIX.length() - 1));
                if (Files.isDirectory(dir)) {
                    try (Stream<Path> walk = Files.walk(dir)) {
                        walk.filter(p -> p.getFileName().toString().equals("plugin.xml"))
                                .sorted()
                                .forEach(p -> resources.add(BUNDLED_PREFIX + dir.relativize(p).toString().replace('\\', '/')));
                    }
                }
            } else if (Files.isRegularFile(root)) {
                try (JarFile jar = new JarFile(root.toFile())) {
                    jar.stream()
                            .map(e -> e.getName())
                            .filter(n -> n.startsWith(BUNDLED_PREFIX) && n.endsWith("/plugin.xml"))
                            .sorted()
                            .forEach(resources::add);
                }
            }
        } catch (Exception e) {
            // No readable code source (e.g. unusual class loader): classpath scan above still applies.
        }
        return resources;
    }

    private static void readRuntimeClassNames(URL url, Set<String> classNames, PrintStream err) {
        try (InputStream in = url.openStream()) {
            Document doc = XmlSecurity.parseSecurely(in.readAllBytes());
            NodeList extensions = doc.getElementsByTagName("extension");
            for (int i = 0; i < extensions.getLength(); i++) {
                Element extension = (Element) extensions.item(i);
                if (!EXTENSION_POINT.equals(extension.getAttribute("point"))) {
                    continue;
                }
                for (Node child = extension.getFirstChild(); child != null; child = child.getNextSibling()) {
                    if (child.getNodeType() == Node.ELEMENT_NODE && "runtime".equals(child.getNodeName())) {
                        String className = ((Element) child).getAttribute("class").strip();
                        if (!className.isEmpty()) {
                            classNames.add(className);
                        }
                    }
                }
            }
        } catch (Exception e) {
            err.println("warning: skipping plugin descriptor " + url + ": " + e.getMessage());
        }
    }
}
