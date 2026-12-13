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
 * Classifies the kinds of persistence model elements associated with a {@link LintDiagnostic}.
 * The interpretation of the diagnostic's {@code subjectName} is provider- and rule-specific;
 * for example, a {@link #PARAMETER} finding may use the enclosing declaration's name while
 * identifying the parameter itself in the diagnostic message.
 *
 * @since 4.4.0
 * @see LintDiagnostic
 */
public enum LintSubjectType {

    /** A JPA entity or mapped superclass type (class-level finding). */
    ENTITY,

    /** A persistent field or getter attribute on an entity. */
    ATTRIBUTE,

    /** A {@code @NamedQuery} declaration. */
    NAMED_QUERY,

    /** A {@code @NamedStoredProcedureQuery} declaration. */
    STORED_PROCEDURE,

    /** A named parameter inside a query or stored procedure declaration. */
    PARAMETER

}
