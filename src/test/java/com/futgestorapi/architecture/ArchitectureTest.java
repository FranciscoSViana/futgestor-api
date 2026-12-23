package com.futgestorapi.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Fronteiras entre módulos de negócio (billing e event). As regras de camadas e a independência
 * group x identity ficam em {@link LayerRulesTest}. // NOVO: as regras duplicadas foram removidas daqui
 */
@AnalyzeClasses(packages = "com.futgestorapi", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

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

    @ArchTest
    static final ArchRule eventUsesBillingOnlyThroughItsPublicPorts = noClasses()
            .that().resideInAPackage("com.futgestorapi.event..")
            .should().dependOnClassesThat(resideInAPackage("com.futgestorapi.billing..")
                    .and(not(resideInAnyPackage(
                            "..billing.application.port.in..", "..billing.application.command..",
                            "..billing.application.result.."))));
}