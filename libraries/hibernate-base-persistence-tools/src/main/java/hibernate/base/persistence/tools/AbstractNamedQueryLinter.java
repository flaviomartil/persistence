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
import persistence.tools.NamedObjectParser;
import persistence.tools.NamedQueryLinter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Base template implementation of {@link NamedQueryLinter} that manages the underlying
 * {@link NamedObjectParser} lifecycle and applies per-rule {@link LintSeverity} overrides.
 * Entity class names, parser settings, and the class loader are retained as immutable
 * snapshots for each linter instance.
 * Named-query rules use their declared default severities unless overridden by rule ID; mapping
 * a rule to {@link LintSeverity#OFF} suppresses its findings.
 *
 * @since 1.4.0
 */
public abstract class AbstractNamedQueryLinter implements NamedQueryLinter {

    private final List<String> entityClassNames;
    private final Map<String, Object> parserSettings;
    private final ClassLoader classLoader;

    /**
     * Creates a linter for the configured entity classes and provider parser.
     * The entity names and settings are copied; {@code null} settings are treated as empty.
     *
     * @param entityClassNames fully qualified entity class names to inspect; must not be {@code null}
     * @param settings provider-specific parser settings; may be {@code null}
     * @param classLoader class loader used to load entity classes; must not be {@code null}
     * @throws NullPointerException if {@code entityClassNames}, an entity name, a setting key or value,
     *                              or {@code classLoader} is {@code null}
     */
    protected AbstractNamedQueryLinter(List<String> entityClassNames,
                                       Map<String, String> settings,
                                       ClassLoader classLoader) {
        this.entityClassNames = List.copyOf(Objects.requireNonNull(entityClassNames, "entityClassNames must not be null"));
        this.classLoader = Objects.requireNonNull(classLoader, "classLoader must not be null");
        this.parserSettings = settings != null ? Map.copyOf(settings) : Map.of();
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
     * Returns the immutable snapshot of provider-specific parser settings.
     *
     * @return the parser settings, with string values exposed as objects for the parser API
     */
    protected Map<String, Object> getParserSettings() {
        return parserSettings;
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
     * creating a parser. Otherwise it loads each class without initializing it, uses one parser
     * for the configured classes, closes that parser, and applies the supplied severity overrides.
     * Parser initialization or close failures and entity class-loading failures are surfaced as
     * {@link IllegalStateException}; failures reported while parsing individual declarations are
     * recorded as diagnostics by the validation helpers.</p>
     *
     * @throws IllegalStateException if the parser cannot be initialized or closed, or an entity
     *                                class cannot be loaded
     */
    @Override
    public final List<LintDiagnostic> lint(Map<String, LintSeverity> severityOverrides) {
        if (entityClassNames.isEmpty()) {
            return List.of();
        }

        List<LintDiagnostic> diagnostics = new ArrayList<>();
        try (NamedObjectParser parser = createNamedObjectParser()) {
            for (String className : entityClassNames) {
                Class<?> entityClass = loadEntityClass(className);
                lintEntityQueries(entityClass, parser, diagnostics);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize or close NamedObjectParser during query linting", e);
        }

        return HibernateUtil.applySeverityOverrides(diagnostics, severityOverrides);
    }

    /**
     * Creates the provider-specific {@link NamedObjectParser} bound to the configured entities.
     * The parser is owned by {@link #lint(Map)} and is closed after the configured classes have
     * been processed.
     *
     * @return a configured {@link NamedObjectParser} instance
     */
    protected abstract NamedObjectParser createNamedObjectParser();

    /**
     * Extracts {@code @NamedQuery} and {@code @NamedStoredProcedureQuery} declarations from
     * {@code entityClass}, passes each declaration to {@code parser}, and records parser failures
     * in {@code diagnostics}. Provider implementations determine the validation performed for
     * each kind of declaration.
     *
     * @param entityClass the compiled JPA entity or mapped superclass to inspect
     * @param parser      the active {@link NamedObjectParser}
     * @param diagnostics mutable list collecting discovered {@link LintDiagnostic} records
     */
    protected abstract void lintEntityQueries(Class<?> entityClass,
                                              NamedObjectParser parser,
                                              List<LintDiagnostic> diagnostics);

    /**
     * Passes a named JPQL query to the parser and records a
     * {@link QueryLintRule#INVALID_NAMED_QUERY} diagnostic if parsing fails.
     * The parser may compile and semantically validate the query according to its provider.
     *
     * @param parser      parser used to process the query
     * @param className   fully qualified name of the declaring entity class
     * @param queryName   logical name of the declared query
     * @param queryString JPQL text to pass to the parser
     * @param diagnostics mutable list receiving a diagnostic if parsing fails
     */
    protected final void validateQuery(NamedObjectParser parser,
                                       String className,
                                       String queryName,
                                       String queryString,
                                       List<LintDiagnostic> diagnostics) {
        try {
            parser.parseQuery(queryName, queryString);
        } catch (Exception e) {
            String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            diagnostics.add(QueryLintRule.INVALID_NAMED_QUERY.diagnostic(className, queryName, message));
        }
    }

    /**
     * Passes a stored procedure declaration to the parser and records a
     * {@link QueryLintRule#INVALID_STORED_PROCEDURE} diagnostic if the parser reports a failure.
     * Whether this operation validates beyond creating a descriptor is provider-specific.
     *
     * @param parser         parser used to process the declaration
     * @param className      fully qualified name of the declaring entity class
     * @param logicalName    logical name of the stored procedure declaration
     * @param procedureName  database procedure name from the declaration
     * @param parameterNames declared parameter names
     * @param diagnostics    mutable list receiving a diagnostic if parsing fails
     */
    protected final void validateStoredProcedure(NamedObjectParser parser,
                                                 String className,
                                                 String logicalName,
                                                 String procedureName,
                                                 Set<String> parameterNames,
                                                 List<LintDiagnostic> diagnostics) {
        try {
            parser.parseStoredProcedure(logicalName, procedureName, parameterNames);
        } catch (Exception e) {
            String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            diagnostics.add(QueryLintRule.INVALID_STORED_PROCEDURE.diagnostic(className, logicalName, message));
        }
    }

    private Class<?> loadEntityClass(String className) {
        try {
            return Class.forName(className, false, classLoader);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("Unable to load entity class: " + className, e);
        }
    }

}
