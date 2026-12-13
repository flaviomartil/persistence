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

/*
 * Copyright 2024-2026 JPersist
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://apache.org
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package hibernate.jakarta.persistence.tools.provider;

import hibernate.jakarta.persistence.tools.HibernateNamedQueryLinter;
import persistence.tools.NamedQueryLinter;
import persistence.tools.spi.NamedQueryLinterFactory;

import java.util.List;
import java.util.Map;

/**
 * Hibernate ORM&nbsp;6 service provider factory for {@link HibernateNamedQueryLinter}.
 * The linter receives the calling thread's context class loader for loading configured entity classes.
 *
 * @since 2.4.0
 */
public class HibernateNamedQueryLinterFactory extends HibernatePersistenceLinterFactory implements NamedQueryLinterFactory {

    /**
     * Creates a new {@code HibernateNamedQueryLinterFactory}.
     */
    public HibernateNamedQueryLinterFactory() {
        // Default no args constructor
    }

    /**
     * Creates a named-query linter using the current thread's context class loader.
     * A {@code null} settings map is treated as empty by the linter.
     *
     * @param entityClassNames fully qualified entity class names to inspect
     * @param settings Hibernate bootstrap settings; may be {@code null}
     * @return a Hibernate ORM&nbsp;6 named-query linter
     * @throws NullPointerException if {@code entityClassNames}, an entity name, a setting key or value,
     *                              or the current thread's context class loader is {@code null}
     */
    @Override
    public NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames, Map<String, String> settings) {
        return HibernateNamedQueryLinter.of(entityClassNames, settings, Thread.currentThread().getContextClassLoader());
    }

}
