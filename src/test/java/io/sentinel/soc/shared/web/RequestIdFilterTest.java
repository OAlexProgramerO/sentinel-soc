package io.sentinel.soc.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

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
  void replacesAnInvalidRequestIdWithANewUuid() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/info");
    request.addHeader(RequestIdFilter.HEADER_NAME, "client-input-with-sensitive-data");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {});

    assertThat(UUID.fromString(response.getHeader(RequestIdFilter.HEADER_NAME))).isNotNull();
    assertThat(response.getHeader(RequestIdFilter.HEADER_NAME))
        .isNotEqualTo("client-input-with-sensitive-data");
  }
}
