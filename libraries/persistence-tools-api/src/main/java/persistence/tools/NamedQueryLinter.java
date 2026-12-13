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
 * Contract for inspecting named-query and stored-procedure declarations discovered
 * across configured JPA entity classes.
 *
 * <p>The checks performed, supported declaration forms, and validation behavior are
 * provider-specific; consult the provider's documentation for details. Implementations
 * report findings as structured {@link LintDiagnostic} records. Provider initialization
 * or metadata bootstrap failures may be reported by exceptions rather than diagnostics.
 * This contract does not require an implementation to use {@link NamedObjectParser}.</p>
 *
 * @since 4.4.0
 * @see LintDiagnostic
 * @see LintSeverity
 * @see persistence.tools.spi.NamedQueryLinterFactory
 */
public interface NamedQueryLinter extends PersistenceLinter {

    /**
     * Inspects declarations using each rule's default {@link LintSeverity}.
     *
     * @return an immutable list of findings reported by the implementation; an empty list means
     *         that no findings were reported, not necessarily that every declaration was checked
     */
    default List<LintDiagnostic> lint() {
        return lint(Map.of());
    }

    /**
     * Inspects declarations, applying per-rule {@link LintSeverity} overrides to reported findings.
     *
     * <p>Rules mapped to {@link LintSeverity#OFF} are suppressed and excluded
     * from the returned diagnostics. Suppression controls reporting; it does not specify whether
     * the corresponding validation is performed.</p>
     *
     * @param severityOverrides map of provider-defined rule IDs to overridden
     *                          {@link LintSeverity} levels; may be empty or {@code null}, in which
     *                          case rules use their defaults; a missing rule ID or a {@code null}
     *                          value also leaves that rule's default severity in effect
     * @return an immutable list of {@link LintDiagnostic} findings reported by the implementation
     * @since 4.4.0
     */
    List<LintDiagnostic> lint(Map<String, LintSeverity> severityOverrides);

}
