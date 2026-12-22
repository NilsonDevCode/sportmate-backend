package com.sportmate.backend.documentation;

import com.jayway.jsonpath.JsonPath;
import com.sportmate.backend.configuration.TestcontainersConfiguration;
import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prevents undocumented application routes and stale OpenAPI operations. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class ApiContractIntegrationTest {

    private static final Path CONTRACT = Path.of("docs", "openapi.json");
    private static final String SCHEMAS_QUERY = "$.components.schemas";
    private static final String JAVA_TYPE = "x-java-type";
    private static final String PROPERTIES = "properties";
    private static final String ENUM_VALUES = "enum";
    private static final String PATHS_QUERY = "$.paths";
    private static final String API_PREFIX = "/api/v1/";
    private static final String APPLICATION_PACKAGE = "com.sportmate.backend.";
    private static final String SEPARATOR = " ";
    private static final int EXPECTED_OPERATIONS = 44;

    private final ApplicationContext context;

    @Autowired
    ApiContractIntegrationTest(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void documentsEveryApplicationRouteExactlyOnce() throws IOException {
        Set<String> documented = documentedOperations();
        Set<String> actual = actualOperations();
        assertEquals(EXPECTED_OPERATIONS, documented.size());
        assertEquals(actual, documented);
    }

    @Test
    void documentedRecordFieldsMatchJavaRecords() throws IOException, ClassNotFoundException {
        Map<String, Map<String, Object>> schemas = documentedSchemas();
        for (Map.Entry<String, Map<String, Object>> entry : schemas.entrySet()) {
            Map<String, Object> schema = entry.getValue();
            if (schema.get(PROPERTIES) instanceof Map<?, ?> properties) {
                Class<?> type = schemaType(schema);
                assertTrue(type.isRecord(), entry.getKey());
                Set<String> fields = Arrays.stream(type.getRecordComponents())
                        .map(RecordComponent::getName).collect(Collectors.toSet());
                assertEquals(fields, properties.keySet(), entry.getKey());
            }
        }
    }

    @Test
    void documentedEnumValuesMatchJavaEnums() throws IOException, ClassNotFoundException {
        for (Map.Entry<String, Map<String, Object>> entry : documentedSchemas().entrySet()) {
            Map<String, Object> schema = entry.getValue();
            if (schema.get(ENUM_VALUES) instanceof List<?> values) {
                Class<?> type = schemaType(schema);
                assertTrue(type.isEnum(), entry.getKey());
                Set<String> names = Arrays.stream(type.getEnumConstants())
                        .map(value -> ((Enum<?>) value).name()).collect(Collectors.toSet());
                assertEquals(names, new HashSet<>(values), entry.getKey());
            }
        }
    }

    private Map<String, Map<String, Object>> documentedSchemas() throws IOException {
        return JsonPath.read(Files.readString(CONTRACT, StandardCharsets.UTF_8), SCHEMAS_QUERY);
    }

    private Class<?> schemaType(Map<String, Object> schema) throws ClassNotFoundException {
        return Class.forName((String) schema.get(JAVA_TYPE));
    }

    private Set<String> documentedOperations() throws IOException {
        String json = Files.readString(CONTRACT, StandardCharsets.UTF_8);
        Map<String, Map<String, Object>> paths = JsonPath.read(json, PATHS_QUERY);
        Set<String> operations = new HashSet<>();
        paths.forEach((path, methods) -> methods.keySet().forEach(method -> {
            assertTrue(path.startsWith(API_PREFIX));
            operations.add(RequestMethod.valueOf(method.toUpperCase(Locale.ROOT)).name() + SEPARATOR + path);
        }));
        return operations;
    }

    private Set<String> actualOperations() {
        Set<String> operations = new HashSet<>();
        context.getBeansOfType(RequestMappingHandlerMapping.class).values().forEach(mapping ->
                mapping.getHandlerMethods().forEach((route, handler) -> {
                    if (handler.getBeanType().getPackageName().startsWith(APPLICATION_PACKAGE)) {
                        addOperations(route, operations);
                    }
                }));
        return operations;
    }

    private void addOperations(RequestMappingInfo route, Set<String> operations) {
        assertTrue(!route.getMethodsCondition().getMethods().isEmpty());
        for (String path : route.getPatternValues()) {
            assertTrue(path.startsWith(API_PREFIX));
            for (RequestMethod method : route.getMethodsCondition().getMethods()) {
                operations.add(method.name() + SEPARATOR + path);
            }
        }
    }
}
