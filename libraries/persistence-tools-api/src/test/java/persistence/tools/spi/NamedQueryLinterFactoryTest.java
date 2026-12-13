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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import persistence.test.mock.MockJakartaNamedQueryLinterFactory;
import persistence.test.mock.MockJavaxNamedQueryLinterFactory;
import persistence.test.mock.TestModuleLayers;
import persistence.tools.EntityModelLinter;
import persistence.tools.LintDiagnostic;
import persistence.tools.LintSeverity;
import persistence.tools.NamedQueryLinter;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NamedQueryLinterFactoryTest {

    public static class CustomJakartaNamedQueryLinterFactory implements NamedQueryLinterFactory {
        @Override
        public NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames, Map<String, String> settings) {
            return severityOverrides -> Collections.emptyList();
        }

        @Override
        public String getSupportedNamespace() {
            return "jakarta";
        }
    }

    public static class CustomJavaxNamedQueryLinterFactory implements NamedQueryLinterFactory {
        @Override
        public NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames, Map<String, String> settings) {
            return severityOverrides -> Collections.emptyList();
        }

        @Override
        public String getSupportedNamespace() {
            return "javax";
        }
    }

    static class InMemoryClassLoader extends ClassLoader {
        private final Class<?> providerClass;

        InMemoryClassLoader(ClassLoader parent, Class<?> providerClass) {
            super(parent);
            this.providerClass = providerClass;
        }

        @Override
        public Enumeration<URL> getResources(String name) throws IOException {
            if (("META-INF/services/" + NamedQueryLinterFactory.class.getName()).equals(name)) {
                URL url = new URL("test", null, -1, "/", new URLStreamHandler() {
                    @Override
                    protected URLConnection openConnection(URL u) {
                        return new URLConnection(u) {
                            @Override
                            public void connect() {}

                            @Override
                            public InputStream getInputStream() {
                                return new ByteArrayInputStream((providerClass.getName() + "\n").getBytes(StandardCharsets.UTF_8));
                            }
                        };
                    }
                });
                return Collections.enumeration(List.of(url));
            }
            return super.getResources(name);
        }
    }

    @Test
    void lintSeverity_containsOffForRuleSuppression() {
        assertThat(LintSeverity.valueOf("OFF")).isEqualTo(LintSeverity.OFF);
        assertThat(LintSeverity.values()).contains(LintSeverity.OFF);
    }

    @Test
    void newNamedQueryLinter_withDefaultSettings_delegatesToOverloadedMethod() {
        AtomicReference<Map<String, String>> capturedSettings = new AtomicReference<>();
        AtomicReference<List<String>> capturedClasses = new AtomicReference<>();

        NamedQueryLinterFactory factory = new NamedQueryLinterFactory() {
            @Override
            public NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames, Map<String, String> settings) {
                capturedClasses.set(entityClassNames);
                capturedSettings.set(settings);
                return severityOverrides -> Collections.emptyList();
            }

            @Override
            public String getSupportedNamespace() {
                return "jakarta";
            }
        };

        List<String> classNames = List.of("com.example.User", "com.example.Order");
        NamedQueryLinter linter = factory.newNamedQueryLinter(classNames);

        assertThat(linter).isNotNull();
        assertThat(capturedClasses.get()).isEqualTo(classNames);
        assertThat(capturedSettings.get()).isNotNull().isEmpty();
    }

    @Test
    void newNamedQueryLinter_withCustomSettings_passesSettingsCorrectly() {
        AtomicReference<Map<String, String>> capturedSettings = new AtomicReference<>();
        AtomicReference<List<String>> capturedClasses = new AtomicReference<>();

        NamedQueryLinterFactory factory = new NamedQueryLinterFactory() {
            @Override
            public NamedQueryLinter newNamedQueryLinter(List<String> entityClassNames, Map<String, String> settings) {
                capturedClasses.set(entityClassNames);
                capturedSettings.set(settings);
                return severityOverrides -> Collections.emptyList();
            }

            @Override
            public String getSupportedNamespace() {
                return "jakarta";
            }
        };

        List<String> classNames = List.of("com.example.User");
        Map<String, String> settings = Map.of("strictMode", "true");
        NamedQueryLinter linter = factory.newNamedQueryLinter(classNames, settings);

        assertThat(linter).isNotNull();
        assertThat(capturedClasses.get()).isEqualTo(classNames);
        assertThat(capturedSettings.get()).isEqualTo(settings);
    }

    @Test
    void namedQueryLinterLint_withNoOverrides_delegatesToLintWithEmptyOverrides() {
        AtomicReference<Map<String, LintSeverity>> capturedOverrides = new AtomicReference<>();
        LintDiagnostic diagnostic = new LintDiagnostic(LintSeverity.WARNING, "NQ001",
            "com.example.Order", "findByStatus", "Example finding");

        NamedQueryLinter linter = severityOverrides -> {
            capturedOverrides.set(severityOverrides);
            return List.of(diagnostic);
        };

        assertThat(linter.lint()).containsExactly(diagnostic);
        assertThat(capturedOverrides.get()).isNotNull().isEmpty();
    }

    @Test
    void namedQueryLinterLint_withOverrides_passesOverridesThrough() {
        AtomicReference<Map<String, LintSeverity>> capturedOverrides = new AtomicReference<>();

        NamedQueryLinter linter = severityOverrides -> {
            capturedOverrides.set(severityOverrides);
            return Collections.emptyList();
        };

        Map<String, LintSeverity> overrides = Map.of("NQ001", LintSeverity.OFF, "NQ002", LintSeverity.ERROR);
        assertThat(linter.lint(overrides)).isEmpty();
        assertThat(capturedOverrides.get()).isEqualTo(overrides);
    }

    @Test
    void entityModelLinterLint_withNoOverrides_delegatesToLintWithEmptyOverrides() {
        AtomicReference<Map<String, LintSeverity>> capturedOverrides = new AtomicReference<>();
        LintDiagnostic diagnostic = new LintDiagnostic(LintSeverity.ERROR, "JPA001",
            "com.example.Order", null, "Example finding");

        EntityModelLinter linter = severityOverrides -> {
            capturedOverrides.set(severityOverrides);
            return List.of(diagnostic);
        };

        assertThat(linter.lint()).containsExactly(diagnostic);
        assertThat(capturedOverrides.get()).isNotNull().isEmpty();
    }

    @Test
    void entityModelLinterLint_withOverrides_passesOverridesThrough() {
        AtomicReference<Map<String, LintSeverity>> capturedOverrides = new AtomicReference<>();

        EntityModelLinter linter = severityOverrides -> {
            capturedOverrides.set(severityOverrides);
            return Collections.emptyList();
        };

        Map<String, LintSeverity> overrides = Map.of("JPA001", LintSeverity.OFF);
        assertThat(linter.lint(overrides)).isEmpty();
        assertThat(capturedOverrides.get()).isEqualTo(overrides);
    }

    @Test
    void newNamedQueryLinterFactory_withUnsupportedVersion_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory("1.0"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported JPA version: 1.0");
    }

    @Test
    void newNamedQueryLinterFactory_withNullVersion_throwsException() {
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(null))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"4.0", "0.0", "99", "abc", ""})
    void newNamedQueryLinterFactory_withVariousInvalidVersions_throwsIllegalArgumentException(String version) {
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(version))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported JPA version: " + version);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2.0", "2.1", "2.2"})
    void newNamedQueryLinterFactory_withLegacyVersions_resolvesJavaxNamespace(String version) {
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(version))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("javax")
            .hasMessageContaining("NamedQueryLinterFactory");
    }

    @ParameterizedTest
    @ValueSource(strings = {"3.0", "3.1", "3.2"})
    void newNamedQueryLinterFactory_withJakartaVersions_resolvesJakartaNamespace(String version) {
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(version))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("jakarta")
            .hasMessageContaining("NamedQueryLinterFactory");
    }

    @Test
    void newNamedQueryLinterFactory_withClassLoader_discoversCustomFactory() {
        ClassLoader classLoader = new InMemoryClassLoader(getClass().getClassLoader(), CustomJakartaNamedQueryLinterFactory.class);
        NamedQueryLinterFactory factory = NamedQueryLinterFactory.newNamedQueryLinterFactory("3.1", classLoader);
        assertThat(factory).isNotNull().isInstanceOf(CustomJakartaNamedQueryLinterFactory.class);
        assertThat(factory.getSupportedNamespace()).isEqualTo("jakarta");
    }

    @Test
    void newNamedQueryLinterFactory_withClassLoader_discoversCustomLegacyFactory() {
        ClassLoader classLoader = new InMemoryClassLoader(getClass().getClassLoader(), CustomJavaxNamedQueryLinterFactory.class);
        NamedQueryLinterFactory factory = NamedQueryLinterFactory.newNamedQueryLinterFactory("2.2", classLoader);
        assertThat(factory).isNotNull().isInstanceOf(CustomJavaxNamedQueryLinterFactory.class);
        assertThat(factory.getSupportedNamespace()).isEqualTo("javax");
    }

    @Test
    void newNamedQueryLinterFactory_withClassLoader_withUnsupportedVersion_throwsIllegalArgumentException() {
        ClassLoader classLoader = getClass().getClassLoader();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory("1.0", classLoader))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported JPA version: 1.0");
    }

    @Test
    void newNamedQueryLinterFactory_withClassLoader_whenNoProviderFound_throwsIllegalStateException() {
        ClassLoader classLoader = ClassLoader.getPlatformClassLoader();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory("3.1", classLoader))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("NamedQueryLinterFactory");
    }

    @Test
    void newNamedQueryLinterFactoryViaPersistenceLinterFactory_withClassLoader_discoversCustomFactory() {
        ClassLoader classLoader = new InMemoryClassLoader(getClass().getClassLoader(), CustomJakartaNamedQueryLinterFactory.class);
        NamedQueryLinterFactory factory = PersistenceLinterFactory.newNamedQueryLinterFactory("3.1", classLoader);
        assertThat(factory).isNotNull().isInstanceOf(CustomJakartaNamedQueryLinterFactory.class);
    }

    @Test
    void newNamedQueryLinterFactoryViaPersistenceLinterFactory_withUnsupportedVersion_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> PersistenceLinterFactory.newNamedQueryLinterFactory("1.0"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported JPA version: 1.0");
    }

    @Test
    void newNamedQueryLinterFactory_withModuleLayer_discoversCustomFactory() {
        ModuleLayer layer = TestModuleLayers.createModularLayer(
            getClass().getClassLoader(),
            NamedQueryLinterFactory.class,
            MockJakartaNamedQueryLinterFactory.class
        );

        Object factory = TestModuleLayers.invokeStatic(
            layer,
            NamedQueryLinterFactory.class,
            "newNamedQueryLinterFactory",
            new Class<?>[]{String.class, ModuleLayer.class},
            "3.1",
            layer
        );

        assertThat(factory).isNotNull();
        assertThat(factory.getClass().getName()).isEqualTo(MockJakartaNamedQueryLinterFactory.class.getName());
    }

    @Test
    void newNamedQueryLinterFactory_withModuleLayer_discoversCustomLegacyFactory() {
        ModuleLayer layer = TestModuleLayers.createModularLayer(
            getClass().getClassLoader(),
            NamedQueryLinterFactory.class,
            MockJavaxNamedQueryLinterFactory.class
        );

        Object factory = TestModuleLayers.invokeStatic(
            layer,
            NamedQueryLinterFactory.class,
            "newNamedQueryLinterFactory",
            new Class<?>[]{String.class, ModuleLayer.class},
            "2.2",
            layer
        );

        assertThat(factory).isNotNull();
        assertThat(factory.getClass().getName()).isEqualTo(MockJavaxNamedQueryLinterFactory.class.getName());
    }

    @Test
    void newNamedQueryLinterFactory_withModuleLayer_withNullVersion_throwsNullPointerException() {
        ModuleLayer bootLayer = ModuleLayer.boot();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(null, bootLayer))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"4.0", "0.0", "99", "abc", ""})
    void newNamedQueryLinterFactory_withModuleLayer_withVariousInvalidVersions_throwsIllegalArgumentException(String version) {
        ModuleLayer bootLayer = ModuleLayer.boot();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(version, bootLayer))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported JPA version: " + version);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2.0", "2.1", "2.2"})
    void newNamedQueryLinterFactory_withModuleLayer_withLegacyVersions_resolvesJavaxNamespace(String version) {
        ModuleLayer bootLayer = ModuleLayer.boot();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(version, bootLayer))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("javax");
    }

    @ParameterizedTest
    @ValueSource(strings = {"3.0", "3.1", "3.2"})
    void newNamedQueryLinterFactory_withModuleLayer_withJakartaVersions_resolvesJakartaNamespace(String version) {
        ModuleLayer bootLayer = ModuleLayer.boot();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory(version, bootLayer))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("jakarta");
    }

    @Test
    void newNamedQueryLinterFactory_withModuleLayer_withUnsupportedVersion_throwsIllegalArgumentException() {
        ModuleLayer bootLayer = ModuleLayer.boot();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory("1.0", bootLayer))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported JPA version: 1.0");
    }

    @Test
    void newNamedQueryLinterFactory_withModuleLayer_whenNoProviderFound_throwsIllegalStateException() {
        ModuleLayer bootLayer = ModuleLayer.boot();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory("3.1", bootLayer))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("NamedQueryLinterFactory");
    }

    @Test
    void newNamedQueryLinterFactory_withEmptyModuleLayer_whenNoProviderFound_throwsIllegalStateException() {
        ModuleLayer emptyLayer = ModuleLayer.empty();
        assertThatThrownBy(() -> NamedQueryLinterFactory.newNamedQueryLinterFactory("3.1", emptyLayer))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("NamedQueryLinterFactory");
    }

}
