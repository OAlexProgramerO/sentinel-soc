package io.sentinel.soc.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.sentinel.soc.identity.application.ExternalSubject;
import java.net.URI;
import org.junit.jupiter.api.Test;

class ExternalSubjectTest {

  @Test
  void acceptsIssuerQualifiedSubjectAndRedactsSubjectFromStringForm() {
    ExternalSubject subject =
        new ExternalSubject(URI.create("https://identity.example.test"), "user-42");

    assertThat(subject.issuer()).isEqualTo(URI.create("https://identity.example.test"));
    assertThat(subject.subject()).isEqualTo("user-42");
    assertThat(subject.toString()).contains("subject=[redacted]").doesNotContain("user-42");
  }

  @Test
  void rejectsIssuerUrisThatCanContainCredentialsOrParameters() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ExternalSubject(URI.create("https://user:pass@example.test"), "sub"));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ExternalSubject(URI.create("https://example.test?token=x"), "sub"));
  }

  @Test
  void rejectsMissingOversizedOrControlCharacterSubjects() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ExternalSubject(URI.create("https://example.test"), " "));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ExternalSubject(URI.create("https://example.test"), "a\nsubject"));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ExternalSubject(URI.create("https://example.test"), "x".repeat(256)));
  }
}
