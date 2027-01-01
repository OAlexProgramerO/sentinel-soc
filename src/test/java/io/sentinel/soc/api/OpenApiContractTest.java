package io.sentinel.soc.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.sentinel.soc.asset.api.AssetController;
import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.shared.security.AuthenticatedActorResolver;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.webmvc.core.configuration.MultipleOpenApiSupportConfiguration;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ValueConstants;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

@WebMvcTest(AssetController.class)
@AutoConfigureMockMvc(addFilters = false)
@ImportAutoConfiguration({
  SpringDocConfiguration.class,
  SpringDocWebMvcConfiguration.class,
  MultipleOpenApiSupportConfiguration.class
})
@EnableConfigurationProperties(SpringDocConfigProperties.class)
class OpenApiContractTest {

  private static final Pattern PATH_PARAMETER = Pattern.compile("\\{([^}]+)}");

  private final ObjectMapper objectMapper = new ObjectMapper();

  @MockitoBean private AssetService assetService;
  @MockitoBean private AuthenticatedActorResolver actorResolver;
  @Autowired private MockMvc mockMvc;

  private static Map<String, Object> specification;
  private Map<String, Object> runtimeSpecification;

  @BeforeAll
  static void loadSpecification() throws IOException {
    try (InputStream input = Files.newInputStream(Path.of("docs/api/openapi.yaml"))) {
      specification = asMap(new Yaml(new SafeConstructor(new LoaderOptions())).load(input));
    }
  }

  @BeforeEach
  void loadRuntimeSpecification() throws Exception {
    String document =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    runtimeSpecification =
        objectMapper.readValue(document, new TypeReference<Map<String, Object>>() {});
  }

  @Test
  void documentsEveryImplementedAssetAndAuditRoute() {
    Map<String, Set<String>> implemented = implementedOperations();
    Map<String, Set<String>> documented = documentedAssetOperations();

    assertThat(documented).containsExactlyInAnyOrderEntriesOf(implemented);
  }

