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

import jakarta.persistence.*;
import org.junit.jupiter.api.Test;
import persistence.tools.LintDiagnostic;
import persistence.tools.LintSeverity;
import persistence.tools.NamedObjectDescriptor;
import persistence.tools.NamedObjectParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class HibernateNamedQueryLinterTest {

    @NamedQuery(name = "Single.findAll", query = "SELECT e FROM SingleDeclarations e")
    @NamedStoredProcedureQuery(
        name = "Single.archive",
        procedureName = "sp_archive",
        parameters = {
            @StoredProcedureParameter(name = "id", type = Long.class),
            @StoredProcedureParameter(name = "", type = String.class),
            @StoredProcedureParameter(name = " ", type = String.class),
            @StoredProcedureParameter(name = "id", type = Long.class)
        }
    )
    public static class SingleDeclarations {
    }

    @NamedQueries({
        @NamedQuery(name = "Container.findAll", query = "SELECT e FROM ContainerDeclarations e"),
        @NamedQuery(name = "Container.invalid", query = "INVALID JPQL")
    })
    @NamedStoredProcedureQueries({
        @NamedStoredProcedureQuery(
            name = "Container.archive",
            procedureName = "sp_archive",
            parameters = @StoredProcedureParameter(name = "id", type = Long.class)
        ),
        @NamedStoredProcedureQuery(name = "Container.invalid", procedureName = "sp_invalid")
    })
    public static class ContainerDeclarations {
    }

    @Test
    void lintEntityQueries_extractsSingleDeclarationsAndFiltersProcedureParameters() {
        RecordingParser parser = new RecordingParser();
        HibernateNamedQueryLinter linter = newLinter();

        linter.lintEntityQueries(SingleDeclarations.class, parser, new ArrayList<>());

        assertThat(parser.queries).containsExactly(
            new QueryCall("Single.findAll", "SELECT e FROM SingleDeclarations e")
        );
        assertThat(parser.procedures).containsExactly(
            new ProcedureCall("Single.archive", "sp_archive", Set.of("id"))
        );
    }

    @Test
    void lintEntityQueries_extractsContainerDeclarationsAndReportsInvalidOnes() {
        RecordingParser parser = new RecordingParser();
        List<LintDiagnostic> diagnostics = new ArrayList<>();

        newLinter().lintEntityQueries(ContainerDeclarations.class, parser, diagnostics);

        assertThat(parser.queries).containsExactly(
            new QueryCall("Container.findAll", "SELECT e FROM ContainerDeclarations e"),
            new QueryCall("Container.invalid", "INVALID JPQL")
        );
        assertThat(parser.procedures).containsExactly(
            new ProcedureCall("Container.archive", "sp_archive", Set.of("id")),
            new ProcedureCall("Container.invalid", "sp_invalid", Set.of())
        );
        assertThat(diagnostics).hasSize(2);
        assertThat(diagnostics.get(0)).satisfies(diagnostic -> {
            assertThat(diagnostic.severity()).isEqualTo(LintSeverity.ERROR);
            assertThat(diagnostic.ruleId()).isEqualTo("JPQL001");
            assertThat(diagnostic.className()).isEqualTo(ContainerDeclarations.class.getName());
            assertThat(diagnostic.attributeName()).isEqualTo("Container.invalid");
            assertThat(diagnostic.message()).isEqualTo("Invalid query syntax");
        });
        assertThat(diagnostics.get(1)).satisfies(diagnostic -> {
            assertThat(diagnostic.severity()).isEqualTo(LintSeverity.ERROR);
            assertThat(diagnostic.ruleId()).isEqualTo("JPQL002");
            assertThat(diagnostic.className()).isEqualTo(ContainerDeclarations.class.getName());
            assertThat(diagnostic.attributeName()).isEqualTo("Container.invalid");
            assertThat(diagnostic.message()).isEqualTo("Invalid stored procedure");
        });
    }

    @Test
    void lint_withValidEntityAndSeverityOverrides_returnsNoDiagnostics() {
        HibernateNamedQueryLinter linter = HibernateNamedQueryLinter.of(
            List.of(TestEntity.class.getName()),
            Map.of("hibernate.dialect", "org.hibernate.dialect.H2Dialect"),
            getClass().getClassLoader()
        );

        assertThat(linter.lint(Map.of("JPQL001", LintSeverity.WARNING))).isEmpty();
    }

    @Test
    void lint_withNoEntities_returnsEmptyList() {
        assertThat(newLinter().lint()).isEmpty();
    }

    private static HibernateNamedQueryLinter newLinter() {
        return HibernateNamedQueryLinter.of(List.of(), Map.of(), HibernateNamedQueryLinterTest.class.getClassLoader());
    }

    private record QueryCall(String name, String query) {
    }

    private record ProcedureCall(String name, String procedureName, Set<String> parameterNames) {
    }

    private static class RecordingParser implements NamedObjectParser {

        private final List<QueryCall> queries = new ArrayList<>();
        private final List<ProcedureCall> procedures = new ArrayList<>();

        @Override
        public NamedObjectDescriptor parseQuery(String name, String query) {
            queries.add(new QueryCall(name, query));
            if ("INVALID JPQL".equals(query)) {
                throw new IllegalArgumentException("Invalid query syntax");
            }
            return null;
        }

        @Override
        public NamedObjectDescriptor parseStoredProcedure(String name, String procedureName, Set<String> parameterNames) {
            procedures.add(new ProcedureCall(name, procedureName, Set.copyOf(parameterNames)));
            if ("sp_invalid".equals(procedureName)) {
                throw new IllegalArgumentException("Invalid stored procedure");
            }
            return null;
        }

        @Override
        public void close() {
        }
    }
}