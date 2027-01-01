package io.sentinel.soc.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(packages = "io.sentinel.soc", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundaryTest {

  @ArchTest
  static final ArchRule application_code_must_use_ports_instead_of_infrastructure =
      noClasses()
          .that()
          .resideInAnyPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..infrastructure..");

  @ArchTest
  static final ArchRule domain_code_must_not_depend_on_framework_or_storage =
      noClasses()
          .that()
          .resideInAnyPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "org.hibernate..",
              "org.postgresql..",
              "jakarta.persistence..",
              "jakarta.servlet..",
              "java.sql..",
              "javax.sql..");

  @ArchTest
  static final ArchRule modules_must_not_depend_on_another_modules_adapters =
      noClasses()
          .that()
          .resideInAnyPackage(
              "io.sentinel.soc.asset..", "io.sentinel.soc.audit..", "io.sentinel.soc.identity..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "io.sentinel.soc.asset.infrastructure..",
              "io.sentinel.soc.audit.infrastructure..",
              "io.sentinel.soc.identity.infrastructure..");

  @ArchTest
  static final ArchRule audit_must_not_depend_on_asset_or_identity_modules =
      noClasses()
          .that()
          .resideInAnyPackage("io.sentinel.soc.audit..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("io.sentinel.soc.asset..", "io.sentinel.soc.identity..");

  @ArchTest
  static final ArchRule identity_must_not_depend_on_asset_or_audit_modules =
      noClasses()
          .that()
          .resideInAnyPackage("io.sentinel.soc.identity..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("io.sentinel.soc.asset..", "io.sentinel.soc.audit..");

  @ArchTest
  static final ArchRule shared_infrastructure_must_not_depend_on_module_internals =
      noClasses()
          .that()
          .resideInAnyPackage("io.sentinel.soc.shared..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "io.sentinel.soc.asset..",
              "io.sentinel.soc.audit.infrastructure..",
              "io.sentinel.soc.identity.infrastructure..");

  @ArchTest
  static final ArchRule rest_controllers_must_not_access_persistence_adapters =
      noClasses()
          .that()
          .areAnnotatedWith(RestController.class)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..infrastructure..");

  @ArchTest
  static final ArchRule rest_controllers_must_not_own_transactions =
      noMethods()
          .that()
          .areDeclaredInClassesThat()
          .areAnnotatedWith(RestController.class)
          .should()
          .beAnnotatedWith(Transactional.class);

  @ArchTest
  static final ArchRule repositories_must_remain_in_adapters =
      noClasses()
          .that()
          .resideOutsideOfPackage("..infrastructure..")
          .should()
          .beAnnotatedWith(Repository.class);

  @ArchTest
  static final ArchRule modules_must_not_form_cycles =
      slices().matching("io.sentinel.soc.(*)..").should().beFreeOfCycles();
}