  @Test
  void documentsTheImplementedAssetQueryParametersAndConstraints() {
    Map<String, Object> paths = asMap(specification.get("paths"));
    Map<String, Map<String, Object>> parameterSchemas = new HashMap<>();

    for (Method method : AssetController.class.getDeclaredMethods()) {
      RequestMapping mapping =
          AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
      if (mapping == null) {
        continue;
      }

      RequestMapping controllerMapping =
          AnnotatedElementUtils.findMergedAnnotation(AssetController.class, RequestMapping.class);
      String path = operationPath(controllerMapping, mapping);
      Map<String, Object> pathItem = asMap(paths.get(path));
      String httpMethod = mapping.method()[0].name().toLowerCase(Locale.ROOT);
      Map<String, Object> operation = asMap(pathItem.get(httpMethod));

      Map<String, Map<String, Object>> documentedPathParameters =
          parametersIn(pathItem, operation, "path");
      Set<String> implementedPathParameters = pathParameterNames(path);
      assertThat(implementedPathParameters)
          .as("controller path variables for %s %s", httpMethod, path)
          .containsExactlyInAnyOrderElementsOf(pathVariables(method));
      assertThat(documentedPathParameters.keySet())
          .as("path parameters for %s %s", httpMethod, path)
          .containsExactlyInAnyOrderElementsOf(implementedPathParameters);
      documentedPathParameters.forEach((name, parameter) -> {
        assertThat(parameter.get("required"))
            .as("required flag for path parameter %s on %s", name, path)
            .isEqualTo(true);
        assertThat(asMap(parameter.get("schema")).get("format"))
            .as("path parameter format for %s on %s", name, path)
            .isEqualTo("uuid");
      });

      Map<String, Parameter> implementedParameters = requestParameters(method);
      Map<String, Map<String, Object>> documentedParameters =
          parametersIn(pathItem, operation, "query");
      assertThat(documentedParameters.keySet())
          .as("query parameters for %s %s", httpMethod, path)
          .containsExactlyInAnyOrderElementsOf(implementedParameters.keySet());

      implementedParameters.forEach((name, parameter) -> {
        Map<String, Object> documentedParameter = documentedParameters.get(name);
        assertThat(Boolean.TRUE.equals(documentedParameter.get("required")))
            .as("required flag for %s on %s", name, path)
            .isEqualTo(
                parameter.getAnnotation(RequestParam.class).required()
                    && parameter
                        .getAnnotation(RequestParam.class)
                        .defaultValue()
                        .equals(ValueConstants.DEFAULT_NONE));
        Map<String, Object> schema = asMap(documentedParameter.get("schema"));
        parameterSchemas.put(name, schema);
        assertThat(schema.get("type"))
            .as("schema type for %s on %s", name, path)
            .isEqualTo(parameter.getType() == int.class ? "integer" : "string");

        RequestParam requestParam = parameter.getAnnotation(RequestParam.class);
        if (!requestParam.defaultValue().equals(ValueConstants.DEFAULT_NONE)) {
          assertThat(String.valueOf(schema.get("default")))
              .as("default for %s on %s", name, path)
              .isEqualTo(requestParam.defaultValue());
        }
        Min minimum = parameter.getAnnotation(Min.class);
        if (minimum != null) {
          assertThat(((Number) schema.get("minimum")).longValue())
              .as("minimum for %s on %s", name, path)
              .isEqualTo(minimum.value());
        }
        Max maximum = parameter.getAnnotation(Max.class);
        if (maximum != null) {
          assertThat(((Number) schema.get("maximum")).longValue())
              .as("maximum for %s on %s", name, path)
              .isEqualTo(maximum.value());
        }
      });
    }

    assertThat(parameterSchemas.get("search").get("maxLength"))
        .isEqualTo(AssetInventoryFilter.MAX_SEARCH_LENGTH);
    assertThat(parameterSchemas.get("from").get("format")).isEqualTo("date-time");
    assertThat(parameterSchemas.get("to").get("format")).isEqualTo("date-time");
    assertThat(stringSet(parameterSchemas.get("assetType").get("enum")))
        .containsExactlyInAnyOrderElementsOf(enumNames(AssetType.values()));
    assertThat(stringSet(parameterSchemas.get("status").get("enum")))
        .containsExactlyInAnyOrderElementsOf(enumNames(AssetStatus.values()));
    assertThat(stringSet(parameterSchemas.get("eventType").get("enum")))
        .containsExactlyInAnyOrderElementsOf(enumNames(AssetAuditAction.values()));
  }

  @Test
  void documentsImplementedSuccessAndErrorResponsesForAssetOperations() {
    Map<String, Set<String>> expectedResponses =
        Map.of(
            "GET /assets", Set.of("200", "400", "401", "403", "500"),
            "POST /assets", Set.of("201", "400", "401", "403", "500"),
            "GET /assets/{assetId}", Set.of("200", "400", "401", "403", "404", "500"),
            "PUT /assets/{assetId}", Set.of("200", "400", "401", "403", "404", "409", "500"),
            "GET /assets/{assetId}/audit-history", Set.of("200", "400", "401", "403", "404", "500"),
            "GET /assets/audit-events/{eventId}", Set.of("200", "400", "401", "403", "404", "500"),
            "POST /assets/{assetId}/deactivate",
                Set.of("200", "400", "401", "403", "404", "409", "500"));
    Map<String, String> successfulSchemas =
        Map.of(
            "GET /assets", "AssetPage",
            "POST /assets", "Asset",
            "GET /assets/{assetId}", "Asset",
            "PUT /assets/{assetId}", "Asset",
            "GET /assets/{assetId}/audit-history", "AssetAuditHistoryPage",
            "GET /assets/audit-events/{eventId}", "AssetAuditEventDetails",
            "POST /assets/{assetId}/deactivate", "Asset");
    Map<String, Object> paths = asMap(specification.get("paths"));

    expectedResponses.forEach((operationKey, expected) -> {
      String[] keyParts = operationKey.split(" ", 2);
      Map<String, Object> pathItem = asMap(paths.get(keyParts[1]));
      Map<String, Object> operation = asMap(pathItem.get(keyParts[0].toLowerCase(Locale.ROOT)));
      Map<String, Object> responses = asMap(operation.get("responses"));

      assertThat(responses.keySet())
          .as("documented responses for %s", operationKey)
          .containsExactlyInAnyOrderElementsOf(expected);
      String successCode = expected.contains("201") ? "201" : "200";
      Map<String, Object> successResponse = asMap(responses.get(successCode));
      Map<String, Object> successContent = asMap(successResponse.get("content"));
      Map<String, Object> jsonContent = asMap(successContent.get("application/json"));
      assertThat(asMap(jsonContent.get("schema")).get("$ref"))
          .as("success schema for %s", operationKey)
          .isEqualTo("#/components/schemas/" + successfulSchemas.get(operationKey));
      for (String code : expected) {
        if (Integer.parseInt(code) < 400) {
          continue;
        }
        Map<String, Object> response = resolveResponse(asMap(responses.get(code)));
        Map<String, Object> errorContent = asMap(response.get("content"));
        assertThat(errorContent)
            .as("error content type for %s %s", operationKey, code)
            .containsKey("application/problem+json");
        assertThat(
                asMap(asMap(errorContent.get("application/problem+json")).get("schema"))
                    .get("$ref"))
            .as("error schema for %s %s", operationKey, code)
            .isEqualTo("#/components/schemas/Problem");
      }
    });
  }

