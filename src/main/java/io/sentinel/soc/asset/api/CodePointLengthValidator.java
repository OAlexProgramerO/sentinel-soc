package io.sentinel.soc.asset.api;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public final class CodePointLengthValidator
    implements ConstraintValidator<CodePointLength, CharSequence> {

  private int max;

  @Override
  public void initialize(CodePointLength constraint) {
    max = constraint.max();
  }

  @Override
  public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
    return value == null || Character.codePointCount(value, 0, value.length()) <= max;
  }
}
