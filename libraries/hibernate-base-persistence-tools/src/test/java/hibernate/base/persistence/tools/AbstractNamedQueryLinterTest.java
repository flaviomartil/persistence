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
import persistence.tools.NamedObjectDescriptor;
import persistence.tools.NamedObjectParser;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbstractNamedQueryLinterTest {

    @Test
    void shouldReturnEmptyListAndSkipParserCreationWhenEntityListIsEmpty() {
        AtomicBoolean parserCreated = new AtomicBoolean(false);
        TestNamedQueryLinter linter = new TestNamedQueryLinter(
            List.of(),
            Map.of(),
            getClass().getClassLoader(),
            () -> {
                parserCreated.set(true);
                return new StubNamedObjectParser(new AtomicBoolean(false));
            },
            (self, entityClass, parser, diagnostics) -> {}
        );

        assertThat(linter.lint()).isEmpty();
        assertThat(parserCreated).isFalse();
    }

    @Test
    void shouldPassWhenQueriesAndStoredProceduresAreValidAndCloseParser() {
        AtomicBoolean parserClosed = new AtomicBoolean(false);
        TestNamedQueryLinter linter = new TestNamedQueryLinter(
            List.of(SampleEntity.class.getName()),
            Map.of("hibernate.dialect", "org.hibernate.dialect.H2Dialect"),
            getClass().getClassLoader(),
            () -> new StubNamedObjectParser(parserClosed),
            (self, entityClass, parser, diagnostics) -> {
                self.validateQuery(parser, entityClass.getName(), "Sample.findAll", "SELECT s FROM SampleEntity s", diagnostics);
                self.validateStoredProcedure(parser, entityClass.getName(), "Sample.archive", "sp_archive", Set.of("id"), diagnostics);
            }
        );

        List<LintDiagnostic> diagnostics = linter.lint();

        assertThat(diagnostics).isEmpty();
        assertThat(parserClosed).isTrue();
        assertThat(linter.getEntityClassNames()).containsExactly(SampleEntity.class.getName());
        assertThat(linter.getParserSettings()).containsEntry("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
        assertThat(linter.getClassLoader()).isSameAs(getClass().getClassLoader());
    }

    @Test
    void shouldCaptureInvalidQueryAndProcedureDiagnosticsAndApplySeverityOverrides() {
        AtomicBoolean parserClosed = new AtomicBoolean(false);
        TestNamedQueryLinter linter = new TestNamedQueryLinter(
            List.of(SampleEntity.class.getName()),
            null,
            getClass().getClassLoader(),
            () -> new StubNamedObjectParser(parserClosed),
            (self, entityClass, parser, diagnostics) -> {
                self.validateQuery(parser, entityClass.getName(), "Sample.brokenQuery", "INVALID JPQL", diagnostics);
                self.validateStoredProcedure(parser, entityClass.getName(), "Sample.brokenProc", "sp_broken", Set.of(), diagnostics);
            }
        );

        // 1. Default severities (both ERROR)
        List<LintDiagnostic> defaultDiagnostics = linter.lint();
        assertThat(defaultDiagnostics).hasSize(2);
        assertThat(defaultDiagnostics.get(0)).satisfies(d -> {
            assertThat(d.ruleId()).isEqualTo("JPQL001");
            assertThat(d.severity()).isEqualTo(LintSeverity.ERROR);
            assertThat(d.className()).isEqualTo(SampleEntity.class.getName());
            assertThat(d.attributeName()).isEqualTo("Sample.brokenQuery");
            assertThat(d.message()).isEqualTo("Syntax error in query");
        });
        assertThat(defaultDiagnostics.get(1)).satisfies(d -> {
            assertThat(d.ruleId()).isEqualTo("JPQL002");
            assertThat(d.severity()).isEqualTo(LintSeverity.ERROR);
            assertThat(d.attributeName()).isEqualTo("Sample.brokenProc");
            assertThat(d.message()).isEqualTo("IllegalArgumentException");
        });
        assertThat(parserClosed).isTrue();

        // 2. Severity override remapping and OFF suppression
        Map<String, LintSeverity> overrides = Map.of(
            "JPQL001", LintSeverity.WARNING,
            "JPQL002", LintSeverity.OFF
        );
        List<LintDiagnostic> overridden = linter.lint(overrides);
        assertThat(overridden)
            .singleElement()
            .extracting(LintDiagnostic::ruleId, LintDiagnostic::severity)
            .containsExactly("JPQL001", LintSeverity.WARNING);
    }

    @Test
    void shouldCloseParserAndThrowIllegalStateExceptionWhenEntityClassNotFound() {
        AtomicBoolean parserClosed = new AtomicBoolean(false);
        TestNamedQueryLinter linter = new TestNamedQueryLinter(
            List.of("com.example.MissingEntity"),
            Map.of(),
            getClass().getClassLoader(),
            () -> new StubNamedObjectParser(parserClosed),
            (self, entityClass, parser, diagnostics) -> {}
        );

        assertThatThrownBy(linter::lint)
            .isInstanceOf(IllegalStateException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class);
        assertThat(parserClosed).isTrue();
    }

    // --- Test Fixtures ---

    public static class SampleEntity {
    }

    @FunctionalInterface
    interface ParserSupplier {
        NamedObjectParser get();
    }

    @FunctionalInterface
    interface QueryLintAction {
        void execute(AbstractNamedQueryLinter self, Class<?> entityClass, NamedObjectParser parser, List<LintDiagnostic> diagnostics);
    }

    static class TestNamedQueryLinter extends AbstractNamedQueryLinter {

        private final ParserSupplier parserSupplier;
        private final QueryLintAction lintAction;

        TestNamedQueryLinter(List<String> entityClassNames,
                             Map<String, String> settings,
                             ClassLoader classLoader,
                             ParserSupplier parserSupplier,
                             QueryLintAction lintAction) {
            super(entityClassNames, settings, classLoader);
            this.parserSupplier = parserSupplier;
            this.lintAction = lintAction;
        }

        @Override
        protected NamedObjectParser createNamedObjectParser() {
            return parserSupplier.get();
        }

        @Override
        protected void lintEntityQueries(Class<?> entityClass,
                                         NamedObjectParser parser,
                                         List<LintDiagnostic> diagnostics) {
            lintAction.execute(this, entityClass, parser, diagnostics);
        }
    }

    static class StubNamedObjectParser implements NamedObjectParser {

        private final AtomicBoolean closed;

        StubNamedObjectParser(AtomicBoolean closed) {
            this.closed = closed;
        }

        @Override
        public NamedObjectDescriptor parseQuery(String name, String query) {
            if ("INVALID JPQL".equals(query)) {
                throw new IllegalArgumentException("Syntax error in query");
            }
            return NamedObjectDescriptor.of(name, query, Set.of(), Set.of());
        }

        @Override
        public NamedObjectDescriptor parseStoredProcedure(String logicalName, String procedureName, Set<String> parameterNames) {
            if ("sp_broken".equals(procedureName)) {
                throw new IllegalArgumentException(); // Null message branch coverage
            }
            return NamedObjectDescriptor.of(logicalName, procedureName, Set.of());
        }

        @Override
        public void close() {
            closed.set(true);
        }
    }
}
