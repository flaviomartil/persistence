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

import persistence.tools.spi.NamedQueryLinterFactory;

import java.util.List;
import java.util.Map;

/**
 * Contract for statically inspecting named JPQL queries and named stored
 * procedure declarations to detect query and performance anti-patterns at
 * build time.
 *
 * <p>Implementations analyze named queries and stored procedures discovered
 * on the configured entity classes and report structured
 * {@link LintDiagnostic} findings, without requiring a live database
 * connection or application deployment. Typical checks include:</p>
 * <ul>
 *   <li><strong>Query checks:</strong> Invalid JPQL syntax, unknown entity or
 *       attribute references, and unbound query parameters.</li>
 *   <li><strong>Stored procedure checks:</strong> Undeclared procedures and
 *       mismatched parameter declarations.</li>
 * </ul>
 *
 * <p>Findings are returned as {@link LintDiagnostic} records ready for
 * SARIF&nbsp;2.1.0 export, aligned with {@link EntityModelLinter}.</p>
 *
 * <h2>Usage Example</h2>
 * <pre>{@code
 * NamedQueryLinterFactory factory = NamedQueryLinterFactory.newNamedQueryLinterFactory("3.1");
 * NamedQueryLinter linter = factory.newNamedQueryLinter(
 *     List.of("com.example.model.Order", "com.example.model.OrderItem")
 * );
 *
 * List<LintDiagnostic> diagnostics = linter.lint(Map.of("NQ001", LintSeverity.OFF));
 * }</pre>
 *
 * @since 4.4.0
 * @see LintDiagnostic
 * @see LintSeverity
 * @see EntityModelLinter
 * @see PersistenceLinter
 * @see NamedQueryLinterFactory
 */
public interface NamedQueryLinter extends PersistenceLinter {

    /**
     * Executes static analysis rules across the configured named queries and
     * stored procedures using default rule severities.
     *
     * <p>Delegates to {@link #lint(Map)} with an empty severity override map.</p>
     *
     * @return an immutable list of {@link LintDiagnostic} findings discovered during inspection;
     *         returns an empty list if no anti-patterns are detected
     */
    default List<LintDiagnostic> lint() {
        return lint(Map.of());
    }

    /**
     * Executes static analysis rules across the configured named queries and
     * stored procedures, applying per-rule severity overrides.
     *
     * <p>Keys are lint rule identifiers ({@link LintDiagnostic#ruleId()}), values are
     * the severity to report for that rule. A value of {@link LintSeverity#OFF}
     * suppresses the rule entirely; any other value promotes or demotes the reported
     * severity. Rules absent from the map, and a {@code null} or empty map, use the
     * default severities.</p>
     *
     * @param severityOverrides per-rule severity overrides keyed by rule identifier;
     *                          may be empty (or {@code null}, treated as empty) for defaults
     * @return an immutable list of {@link LintDiagnostic} findings discovered during inspection;
     *         returns an empty list if no anti-patterns are detected
     * @since 4.4.0
     */
    List<LintDiagnostic> lint(Map<String, LintSeverity> severityOverrides);

}
