package io.sentinel.soc.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

  private static final String MDC_KEY = "requestId";

  private final RequestIdFilter filter = new RequestIdFilter();

  @Test
  void preservesAValidRequestIdAndReturnsItInTheResponse() throws Exception {
    String requestId = "cc8358d4-3f48-46a2-bce0-a8a3cf607a6a";
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/info");
    request.addHeader(RequestIdFilter.HEADER_NAME, requestId);
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {});

    assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).isEqualTo(requestId);
    assertThat(request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME)).isEqualTo(requestId);
  }

  @Test
  void normalizesAnUppercaseValidRequestIdToLowercase() throws Exception {
    String requestId = "CC8358D4-3F48-46A2-BCE0-A8A3CF607A6A";
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/info");
    request.addHeader(RequestIdFilter.HEADER_NAME, requestId);
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {});

    assertThat(response.getHeader(RequestIdFilter.HEADER_NAME))
        .isEqualTo(requestId.toLowerCase(java.util.Locale.ROOT));
    assertThat(request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME))
        .isEqualTo(response.getHeader(RequestIdFilter.HEADER_NAME));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(
      strings = {
        "",
        "client-input-with-sensitive-data",
        "00000000-0000-0000-0000-000000000000",
        "bad-id\r\nX-Injected: untrusted"
      })
  void replacesMissingOrInvalidRequestIdsWithFreshUuid(String suppliedId) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/info");
    if (suppliedId != null) {
      request.addHeader(RequestIdFilter.HEADER_NAME, suppliedId);
    }
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(
        request,
        response,
        (servletRequest, servletResponse) -> {
          assertThat(MDC.get(MDC_KEY)).isEqualTo(response.getHeader(RequestIdFilter.HEADER_NAME));
        });

    String generatedId = response.getHeader(RequestIdFilter.HEADER_NAME);
    assertThat(UUID.fromString(generatedId).toString()).isEqualTo(generatedId);
    assertThat(generatedId)
        .matches("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$");
    assertThat(request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME)).isEqualTo(generatedId);
    assertThat(generatedId).isNotEqualTo(suppliedId);
    assertThat(MDC.get(MDC_KEY)).isNull();
  }

  @Test
  void keepsConcurrentRequestIdsIsolatedInMdcAndResponseMetadata() throws Exception {
    String firstId = "cc8358d4-3f48-46a2-bce0-a8a3cf607a6a";
    String secondId = "4ec77433-12ab-4b71-9a9d-bb7a0dd9af60";
    CountDownLatch enteredFilterChains = new CountDownLatch(2);
    CountDownLatch releaseFilterChains = new CountDownLatch(1);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    try {
      Future<RequestObservation> first =
          executor.submit(() -> observeRequest(firstId, enteredFilterChains, releaseFilterChains));
      Future<RequestObservation> second =
          executor.submit(() -> observeRequest(secondId, enteredFilterChains, releaseFilterChains));

      assertThat(enteredFilterChains.await(5, TimeUnit.SECONDS)).isTrue();
      releaseFilterChains.countDown();

      RequestObservation firstObservation = first.get(5, TimeUnit.SECONDS);
      RequestObservation secondObservation = second.get(5, TimeUnit.SECONDS);

      assertThat(firstObservation)
          .isEqualTo(new RequestObservation(firstId, firstId, firstId, firstId, null));
      assertThat(secondObservation)
          .isEqualTo(new RequestObservation(secondId, secondId, secondId, secondId, null));
    } finally {
      releaseFilterChains.countDown();
      executor.shutdownNow();
    }
  }

  private RequestObservation observeRequest(
      String requestId, CountDownLatch enteredFilterChains, CountDownLatch releaseFilterChains)
      throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/info");
    request.addHeader(RequestIdFilter.HEADER_NAME, requestId);
    MockHttpServletResponse response = new MockHttpServletResponse();
    List<String> mdcRequestIds = new java.util.ArrayList<>();

    filter.doFilter(
        request,
        response,
        (servletRequest, servletResponse) -> {
          mdcRequestIds.add(MDC.get(MDC_KEY));
          enteredFilterChains.countDown();
          try {
            if (!releaseFilterChains.await(5, TimeUnit.SECONDS)) {
              throw new IllegalStateException("Timed out waiting for concurrent request release.");
            }
          } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new jakarta.servlet.ServletException(exception);
          }
          mdcRequestIds.add(MDC.get(MDC_KEY));
        });

    return new RequestObservation(
        mdcRequestIds.get(0),
        mdcRequestIds.get(1),
        (String) request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME),
        response.getHeader(RequestIdFilter.HEADER_NAME),
        MDC.get(MDC_KEY));
  }

  private record RequestObservation(
      String initialMdcId,
      String finalMdcId,
      String requestAttributeId,
      String responseHeaderId,
      String mdcAfterRequest) {}
}
