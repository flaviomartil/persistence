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

package persistence.tools.spi;

import persistence.tools.NamedQueryLinter;

import java.util.List;
import java.util.Map;

/**
 * Service Provider Interface (SPI) factory for creating {@link NamedQueryLinter}
 * instances bound to a specific JPA specification namespace.
 *
 * <p>Concrete provider implementations are discovered at runtime via {@link java.util.ServiceLoader}
 * using the static {@code newNamedQueryLinterFactory} lookup methods.</p>
 *
 * <p>Settings supplied when creating a linter configure provider-specific behavior. They are
 * distinct from per-rule severity overrides, which are supplied to
 * {@link NamedQueryLinter#lint(java.util.Map)}.</p>
 *
 * @since 4.4.0
 * @see NamedQueryLinter
 * @see PersistenceLinterFactory
 */
public interface NamedQueryLinterFactory extends PersistenceLinterFactory {

    /**
     * Creates a new {@link NamedQueryLinter} configured with the provider's default settings.
     *
     * @param entityClassNames the fully qualified names of the compiled JPA entity classes to inspect
     * @return a configured {@link NamedQueryLinter} instance
     */
    default NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames) {
        return newNamedQueryLinter(entityClassNames, Map.of());
    }

    /**
     * Creates a new {@link NamedQueryLinter} configured with custom provider settings.
     *
     * @param entityClassNames the fully qualified names of the compiled JPA entity classes to inspect
     * @param settings         provider-specific configuration properties merged over default settings;
     *                         these are not per-rule severity overrides
     * @return a configured {@link NamedQueryLinter} instance
     */
    NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames, Map<String, String> settings);

    /**
     * Discovers and returns a {@link NamedQueryLinterFactory} supporting the given JPA specification version
     * using the current thread's context class loader.
     *
     * @param jpaVersion the target JPA version string (e.g., {@code "2.2"}, {@code "3.1"})
     * @return the matching {@link NamedQueryLinterFactory} provider
     * @throws IllegalArgumentException if the JPA version is unsupported
     * @throws IllegalStateException    if no provider matches the resolved namespace
     */
    static NamedQueryLinterFactory newNamedQueryLinterFactory(String jpaVersion) {
        return PersistenceLinterFactory.newPersistenceLinterFactory(jpaVersion, NamedQueryLinterFactory.class);
    }

    /**
     * Discovers and returns a {@link NamedQueryLinterFactory} supporting the given JPA specification version
     * using the specified {@link ClassLoader}.
     *
     * @param jpaVersion  the target JPA version string (e.g., {@code "2.2"}, {@code "3.1"})
     * @param classLoader the class loader used to locate provider implementations
     * @return the matching {@link NamedQueryLinterFactory} provider
     * @throws IllegalArgumentException if the JPA version is unsupported
     * @throws IllegalStateException    if no provider matches the resolved namespace
     */
    static NamedQueryLinterFactory newNamedQueryLinterFactory(String jpaVersion, ClassLoader classLoader) {
        return PersistenceLinterFactory.newPersistenceLinterFactory(jpaVersion, NamedQueryLinterFactory.class, classLoader);
    }

    /**
     * Discovers and returns a {@link NamedQueryLinterFactory} supporting the given JPA specification version
     * within the specified JPMS {@link ModuleLayer}.
     *
     * @param jpaVersion  the target JPA version string (e.g., {@code "2.2"}, {@code "3.1"})
     * @param moduleLayer the module layer used to locate provider implementations
     * @return the matching {@link NamedQueryLinterFactory} provider
     * @throws IllegalArgumentException if the JPA version is unsupported
     * @throws IllegalStateException    if no provider matches the resolved namespace
     */
    static NamedQueryLinterFactory newNamedQueryLinterFactory(String jpaVersion, ModuleLayer moduleLayer) {
        return PersistenceLinterFactory.newPersistenceLinterFactory(jpaVersion, NamedQueryLinterFactory.class, moduleLayer);
    }

}
