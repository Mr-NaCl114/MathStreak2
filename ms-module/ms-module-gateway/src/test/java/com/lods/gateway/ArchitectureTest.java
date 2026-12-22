package com.lods.gateway;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.Test;
import org.mapstruct.Mapper;

import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureTest {

    private final JavaClasses classes = new ClassFileImporter()
            .importPackages("com.lods.gateway");

    @Test
    void interfacesOnlyDependOnApplicationAndSharedTypes() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.lods.gateway.interfaces..")
                .and().haveSimpleNameNotEndingWith("Test")
                .and().haveSimpleNameNotEndingWith("Tests")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.lods.gateway.domain..",
                        "com.lods.gateway.infrastructure..");
        rule.check(classes);
    }

    @Test
    void applicationDoesNotDependOnInterfacesOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.lods.gateway.application..")
                .and().haveSimpleNameNotEndingWith("Test")
                .and().haveSimpleNameNotEndingWith("Tests")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.lods.gateway.interfaces..",
                        "com.lods.gateway.infrastructure..");
        rule.check(classes);
    }

    @Test
    void domainDoesNotDependOnOuterLayers() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.lods.gateway.domain..")
                .and().haveSimpleNameNotEndingWith("Test")
                .and().haveSimpleNameNotEndingWith("Tests")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.lods.gateway.application..",
                        "com.lods.gateway.interfaces..",
                        "com.lods.gateway.infrastructure..");
        rule.check(classes);
    }

    @Test
    void infrastructureDoesNotDependOnInterfacesOrDomain() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.lods.gateway.infrastructure..")
                .and().haveSimpleNameNotEndingWith("Test")
                .and().haveSimpleNameNotEndingWith("Tests")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.lods.gateway.interfaces..",
                        "com.lods.gateway.domain..");
        rule.check(classes);
    }

    @Test
    void serviceMethodsUseTheirOwnLayerValuesForCompositeInputs() {
        assertValueObjectBoundary(
                "com.lods.gateway.application.service..",
                "com.lods.gateway.application.");
        assertValueObjectBoundary(
                "com.lods.gateway.domain..",
                "com.lods.gateway.domain.");
        assertValueObjectBoundary(
                "com.lods.gateway.infrastructure..",
                "com.lods.gateway.infrastructure.");
        assertValueObjectBoundary(
                "com.lods.gateway.interfaces..",
                "com.lods.gateway.interfaces.");
    }

    @Test
    void mapStructAssemblersLiveAtCrossLayerBoundaries() {
        List<String> assemblerPackages = classes.stream()
                .filter(javaClass -> javaClass.isAnnotatedWith(Mapper.class))
                .map(JavaClass::getPackageName)
                .toList();

        assertThat(assemblerPackages)
                .contains(
                        "com.lods.gateway.interfaces.assembler",
                        "com.lods.gateway.application.assembler",
                        "com.lods.gateway.domain.assembler",
                        "com.lods.gateway.infrastructure.assembler");
    }

    private void assertValueObjectBoundary(String layerPackage, String valueObjectPackage) {
        ArchCondition<JavaMethod> condition = new ArchCondition<>(
                "use a value object from " + valueObjectPackage + " for composite inputs") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                var parameters = method.getRawParameterTypes();
                if (parameters.size() <= 1 || parameters.stream()
                        .anyMatch(parameter -> parameter.getPackageName()
                                .startsWith(valueObjectPackage))) {
                    return;
                }
                events.add(SimpleConditionEvent.violated(
                        method,
                        method.getFullName() + " has multiple parameters outside "
                                + valueObjectPackage));
            }
        };

        ArchRule rule = methods()
                .that().arePublic()
                .and().areDeclaredInClassesThat().resideInAPackage(layerPackage)
                .and().areDeclaredInClassesThat().haveSimpleNameNotEndingWith("Test")
                .and().areDeclaredInClassesThat().haveSimpleNameNotEndingWith("Tests")
                .and().haveNameNotMatching("filter")
                .and().haveNameNotMatching("authenticationIntrospector")
                .and().haveNameNotMatching("authWebClientBuilder")
                .should(condition);
        rule.allowEmptyShould(true).check(classes);
    }
}
