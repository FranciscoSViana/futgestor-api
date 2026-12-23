package com.futgestorapi.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses; // NOVO

/**
 * Garante que cada tipo de classe mora na pasta certa. Classe fora do lugar quebra o build.
 */
@AnalyzeClasses(packages = "com.futgestorapi", importOptions = ImportOption.DoNotIncludeTests.class)
class PackageConventionsTest {

    // ---- exceções -------------------------------------------------------------------------

    @ArchTest
    static final ArchRule exceptionsLiveInDomainExceptionPackages = classes()
            .that().haveSimpleNameEndingWith("Exception")
            .should().resideInAPackage("..domain.exception..");

    @ArchTest
    static final ArchRule domainExceptionPackagesHoldOnlyExceptions = classes()
            .that().resideInAPackage("..domain.exception..")
            .should().haveSimpleNameEndingWith("Exception");

    @ArchTest
    static final ArchRule exceptionHandlersLiveInWebExceptionPackage = classes()
            .that().haveSimpleNameEndingWith("ExceptionHandler")
            .should().resideInAPackage("..adapter.in.web.exception..");

    @ArchTest
    static final ArchRule webExceptionPackageHoldsOnlyHandlers = classes()
            .that().resideInAPackage("..adapter.in.web.exception..")
            .should().haveSimpleNameEndingWith("ExceptionHandler");

    // ---- DTOs, controllers e mappers ------------------------------------------------------

