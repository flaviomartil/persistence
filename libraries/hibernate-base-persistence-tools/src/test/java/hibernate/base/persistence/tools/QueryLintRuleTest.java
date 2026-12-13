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

import org.junit.jupiter.api.Test;
import persistence.tools.LintDiagnostic;
import persistence.tools.LintSeverity;
import persistence.tools.LintSubjectType;

import static org.assertj.core.api.Assertions.assertThat;

class QueryLintRuleTest {

    @Test
    void shouldExposeRuleMetadata() {
        assertThat(QueryLintRule.INVALID_NAMED_QUERY.ruleId()).isEqualTo("JPQL001");
        assertThat(QueryLintRule.INVALID_NAMED_QUERY.defaultSeverity()).isEqualTo(LintSeverity.ERROR);

        assertThat(QueryLintRule.INVALID_STORED_PROCEDURE.ruleId()).isEqualTo("JPQL002");
        assertThat(QueryLintRule.INVALID_STORED_PROCEDURE.defaultSeverity()).isEqualTo(LintSeverity.ERROR);

        assertThat(QueryLintRule.NON_CAMEL_CASE_PARAMETER.ruleId()).isEqualTo("JPQL003");
        assertThat(QueryLintRule.NON_CAMEL_CASE_PARAMETER.defaultSeverity()).isEqualTo(LintSeverity.WARNING);
    }

    @Test
    void shouldCreateDiagnosticForInvalidNamedQuery() {
        LintDiagnostic diagnostic = QueryLintRule.INVALID_NAMED_QUERY.diagnostic(
            "com.example.Order",
            LintSubjectType.NAMED_QUERY,
            "Order.findByInvalidField",
            "Could not resolve attribute 'unknownField'"
        );

        assertThat(diagnostic.severity()).isEqualTo(LintSeverity.ERROR);
        assertThat(diagnostic.ruleId()).isEqualTo("JPQL001");
        assertThat(diagnostic.className()).isEqualTo("com.example.Order");
        assertThat(diagnostic.subjectType()).isEqualTo(LintSubjectType.NAMED_QUERY);
        assertThat(diagnostic.subjectName()).isEqualTo("Order.findByInvalidField");
        assertThat(diagnostic.message()).isEqualTo("Could not resolve attribute 'unknownField'");
    }

    @Test
    void shouldCreateDiagnosticForInvalidStoredProcedure() {
        LintDiagnostic diagnostic = QueryLintRule.INVALID_STORED_PROCEDURE.diagnostic(
            "com.example.Order",
            LintSubjectType.STORED_PROCEDURE,
            "Order.archiveOrders",
            "Invalid stored procedure parameter mapping"
        );

        assertThat(diagnostic.severity()).isEqualTo(LintSeverity.ERROR);
        assertThat(diagnostic.ruleId()).isEqualTo("JPQL002");
        assertThat(diagnostic.className()).isEqualTo("com.example.Order");
        assertThat(diagnostic.subjectType()).isEqualTo(LintSubjectType.STORED_PROCEDURE);
        assertThat(diagnostic.subjectName()).isEqualTo("Order.archiveOrders");
        assertThat(diagnostic.message()).isEqualTo("Invalid stored procedure parameter mapping");
    }

    @Test
    void shouldCreateDiagnosticForNonCamelCaseParameter() {
        LintDiagnostic diagnostic = QueryLintRule.NON_CAMEL_CASE_PARAMETER.diagnostic(
            "com.example.Order",
            LintSubjectType.PARAMETER,
            "Order.findByStatus",
            "Parameter ':order_status' breaks strict camelCase style conventions."
        );

        assertThat(diagnostic.severity()).isEqualTo(LintSeverity.WARNING);
        assertThat(diagnostic.ruleId()).isEqualTo("JPQL003");
        assertThat(diagnostic.className()).isEqualTo("com.example.Order");
        assertThat(diagnostic.subjectType()).isEqualTo(LintSubjectType.PARAMETER);
        assertThat(diagnostic.subjectName()).isEqualTo("Order.findByStatus");
        assertThat(diagnostic.message()).isEqualTo("Parameter ':order_status' breaks strict camelCase style conventions.");
    }

}