  @Test
  void runtimeOpenApiIncludesTheImplementedAssetRoutes() {
    Map<String, Object> runtimePaths = runtimeAssetPaths();
    Map<String, Object> documentedPaths = documentedAssetPaths();
    assertThat(runtimePaths.keySet()).containsExactlyInAnyOrderElementsOf(documentedPaths.keySet());
    documentedPaths.forEach((path, value) -> {
      Map<String, Object> documentedPath = asMap(value);
      Map<String, Object> runtimePath = asMap(runtimePaths.get(path));
      Set<String> documentedMethods = httpMethods(documentedPath);
      assertThat(httpMethods(runtimePath))
          .as("runtime operations for %s", path)
          .containsExactlyInAnyOrderElementsOf(documentedMethods);
    });
  }

  @Test
  void runtimeAssetParametersMatchTheCheckedInContract() {
    Map<String, Object> documentedPaths = documentedAssetPaths();
    Map<String, Object> runtimePaths = runtimeAssetPaths();

    documentedPaths.forEach((path, value) -> {
      Map<String, Object> documentedPath = asMap(value);
      Map<String, Object> runtimePath = asMap(runtimePaths.get(path));
      httpMethods(documentedPath)
          .forEach(method -> {
            Map<String, Object> documentedOperation = asMap(documentedPath.get(method));
            Map<String, Object> runtimeOperation = asMap(runtimePath.get(method));
            for (String location : List.of("path", "query")) {
              Map<String, Map<String, Object>> expected =
                  parametersIn(documentedPath, documentedOperation, location);
              Map<String, Map<String, Object>> actual =
                  parametersIn(runtimePath, runtimeOperation, location);
              assertThat(actual.keySet())
                  .as("runtime %s parameters for %s %s", location, method, path)
                  .containsExactlyInAnyOrderElementsOf(expected.keySet());
              expected.forEach((name, parameter) -> {
                Map<String, Object> runtimeParameter = actual.get(name);
                assertThat(Boolean.TRUE.equals(runtimeParameter.get("required")))
                    .as("required flag for %s on %s", name, path)
                    .isEqualTo(Boolean.TRUE.equals(parameter.get("required")));
                Map<String, Object> expectedSchema = asMap(parameter.get("schema"));
                Map<String, Object> runtimeSchema = asMap(runtimeParameter.get("schema"));
                for (String property :
                    List.of("type", "format", "minimum", "maximum", "default", "maxLength")) {
                  if (expectedSchema.containsKey(property)) {
                    assertThat(runtimeSchema.get(property))
                        .as("%s for parameter %s on %s", property, name, path)
                        .isEqualTo(expectedSchema.get(property));
                  }
                }
                if (expectedSchema.containsKey("enum")) {
                  assertThat(stringSet(runtimeSchema.get("enum")))
                      .as("enum for parameter %s on %s", name, path)
                      .containsExactlyInAnyOrderElementsOf(stringSet(expectedSchema.get("enum")));
                }
              });
            }
          });
    });
  }

