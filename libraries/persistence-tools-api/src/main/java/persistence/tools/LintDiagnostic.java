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

/**
 * Immutable diagnostic record representing a single finding reported by an
 * {@link EntityModelLinter} or {@link NamedQueryLinter}. The {@link #subjectType()} and
 * {@link #subjectName()} components identify the target context; subject-name conventions
 * may depend on the provider and rule.
 *
 * @param severity      the severity level of the finding (e.g., {@link LintSeverity#ERROR},
 *                      {@link LintSeverity#WARNING}, or {@link LintSeverity#INFO})
 * @param ruleId        the unique identifier of the violated linting rule
 * @param className     the name of the class or provider-defined context associated with the finding;
 *                      class-specific findings may use the fully qualified name of an entity or embeddable
 * @param subjectType   the kind of target element associated with the finding
 *                      ({@link LintSubjectType})
 * @param subjectName   the provider-reported name associated with the target; its interpretation may
 *                      depend on the provider and rule (for example, a parameter finding may identify
 *                      the enclosing declaration here and the parameter in {@code message})
 * @param message       a human-readable description of the finding; suggested remediation may be included
 * @since 4.2.0
 * @see EntityModelLinter
 * @see NamedQueryLinter
 * @see LintSeverity
 * @see LintSubjectType
 */
public record LintDiagnostic(LintSeverity severity,
                             String ruleId,
                             String className,
                             LintSubjectType subjectType,
                             String subjectName,
                             String message) {
}
