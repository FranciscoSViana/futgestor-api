package com.futgestorapi.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.base.DescribedPredicate.not; // NOVO
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage; // NOVO
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage; // NOVO
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.futgestorapi", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainDoesNotKnowFrameworksOrOuterLayers = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "..application..", "..adapter..");

    @ArchTest
    static final ArchRule applicationDoesNotKnowAdapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..");

    @ArchTest
    static final ArchRule inboundAdaptersDoNotTouchOutboundAdapters = noClasses()
            .that().resideInAPackage("..adapter.in..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.out..");

    @ArchTest
    static final ArchRule outboundAdaptersDoNotTouchInboundAdapters = noClasses()
            .that().resideInAPackage("..adapter.out..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.in..");

    @ArchTest
    static final ArchRule groupModuleDoesNotDependOnIdentity = noClasses()
            .that().resideInAPackage("com.futgestorapi.group..")
            .should().dependOnClassesThat().resideInAPackage("com.futgestorapi.identity..");

    @ArchTest
    static final ArchRule identityModuleDoesNotDependOnGroup = noClasses()
            .that().resideInAPackage("com.futgestorapi.identity..")
            .should().dependOnClassesThat().resideInAPackage("com.futgestorapi.group..");

    @ArchTest
    static final ArchRule billingDoesNotDependOnEvent = noClasses()
            .that().resideInAPackage("com.futgestorapi.billing..")
            .should().dependOnClassesThat().resideInAPackage("com.futgestorapi.event..");

    @ArchTest
    static final ArchRule eventDoesNotReachIntoOtherModules = noClasses()
            .that().resideInAPackage("com.futgestorapi.event..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.futgestorapi.member..", "com.futgestorapi.identity..", "com.futgestorapi.group..",
                    "com.futgestorapi.venue..", "com.futgestorapi.plan..");

    @ArchTest // NOVO
    static final ArchRule eventUsesBillingOnlyThroughItsPublicPorts = noClasses() // NOVO
            .that().resideInAPackage("com.futgestorapi.event..") // NOVO
            .should().dependOnClassesThat(resideInAPackage("com.futgestorapi.billing..") // NOVO
                    .and(not(resideInAnyPackage( // NOVO
                            "..billing.application.port.in..", "..billing.application.command..", // NOVO
                            "..billing.application.result.."))));  // NOVO
}
