package io.github.trysac.hex_inventory_mcp.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Layer rules of the hexagonal architecture, mirroring the rule set of
 * u1327-archunit-hexagonal-ddd-rules: the domain is framework-free, all dependencies point inward,
 * ports are interfaces, and adapters are never called by the domain or the application.
 */
@AnalyzeClasses(
    packages = "io.github.trysac.hex_inventory_mcp",
    importOptions = HexagonalArchitectureTest.MainClassesOnly.class)
final class HexagonalArchitectureTest {

  /**
   * Imports only the compiled main classes. The build writes them to a {@code classes} directory
   * and the tests to a {@code test-classes} directory, so the compiled tests (which live in the
   * same packages and legitimately use JUnit, jqwik and the SDK) are excluded from the analysis.
   */
  static final class MainClassesOnly implements ImportOption {

    @Override
    public boolean includes(Location location) {
      return location.contains("/classes/") && !location.contains("/test-classes/");
    }
  }

  @ArchTest
  static final ArchRule domainOnlyDependsOnItselfAndTheJdk =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideOutsideOfPackages("java..", "io.github.trysac.hex_inventory_mcp.domain..");

  @ArchTest
  static final ArchRule applicationOnlyDependsOnDomainAndItself =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideOutsideOfPackages(
              "java..",
              "io.github.trysac.hex_inventory_mcp.domain..",
              "io.github.trysac.hex_inventory_mcp.application..");

  @ArchTest
  static final ArchRule adaptersAndBootstrapAreNeverCalledInward =
      noClasses()
          .that()
          .resideInAnyPackage("..domain..", "..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..adapters..", "..bootstrap..");

  @ArchTest
  static final ArchRule portsAreInterfaces =
      classes().that().resideInAPackage("..application..port..").should().beInterfaces();

  @ArchTest
  static final ArchRule onlyAdaptersAndBootstrapTouchTheMcpSdk =
      noClasses()
          .that()
          .resideOutsideOfPackages("..adapters..", "..bootstrap..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("io.modelcontextprotocol..");
}
