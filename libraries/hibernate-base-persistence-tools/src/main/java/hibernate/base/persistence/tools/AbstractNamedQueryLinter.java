/*
 * Copyright 2024-2026 JPersist
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package hibernate.base.persistence.tools;

import persistence.tools.LintDiagnostic;
import persistence.tools.LintSeverity;
import persistence.tools.LintSubjectType;
import persistence.tools.NamedQueryLinter;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Base template implementation of {@link NamedQueryLinter} that retains the configured entity
 * class names, Hibernate settings, and class loader, and applies per-rule
 * {@link LintSeverity} overrides.
 * Entity class names, settings, and the class loader are retained as immutable
 * snapshots for each linter instance.
 * Named-query rules use their declared default severities unless overridden by rule ID; mapping
 * a rule to {@link LintSeverity#OFF} suppresses its findings.
 *
 * @since 1.4.0
 */
public abstract class AbstractNamedQueryLinter implements NamedQueryLinter {

    private static final Set<String> SINGLE_DECLARATION_ANNOTATIONS = Set.of(
        "jakarta.persistence.NamedQuery",
        "javax.persistence.NamedQuery",
        "jakarta.persistence.NamedStoredProcedureQuery",
        "javax.persistence.NamedStoredProcedureQuery"
    );

    private static final Set<String> CONTAINER_DECLARATION_ANNOTATIONS = Set.of(
        "jakarta.persistence.NamedQueries",
        "javax.persistence.NamedQueries",
        "jakarta.persistence.NamedStoredProcedureQueries",
        "javax.persistence.NamedStoredProcedureQueries"
    );

    private static final Pattern CAMEL_CASE_PATTERN = Pattern.compile("^[a-z][a-zA-Z0-9]*$");

    private final List<String> entityClassNames;
    private final Map<String, Object> settings;
    private final ClassLoader classLoader;

    /**
     * Creates a linter for the configured entity classes and provider's Hibernate bootstrap.
     * The entity names and settings are copied; {@code null} settings are treated as empty.
     *
     * @param entityClassNames fully qualified entity class names to inspect; must not be {@code null}
     * @param settings provider-specific Hibernate settings; may be {@code null}
     * @param classLoader class loader used to load entity classes; must not be {@code null}
     * @throws NullPointerException if {@code entityClassNames}, an entity name, a setting key or value,
     *                              or {@code classLoader} is {@code null}
     */
    protected AbstractNamedQueryLinter(List<String> entityClassNames,
                                       Map<String, String> settings,
                                       ClassLoader classLoader) {
        this.entityClassNames = List.copyOf(Objects.requireNonNull(entityClassNames, "entityClassNames must not be null"));
        this.classLoader = Objects.requireNonNull(classLoader, "classLoader must not be null");
        this.settings = settings != null ? Map.copyOf(settings) : Map.of();
    }

    /**
     * Returns the immutable snapshot of configured fully qualified entity class names.
     *
     * @return the configured entity class names
     */
    protected List<String> getEntityClassNames() {
        return entityClassNames;
    }

    /**
     * Returns the immutable snapshot of provider-specific Hibernate settings.
     *
     * @return the Hibernate settings, with string values exposed as objects for the Hibernate API
     */
    protected Map<String, Object> getSettings() {
        return settings;
    }

    /**
     * Returns the class loader configured for loading entity classes.
     *
     * @return the configured class loader
     */
    protected ClassLoader getClassLoader() {
        return classLoader;
    }

    /**
     * {@inheritDoc}
     *
     * <p>If no entity class names are configured, this method returns an empty list without
     * bootstrapping Hibernate. Otherwise, it loads the configured classes without initialization
     * to associate declarations with their entity classes, delegates Hibernate-native validation
     * to {@link #lintQueries(List)}, and applies the supplied severity overrides. Hibernate
     * metadata bootstrap failures propagate; failures found while processing individual
     * declarations are recorded as diagnostics.</p>
     *
     * @throws IllegalArgumentException if a configured entity class cannot be loaded
     */
    @Override
    public final List<LintDiagnostic> lint(Map<String, LintSeverity> severityOverrides) {
        if (entityClassNames.isEmpty()) {
            return List.of();
        }

        List<LintDiagnostic> diagnostics = new ArrayList<>();
        lintQueries(diagnostics);

        return HibernateUtil.applySeverityOverrides(diagnostics, severityOverrides);
    }

