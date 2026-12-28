package com.mlconf;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Fails the build when code crosses a border. */
@AnalyzeClasses(packages = "com.mlconf", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule theCoreKnowsNoFramework = noClasses().that().resideInAPackage("..core..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "org.hibernate..", "com.mlconf.adapters..");

    @ArchTest
    static final ArchRule theDomainKnowsNoUseCase = noClasses().that().resideInAPackage("..core.domain..")
            .should().dependOnClassesThat().resideInAPackage("..core.application..");

    @ArchTest
    static final ArchRule theWebNeverTouchesTheDatabase = noClasses().that().resideInAPackage("..adapters.in..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapters.out..", "jakarta.persistence..");
}
