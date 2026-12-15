package io.sentinel.soc.asset.api;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class CodePointLengthValidatorTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void acceptsTheMaximumUnicodeCodePointCount() {
    assertThat(validator.validate(new BoundedText("😀😀"))).isEmpty();
  }

  @Test
  void rejectsValuesAboveTheMaximumUnicodeCodePointCount() {
    assertThat(validator.validate(new BoundedText("😀😀😀"))).hasSize(1);
  }

  @Test
  void leavesNullHandlingToOtherConstraints() {
    assertThat(validator.validate(new BoundedText(null))).isEmpty();
  }

  private record BoundedText(@CodePointLength(max = 2) String value) {}
}
