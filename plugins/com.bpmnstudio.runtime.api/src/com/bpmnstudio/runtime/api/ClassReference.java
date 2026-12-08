package com.bpmnstudio.runtime.api;

import java.util.List;
import java.util.Objects;

/**
 * A Java class named in the diagram, such as a service task delegate or a listener. The IDE checks each
 * reference against the project's build path (missing class, wrong supertype); runtimes only report what the
 * XML says and never load or execute the class (NFR-08).
 *
 * @param elementId  id of the element the reference belongs to, for markers and navigation
 * @param className  the class name as written in the XML
 * @param supertypes types the class must implement or extend (any one suffices); may be empty
 * @param role       what the class is used as, for messages, e.g. "Java delegate" or "execution listener"
 */
public record ClassReference(String elementId, String className, List<String> supertypes, String role) {

    public ClassReference {
        Objects.requireNonNull(className, "className");
        supertypes = supertypes == null ? List.of() : List.copyOf(supertypes);
        role = role == null || role.isBlank() ? "class" : role;
    }
}
