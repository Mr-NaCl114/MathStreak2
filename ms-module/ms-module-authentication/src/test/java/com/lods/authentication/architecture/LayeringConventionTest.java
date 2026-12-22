package com.lods.authentication.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Authentication 分层边界的自动化约束。
 */
@AnalyzeClasses(packages = "com.lods.authentication", importOptions = ImportOption.DoNotIncludeTests.class)
class LayeringConventionTest {

    @ArchTest
    static final ArchRule application_does_not_depend_on_interface_or_specific_infrastructure =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..interfaces..", "..infrastructure..");

    @ArchTest
    static final ArchRule domain_does_not_depend_on_application_or_interface =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..application..", "..interfaces..");

    @ArchTest
    static final ArchRule interface_does_not_depend_on_infrastructure =
            noClasses().that().resideInAPackage("..interfaces..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure..");

    @ArchTest
    static final ArchRule domain_has_no_persistence_framework_types =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("com.baomidou..", "org.apache.ibatis..");

    @ArchTest
    static final ArchRule mybatis_mappers_only_read_write_rows =
            classes().that().resideInAPackage("..infrastructure.repo.mapper..")
                    .should(new ArchCondition<>("depend only on infrastructure rows and shared enums") {
                        @Override
                        public void check(JavaClass mapper, ConditionEvents events) {
                            mapper.getDirectDependenciesFromSelf().stream()
                                    .map(dependency -> dependency.getTargetClass())
                                    .filter(target -> target.getPackageName().startsWith(
                                            "com.lods.authentication.domain.model."))
                                    .filter(target -> !target.isEnum())
                                    .forEach(target -> events.add(SimpleConditionEvent.violated(
                                            mapper, mapper.getName() + " depends on " + target.getName())));
                        }
                    });
}
