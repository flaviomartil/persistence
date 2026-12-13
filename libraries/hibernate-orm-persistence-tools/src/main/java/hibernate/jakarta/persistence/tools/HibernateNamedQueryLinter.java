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

package hibernate.jakarta.persistence.tools;

import hibernate.base.persistence.tools.AbstractNamedQueryLinter;
import jakarta.persistence.*;
import persistence.tools.LintDiagnostic;
import persistence.tools.NamedObjectParser;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Hibernate ORM&nbsp;6 / Jakarta Persistence implementation of {@link persistence.tools.NamedQueryLinter}.
 * It reads {@code @NamedQuery}, {@code @NamedQueries}, {@code @NamedStoredProcedureQuery}, and
 * {@code @NamedStoredProcedureQueries} declarations from the configured entity classes and submits
 * them to a Hibernate-backed {@link NamedObjectParser}.
 *
 * <p>Query parser failures are reported with rule {@code JPQL001}; failures reported while processing
 * stored procedure declarations use {@code JPQL002}. Stored-procedure processing is provider-parser
 * dependent and does not by itself establish that a database procedure or its parameter mappings exist.
 * Both rules default to {@link persistence.tools.LintSeverity#ERROR}; callers may override either
 * severity by rule ID, and {@link persistence.tools.LintSeverity#OFF} suppresses that rule's diagnostics.
 * Hibernate can also reject metadata while the parser is bootstrapped; such a failure occurs before
 * individual declaration diagnostics can be returned and is surfaced as an {@link IllegalStateException}.</p>
 *
 * @since 2.4.0
 */
public class HibernateNamedQueryLinter extends AbstractNamedQueryLinter {

    private HibernateNamedQueryLinter(List<String> entityClassNames,
                                     Map<String, String> settings,
                                     ClassLoader classLoader) {
        super(entityClassNames, settings, classLoader);
    }

    /**
     * Creates a linter using Hibernate ORM&nbsp;6's offline named-object parser.
     * Entity classes are loaded without initialization using {@code classLoader}; settings are
     * passed to the parser, with {@code null} treated as an empty map.
     *
     * @param entityClassNames fully qualified entity class names to inspect; must not be {@code null}
     * @param settings Hibernate parser settings; may be {@code null}
     * @param classLoader class loader used to load entity classes; must not be {@code null}
     * @return a configured named-query linter
     * @throws NullPointerException if {@code entityClassNames}, an entity name, a setting key or value,
     *                              or {@code classLoader} is {@code null}
     */
    public static HibernateNamedQueryLinter of(List<String> entityClassNames,
                                               Map<String, String> settings,
                                               ClassLoader classLoader) {
        return new HibernateNamedQueryLinter(entityClassNames, settings, classLoader);
    }

    /** {@inheritDoc} */
    @Override
    protected NamedObjectParser createNamedObjectParser() {
        return HibernateNamedObjectParser.from(getEntityClassNames(), getParserSettings());
    }

    /**
     * {@inheritDoc}
     *
     * <p>Processes single and container annotations for named JPQL queries and stored procedures.
     * Null or blank stored-procedure parameter names are omitted, and duplicate names are collapsed
     * before the declaration is passed to the parser.</p>
     */
    @Override
    protected void lintEntityQueries(Class<?> entityClass,
                                     NamedObjectParser parser,
                                     List<LintDiagnostic> diagnostics) {
        String className = entityClass.getName();

        for (NamedQuery query : collectNamedQueries(entityClass)) {
            validateQuery(parser, className, query.name(), query.query(), diagnostics);
        }

        for (NamedStoredProcedureQuery proc : collectNamedStoredProcedures(entityClass)) {
            Set<String> params = Arrays.stream(proc.parameters())
                .map(StoredProcedureParameter::name)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
            validateStoredProcedure(parser, className, proc.name(), proc.procedureName(), params, diagnostics);
        }
    }

    private static List<NamedQuery> collectNamedQueries(Class<?> entityClass) {
        NamedQueries container = entityClass.getAnnotation(NamedQueries.class);
        if (container != null) {
            return List.of(container.value());
        }
        NamedQuery single = entityClass.getAnnotation(NamedQuery.class);
        return Optional.ofNullable(single).map(List::of).orElseGet(List::of);
    }

    private static List<NamedStoredProcedureQuery> collectNamedStoredProcedures(Class<?> entityClass) {
        NamedStoredProcedureQueries container = entityClass.getAnnotation(NamedStoredProcedureQueries.class);
        if (container != null) {
            return List.of(container.value());
        }
        NamedStoredProcedureQuery single = entityClass.getAnnotation(NamedStoredProcedureQuery.class);
        return Optional.ofNullable(single).map(List::of).orElseGet(List::of);
    }

}
