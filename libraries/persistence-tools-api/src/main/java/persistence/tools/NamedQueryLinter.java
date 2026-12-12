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

package persistence.tools;

import java.util.List;
import java.util.Map;

/**
 * Contract for statically inspecting and validating all {@code @NamedQuery} and
 * {@code @NamedStoredProcedureQuery} declarations discovered across configured
 * JPA entity classes at build time.
 *
 * <p>Implementations validate all declared named queries and stored procedures against
 * the compiled entity metamodel and report any syntax, path resolution, or parameter
 * mapping violations as structured {@link LintDiagnostic} records.</p>
 *
 * @since 4.4.0
 * @see LintDiagnostic
 * @see LintSeverity
 * @see persistence.tools.spi.NamedQueryLinterFactory
 */
public interface NamedQueryLinter extends PersistenceLinter {

    /**
     * Validates all named queries and stored procedures across the configured entity
     * classes using each rule's default {@link LintSeverity}.
     *
     * @return an immutable list of {@link LintDiagnostic} findings discovered during validation;
     *         returns an empty list if all declarations are valid
     */
    default List<LintDiagnostic> lint() {
        return lint(Map.of());
    }

    /**
     * Validates all named queries and stored procedures across the configured entity
     * classes, applying per-rule {@link LintSeverity} overrides.
     *
     * <p>Rules mapped to {@link LintSeverity#OFF} are suppressed and excluded
     * from the returned diagnostics.</p>
     *
     * @param severityOverrides map of rule IDs to overridden {@link LintSeverity} levels;
     *                          may be empty or {@code null}, in which case all rules use their
     *                          default severity
     * @return an immutable list of {@link LintDiagnostic} findings discovered during validation
     * @since 4.4.0
     */
    List<LintDiagnostic> lint(Map<String, LintSeverity> severityOverrides);

}