  @Test
  void runtimeAssetResponsesMatchTheCheckedInContract() {
    Map<String, Object> documentedPaths = documentedAssetPaths();
    Map<String, Object> runtimePaths = runtimeAssetPaths();
    documentedPaths.forEach((path, value) -> {
      Map<String, Object> documentedPath = asMap(value);
      Map<String, Object> runtimePath = asMap(runtimePaths.get(path));
      httpMethods(documentedPath)
          .forEach(method -> {
            Map<String, Object> documentedResponses =
                asMap(asMap(documentedPath.get(method)).get("responses"));
            Map<String, Object> runtimeResponses =
                asMap(asMap(runtimePath.get(method)).get("responses"));
            assertThat(runtimeResponses.keySet())
                .as("runtime responses for %s %s", method, path)
                .containsExactlyInAnyOrderElementsOf(documentedResponses.keySet());
            documentedResponses.forEach((code, response) -> {
              Map<String, Object> expected = resolveResponse(asMap(response), specification);
              Map<String, Object> actual =
                  resolveResponse(asMap(runtimeResponses.get(code)), runtimeSpecification);
              assertThat(objectKeys(actual.get("headers")))
                  .as("response headers for %s %s response %s", method, path, code)
                  .containsExactlyInAnyOrderElementsOf(objectKeys(expected.get("headers")));
              assertThat(asMap(actual.get("content")).keySet())
                  .as("content types for %s %s response %s", method, path, code)
                  .containsExactlyInAnyOrderElementsOf(asMap(expected.get("content")).keySet());
              asMap(expected.get("content"))
                  .forEach((mediaType, expectedContentValue) -> {
                    Map<String, Object> expectedContent = asMap(expectedContentValue);
                    Map<String, Object> actualContent =
                        asMap(asMap(actual.get("content")).get(mediaType));
                    Map<String, Object> expectedSchema =
                        resolveSchema(asMap(expectedContent.get("schema")), specification);
                    Map<String, Object> actualSchema =
                        resolveSchema(asMap(actualContent.get("schema")), runtimeSpecification);
                    assertThat(actualSchema.get("type"))
                        .as("schema type for %s %s response %s", method, path, code)
                        .isEqualTo(expectedSchema.get("type"));
                  });
            });
          });
    });
  }

  private Map<String, Object> documentedAssetPaths() {
    Map<String, Object> paths = new HashMap<>();
    asMap(specification.get("paths"))
        .forEach((path, value) -> {
          if (path.startsWith("/assets")) {
            paths.put(path, value);
          }
        });
    return paths;
  }

  private Map<String, Object> runtimeAssetPaths() {
    Map<String, Object> paths = new HashMap<>();
    asMap(runtimeSpecification.get("paths"))
        .forEach((path, value) -> {
          if (path.startsWith("/api/v1/assets")) {
            paths.put(path.substring("/api/v1".length()), value);
          }
        });
    return paths;
  }

  private static Set<String> httpMethods(Map<String, Object> path) {
    return path.keySet().stream()
        .filter(Set.of("get", "post", "put", "patch", "delete")::contains)
        .collect(Collectors.toSet());
  }

  private static Map<String, Set<String>> implementedOperations() {
    RequestMapping controllerMapping =
        AnnotatedElementUtils.findMergedAnnotation(AssetController.class, RequestMapping.class);
    Map<String, Set<String>> operations = new HashMap<>();
    for (Method method : AssetController.class.getDeclaredMethods()) {
      RequestMapping mapping =
          AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
      if (mapping == null) {
        continue;
      }
      String path = operationPath(controllerMapping, mapping);
      for (RequestMethod httpMethod : mapping.method()) {
        operations
            .computeIfAbsent(path, ignored -> new HashSet<>())
            .add(httpMethod.name().toLowerCase(Locale.ROOT));
      }
    }
    return operations;
  }

  private static Map<String, Set<String>> documentedAssetOperations() {
    Map<String, Set<String>> operations = new HashMap<>();
    asMap(specification.get("paths"))
        .forEach((path, value) -> {
          if (!path.startsWith("/assets")) {
            return;
          }
          Set<String> methods =
              asMap(value).keySet().stream()
                  .filter(Set.of("get", "post", "put", "patch", "delete")::contains)
                  .collect(Collectors.toSet());
          operations.put(path, methods);
        });
    return operations;
  }