    @ArchTest
    static final ArchRule requestsLiveInDtoRequest = classes()
            .that().haveSimpleNameEndingWith("Request")
            .should().resideInAPackage("..adapter.in.web.dto.request..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule dtoRequestHoldsOnlyRequests = classes()
            .that().resideInAPackage("..adapter.in.web.dto.request..")
            .should().haveSimpleNameEndingWith("Request")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule responsesLiveInDtoResponse = classes()
            .that().haveSimpleNameEndingWith("Response")
            .should().resideInAPackage("..adapter.in.web.dto.response..");

    @ArchTest
    static final ArchRule dtoResponseHoldsOnlyResponses = classes()
            .that().resideInAPackage("..adapter.in.web.dto.response..")
            .should().haveSimpleNameEndingWith("Response");

    @ArchTest
    static final ArchRule controllersLiveInControllerPackage = classes()
            .that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..adapter.in.web.controller..")
            .andShould().haveSimpleNameEndingWith("Controller");

    @ArchTest
    static final ArchRule mappersLiveInMapperPackages = classes()
            .that().haveSimpleNameEndingWith("Mapper")
            .should().resideInAnyPackage("..adapter.in.web.mapper..", "..adapter.out.persistence.mapper..");

    // ---- persistência ---------------------------------------------------------------------

    @ArchTest
    static final ArchRule entitiesLiveInEntityPackage = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("..adapter.out.persistence.entity..")
            .andShould().haveSimpleNameEndingWith("JpaEntity");

    @ArchTest
    static final ArchRule repositoriesLiveInRepositoryPackage = classes()
            .that().areAssignableTo(Repository.class)
            .should().resideInAPackage("..adapter.out.persistence.repository..")
            .andShould().haveSimpleNameEndingWith("JpaRepository");

    @ArchTest
    static final ArchRule persistenceAdaptersLiveAtPersistenceRoot = classes()
            .that().haveSimpleNameEndingWith("PersistenceAdapter")
            .should().resideInAPackage("..adapter.out.persistence");

    @ArchTest
    static final ArchRule entitiesRepositoriesAndMappersAreOnlyUsedInsidePersistence = classes()
            .that().resideInAnyPackage("..persistence.entity..", "..persistence.repository..", "..persistence.mapper..")
            .should().onlyBeAccessed().byClassesThat().resideInAPackage("..adapter.out.persistence..");

    // ---- aplicação ------------------------------------------------------------------------

    @ArchTest
    static final ArchRule useCasesAreInterfacesInPortIn = classes()
            .that().haveSimpleNameEndingWith("UseCase")
            .should().resideInAPackage("..application.port.in..")
            .andShould().beInterfaces();

    @ArchTest
    static final ArchRule portInHoldsOnlyUseCases = classes()
            .that().resideInAPackage("..application.port.in..")
            .should().haveSimpleNameEndingWith("UseCase");

    @ArchTest
    static final ArchRule portsAreInterfacesInPortOut = classes()
            .that().haveSimpleNameEndingWith("Port")
            .should().resideInAPackage("..application.port.out..")
            .andShould().beInterfaces();

    @ArchTest
    static final ArchRule portOutHoldsOnlyPorts = classes()
            .that().resideInAPackage("..application.port.out..")
            .should().haveSimpleNameEndingWith("Port");

    @ArchTest
    static final ArchRule servicesLiveInServicePackage = classes()
            .that().areAnnotatedWith(Service.class)
            .should().resideInAPackage("..application.service..")
            .andShould().haveSimpleNameEndingWith("Service");

    @ArchTest
    static final ArchRule servicePackageHoldsOnlyServices = classes()
            .that().resideInAPackage("..application.service..")
            .should().haveSimpleNameEndingWith("Service");

    @ArchTest
    static final ArchRule configurationsLiveInConfigPackages = classes()
            .that().areAnnotatedWith(Configuration.class)
            .should().resideInAPackage("..config..");

    @ArchTest
    static final ArchRule commandsLiveInCommandPackage = classes()
            .that().haveSimpleNameEndingWith("Command")
            .should().resideInAPackage("..application.command..");

    @ArchTest
    static final ArchRule commandPackageHoldsOnlyCommands = classes()
            .that().resideInAPackage("..application.command..")
            .should().haveSimpleNameEndingWith("Command");

    @ArchTest
    static final ArchRule resultsLiveInResultPackage = classes()
            .that().haveSimpleNameEndingWith("Result")
            .should().resideInAPackage("..application.result..");

    @ArchTest
    static final ArchRule resultPackageHoldsOnlyResults = classes()
            .that().resideInAPackage("..application.result..")
            .should().haveSimpleNameEndingWith("Result");

    @ArchTest
    static final ArchRule adaptersLiveInOutboundAdapterPackages = classes()
            .that().haveSimpleNameEndingWith("Adapter")
            .should().resideInAnyPackage(
                    "..adapter.out.persistence", "..adapter.out.security", "..adapter.out.report", "..adapter.out.notification"); // NOVO

    @ArchTest
    static final ArchRule filtersLiveInTheWebFilterPackage = classes()
            .that().haveSimpleNameEndingWith("Filter")
            .should().resideInAnyPackage("..adapter.in.web.filter");

    // ---- biblioteca de PDF ----------------------------------------------------------------

    /**
     * O OpenPDF fica isolado no adaptador de relatório: o resto do sistema não conhece a biblioteca,
     * o que permite trocá-la sem mexer em casos de uso.
     */
    @ArchTest // NOVO
    static final ArchRule pdfLibraryIsOnlyUsedInTheReportAdapter = noClasses() // NOVO
            .that().resideOutsideOfPackage("..adapter.out.report..") // NOVO
            .should().dependOnClassesThat().resideInAPackage("org.openpdf.."); // NOVO

    // ---- nenhuma classe desgarrada --------------------------------------------------------

    /**
     * Lista fechada de pastas permitidas. Para criar uma pasta nova, ela entra aqui de propósito,
     * numa decisão consciente, e não por acidente.
     */
    @ArchTest
    static final ArchRule noStrayClasses = classes()
            .should().resideInAnyPackage(
                    "com.futgestorapi",
                    "..config",
                    "..tenant",
                    "..domain.model",
                    "..domain.exception",
                    "..application.port.in",
                    "..application.port.out",
                    "..application.service",
                    "..adapter.in.web.controller",
                    "..adapter.in.web.dto.request",
                    "..adapter.in.web.dto.response",
                    "..adapter.in.web.mapper",
                    "..adapter.in.web.exception",
                    "..adapter.out.persistence",
                    "..adapter.out.persistence.entity",
                    "..adapter.out.persistence.repository",
                    "..adapter.out.persistence.mapper",
                    "..application.command",
                    "..application.result",
                    "..adapter.out.security",
                    "..adapter.out.report", // NOVO
                    "..adapter.out.notification", // NOVO
                    "..adapter.in.web.filter");
}
