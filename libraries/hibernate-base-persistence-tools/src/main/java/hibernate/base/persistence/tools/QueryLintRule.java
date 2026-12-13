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

/**
 * Enumerates standard JPA named-query and stored-procedure lint rules shared across
 * Hibernate reference implementations, including declaration-processing errors and
 * parameter-naming warnings. Rule IDs can be used as keys in a linter's severity
 * override map.
 *
 * @since 1.4.0
 */
public enum QueryLintRule {

    /**
     * Hibernate failed to translate a named JPQL query, for example because of a syntax error or
     * an unresolved entity or attribute path. Identifier: {@code JPQL001}; default severity:
     * {@link LintSeverity#ERROR}.
     */
    INVALID_NAMED_QUERY(
        "JPQL001",
        LintSeverity.ERROR
    ),

    /**
     * Hibernate reported a failure while resolving a named stored procedure declaration and its
     * parameter metadata. This rule does not verify the existence or behavior of a database-side
     * procedure. Identifier: {@code JPQL002}; default severity: {@link LintSeverity#ERROR}.
     */
    INVALID_STORED_PROCEDURE(
        "JPQL002",
        LintSeverity.ERROR
    ),

    /**
     * A named-query or named stored-procedure parameter name violates strict camelCase conventions
     * (a lowercase ASCII letter followed by zero or more ASCII letters or digits). Identifier:
     * {@code JPQL003}; default severity: {@link LintSeverity#WARNING}.
     */
    NON_CAMEL_CASE_PARAMETER(
        "JPQL003",
        LintSeverity.WARNING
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
     * Creates a {@link LintDiagnostic} for a finding associated with this rule.
     *
     * @param className     the declaring entity or mapped superclass name
     * @param subjectType   the type of subject associated with the finding
     * @param subjectName   the provider-reported subject name; declaration failures use the declaration's
     *                      logical name, while parameter findings use the enclosing declaration's logical name
     *                      and identify the specific parameter in the message
     * @param message       the detailed finding message
     * @return an immutable {@link LintDiagnostic} record
     */
    public LintDiagnostic diagnostic(String className, LintSubjectType subjectType, String subjectName, String message) {
        return new LintDiagnostic(defaultSeverity, ruleId, className, subjectType, subjectName, message);
    }

}