  private static String operationPath(RequestMapping controllerMapping, RequestMapping mapping) {
    String basePath = mappingPath(controllerMapping).replaceFirst("^/api/v1", "");
    String methodPath = mappingPath(mapping);
    return methodPath.isEmpty() ? basePath : basePath + methodPath;
  }

  private static String mappingPath(RequestMapping mapping) {
    String[] paths = mapping.path().length == 0 ? mapping.value() : mapping.path();
    return paths.length == 0 ? "" : paths[0];
  }

  private static Map<String, Parameter> requestParameters(Method method) {
    Map<String, Parameter> parameters = new HashMap<>();
    for (Parameter parameter : method.getParameters()) {
      RequestParam requestParam = parameter.getAnnotation(RequestParam.class);
      if (requestParam == null) {
        continue;
      }
      String name = requestParam.name().isEmpty() ? requestParam.value() : requestParam.name();
      if (name.isEmpty()) {
        name = parameter.getName();
      }
      parameters.put(name, parameter);
    }
    return parameters;
  }

  private static Set<String> pathVariables(Method method) {
    Set<String> variables = new HashSet<>();
    for (Parameter parameter : method.getParameters()) {
      PathVariable pathVariable = parameter.getAnnotation(PathVariable.class);
      if (pathVariable == null) {
        continue;
      }
      String name = pathVariable.name().isEmpty() ? pathVariable.value() : pathVariable.name();
      variables.add(name.isEmpty() ? parameter.getName() : name);
    }
    return variables;
  }

  private static Map<String, Map<String, Object>> parametersIn(
      Map<String, Object> pathItem, Map<String, Object> operation, String location) {
    Map<String, Map<String, Object>> parameters = new HashMap<>();
    for (Map<String, Object> source : List.of(pathItem, operation)) {
      Object parameterList = source.get("parameters");
      if (parameterList == null) {
        continue;
      }
      for (Object value : (Iterable<?>) parameterList) {
        Map<String, Object> parameter = asMap(value);
        if (location.equals(parameter.get("in"))) {
          parameters.put(String.valueOf(parameter.get("name")), parameter);
        }
      }
    }
    return parameters;
  }

  private static Set<String> pathParameterNames(String path) {
    Set<String> names = new HashSet<>();
    Matcher matcher = PATH_PARAMETER.matcher(path);
    while (matcher.find()) {
      names.add(matcher.group(1));
    }
    return names;
  }

  private static Map<String, Object> resolveResponse(Map<String, Object> response) {
    return resolveResponse(response, specification);
  }

  private static Map<String, Object> resolveResponse(
      Map<String, Object> response, Map<String, Object> document) {
    Object reference = response.get("$ref");
    if (reference == null || !String.valueOf(reference).startsWith("#/components/responses/")) {
      return response;
    }
    String componentName = String.valueOf(reference).substring("#/components/responses/".length());
    Map<String, Object> components = asMap(document.get("components"));
    return asMap(asMap(components.get("responses")).get(componentName));
  }

  private static Map<String, Object> resolveSchema(
      Map<String, Object> schema, Map<String, Object> document) {
    Object reference = schema.get("$ref");
    if (reference == null || !String.valueOf(reference).startsWith("#/components/schemas/")) {
      return schema;
    }
    String componentName = String.valueOf(reference).substring("#/components/schemas/".length());
    Map<String, Object> components = asMap(document.get("components"));
    return asMap(asMap(components.get("schemas")).get(componentName));
  }

  private static Set<String> enumNames(Enum<?>[] values) {
    return Arrays.stream(values).map(Enum::name).collect(Collectors.toSet());
  }

  private static Set<String> objectKeys(Object value) {
    return value == null ? Set.of() : asMap(value).keySet();
  }

  private static Set<String> stringSet(Object values) {
    Set<String> result = new HashSet<>();
    for (Object value : (Iterable<?>) values) {
      result.add(String.valueOf(value));
    }
    return result;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asMap(Object value) {
    if (!(value instanceof Map<?, ?>)) {
      throw new AssertionError("Expected a mapping but got " + value);
    }
    return (Map<String, Object>) value;
  }
}
