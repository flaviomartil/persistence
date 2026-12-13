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

/**
 * Enumerates standard JPA named query and stored procedure parser-failure rules
 * shared across Hibernate reference implementations. Rule IDs can be used as keys
 * in a linter's severity override map.
 *
 * @since 1.4.0
 */
public enum QueryLintRule {

    /**
     * The provider parser failed to parse a named JPQL query, for example because of a syntax
     * error or an unresolved entity or attribute path. Identifier: {@code JPQL001}; default
     * severity: {@link LintSeverity#ERROR}.
     */
    INVALID_NAMED_QUERY(
        "JPQL001",
        LintSeverity.ERROR
    ),

    /**
     * The provider parser reported a failure while processing a named stored procedure declaration.
     * This rule does not imply database-side procedure or parameter-mapping validation. Identifier:
     * {@code JPQL002}; default severity: {@link LintSeverity#ERROR}.
     */
    INVALID_STORED_PROCEDURE(
        "JPQL002",
        LintSeverity.ERROR
    );

    private final String ruleId;
    private final LintSeverity defaultSeverity;

    /**
     * Creates a rule with the specified identifier and default severity.
     *
     * @param ruleId stable identifier used in diagnostics and severity override maps
     * @param defaultSeverity severity assigned to diagnostics for this rule by default
     */
    QueryLintRule(String ruleId, LintSeverity defaultSeverity) {
        this.ruleId = ruleId;
        this.defaultSeverity = defaultSeverity;
    }

    /**
     * Returns the stable identifier for this rule.
     *
     * @return the rule identifier
     */
    public String ruleId() {
        return ruleId;
    }

    /**
     * Returns the severity assigned to this rule before any caller-supplied override.
     *
     * @return the default severity
     */
    public LintSeverity defaultSeverity() {
        return defaultSeverity;
    }

    /**
     * Creates a {@link LintDiagnostic} for a parser-reported failure of a named query
     * or stored procedure declaration.
     *
     * @param className     the declaring entity or mapped superclass name
     * @param attributeName the logical name of the {@code @NamedQuery} or {@code @NamedStoredProcedureQuery}
     * @param message       the detailed parser failure message
     * @return an immutable {@link LintDiagnostic} record
     */
    public LintDiagnostic diagnostic(String className, String attributeName, String message) {
        return new LintDiagnostic(defaultSeverity, ruleId, className, attributeName, message);
    }

}