    /**
     * Bootstraps Hibernate metadata for the configured entities and validates discovered named
     * queries and stored procedure definitions using the provider's Hibernate APIs. Implementations
     * add declaration-level failures and parameter-naming findings to {@code diagnostics}.
     *
     * @param diagnostics mutable list collecting discovered {@link LintDiagnostic} findings
     */
    protected abstract void lintQueries(List<LintDiagnostic> diagnostics);

    /**
     * Validates a collection of parameter names against strict camelCase conventions (a lowercase
     * ASCII letter followed by zero or more ASCII letters or digits), emitting a
     * {@link QueryLintRule#NON_CAMEL_CASE_PARAMETER} warning for each violation. Such findings use
     * {@link LintSubjectType#PARAMETER}, the enclosing declaration name as {@code subjectName}, and
     * include the specific parameter name in the diagnostic message.
     *
     * @param className       the declaring entity class name
     * @param declarationName the logical name of the named query or stored procedure; retained as
     *                        the diagnostic subject name for each parameter finding
     * @param parameterNames  the parameter names to inspect
     * @param diagnostics     the mutable list collecting discovered {@link LintDiagnostic} findings
     */
    protected final void checkParameterNaming(String className,
                                              String declarationName,
                                              Iterable<String> parameterNames,
                                              List<LintDiagnostic> diagnostics) {
        if (parameterNames == null) {
            return;
        }
        for (String param : parameterNames) {
            if (param != null && !param.isBlank() && !CAMEL_CASE_PATTERN.matcher(param).matches()) {
                diagnostics.add(QueryLintRule.NON_CAMEL_CASE_PARAMETER.diagnostic(
                    className,
                    LintSubjectType.PARAMETER,
                    declarationName,
                    "Parameter ':" + param + "' breaks strict camelCase style conventions."
                ));
            }
        }
    }

    /**
     * Inspects all configured entity classes in a namespace-agnostic manner and maps
     * each {@code @NamedQuery} and {@code @NamedStoredProcedureQuery} logical name
     * to its declaring entity class name.
     *
     * @return an unmodifiable map of declaration name to fully qualified declaring class name
     */
    protected final Map<String, String> mapDeclarationsToClasses() {
        Map<String, String> map = new HashMap<>();
        for (String className : entityClassNames) {
            Class<?> entityClass = loadEntityClass(className);
            for (Annotation annotation : entityClass.getAnnotations()) {
                String annotationType = annotation.annotationType().getName();
                if (SINGLE_DECLARATION_ANNOTATIONS.contains(annotationType)) {
                    extractName(annotation).ifPresent(name -> map.put(name, className));
                } else if (CONTAINER_DECLARATION_ANNOTATIONS.contains(annotationType)) {
                    extractContainerEntries(annotation)
                        .forEach(entry -> extractName(entry).ifPresent(name -> map.put(name, className)));
                }
            }
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Resolves a fallback entity name when a declaration cannot be attributed to a specific class.
     *
     * @return the single entity class name when only one entity is configured, or {@code "<persistence-unit>"}
     */
    protected final String resolveFallbackEntityName() {
        return entityClassNames.size() == 1 ? entityClassNames.get(0) : "<persistence-unit>";
    }

    private Class<?> loadEntityClass(String className) {
        try {
            return Class.forName(className, false, classLoader);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("Unable to load entity class: " + className, e);
        }
    }

    private static Optional<String> extractName(Annotation annotation) {
        try {
            Method nameMethod = annotation.annotationType().getMethod("name");
            Object result = nameMethod.invoke(annotation);
            return result != null && !result.toString().isBlank()
                ? Optional.of(result.toString())
                : Optional.empty();
        } catch (ReflectiveOperationException e) {
            return Optional.empty();
        }
    }

    private static List<Annotation> extractContainerEntries(Annotation containerAnnotation) {
        try {
            Method valueMethod = containerAnnotation.annotationType().getMethod("value");
            Object result = valueMethod.invoke(containerAnnotation);
            if (result instanceof Annotation[] entries) {
                return List.of(entries);
            }
            return List.of();
        } catch (ReflectiveOperationException e) {
            return List.of();
        }
    }

}
