package com.atlassian.maven.plugin.clover.internal.instrumentation;

import org.openclover.core.cfg.instr.MethodContextDef;
import org.openclover.core.cfg.instr.java.JavaInstrumentationConfig;
import org.openclover.core.cmdline.CloverInstrArgProcessors;
import com.atlassian.maven.plugin.clover.MethodWithMetricsContext;
import com.atlassian.maven.plugin.clover.TestClass;
import com.atlassian.maven.plugin.clover.TestMethod;
import com.atlassian.maven.plugin.clover.TestSources;
import org.junit.Test;
import org.openclover.core.util.Lists;
import org.openclover.core.util.Sets;

import java.util.List;
import java.util.Set;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertTrue;

public class AbstractInstrumenterTest {

    private static final String ABC = "abc";
    private static final String GETTER = "getter";
    private static final String GETTER_REGEXP = "public .* get\\(\\)";
    private static final String MMC_FLAG = "-mmc";
    private static final String TEST_SRC_DIR = "src/test/java";
    private static final String TSC_FLAG = "-tsc";
    private static final String TSM_FLAG = "-tsm";

    @Test
    public void testAddMethodWithMetricsContexts() {
        // test that MOJO's configuration is converted to proper arg line for CloverInstr
        final List<String> parameters = Lists.newArrayList(ABC);
        final Set<MethodWithMetricsContext> contexts = Sets.newHashSet(
                new MethodWithMetricsContext(GETTER, GETTER_REGEXP, 1, 2, 3, 4),
                new MethodWithMetricsContext("setter", "public void set\\(.*\\)", 4, 5, 6, 7)
        );
        AbstractInstrumenter.addMethodWithMetricsContexts(parameters, contexts);

        assertThat(parameters, hasItems(
                ABC,
                MMC_FLAG,
                GETTER + ";" + GETTER_REGEXP + ";2;1;4;3",
                MMC_FLAG,
                "setter;public void set\\(.*\\);5;4;7;6"));

        // double-check that it can be parsed by CloverInstr's argument parser
        String[] parametersArray = parameters.toArray(new String[0]);
        assertTrue(CloverInstrArgProcessors.MethodWithMetricsContext.matches(parametersArray, 1));

        JavaInstrumentationConfig config = new JavaInstrumentationConfig();
        CloverInstrArgProcessors.MethodWithMetricsContext.process(parametersArray, 1, config);
        assertThat(config.getMethodContexts().get(0), equalTo(
                new MethodContextDef(GETTER, GETTER_REGEXP, 2, 1, 4, 3)
        ));
    }

    @Test
    public void testAddTestSources() {
        // test that MOJO's configuration is converted to proper arg line for CloverInstr
        final List<String> parameters = Lists.newArrayList(ABC);

        final TestSources testSources = new TestSources();
        testSources.getIncludes().add("**/include/*One.java");
        testSources.getIncludes().add("**/include/two/**.java");
        testSources.getExcludes().add("**/include/exclude/**.java");
        testSources.getExcludes().add("**/deprecated/**.java");

        final TestMethod method11 = new TestMethod();
        method11.setName("test.*");
        method11.setReturnType("void");

        final TestMethod method12 = new TestMethod();
        method12.setAnnotation("Test");

        final TestClass testClass1 = new TestClass();
        testClass1.setPackage("com.acme.*");
        testClass1.setSuper("SuperClass");
        testClass1.setAnnotation("TestSuite");
        testClass1.setTestMethods(Lists.newArrayList(method11, method12));
        testSources.getTestClasses().add(testClass1);

        final TestMethod method21 = new TestMethod();
        method21.setTag("test");

        final TestClass testClass2 = new TestClass();
        testClass2.setName(".*IT");
        testClass2.setTag("test");
        testClass2.setTestMethods(Lists.newArrayList(method21));
        testSources.getTestClasses().add(testClass2);

        // convert Maven's mojo argument to list of command line options
        AbstractInstrumenter.addTestSources(parameters, testSources, TEST_SRC_DIR);

        // check that we have args as expected
        assertThat(parameters, hasItems(
                ABC,
                "-tsr",
                TEST_SRC_DIR,
                "-tsi",
                "**/include/*One.java,**/include/two/**.java",
                "-tse",
                "**/include/exclude/**.java,**/deprecated/**.java",
                TSC_FLAG,
                ";com.acme.*;TestSuite;SuperClass;",
                TSM_FLAG,
                "test.*;;void;",
                TSM_FLAG,
                ";Test;;",
                TSC_FLAG,
                ".*IT;;;;test",
                TSM_FLAG,
                ";;;test"
        ));

        // double-check that it can be parsed by CloverInstr's argument parser
        // - argument prefix is recognized
        final String[] parametersArray = parameters.toArray(new String[0]);
        assertTrue(CloverInstrArgProcessors.TestSourceRoot.matches(parametersArray, 1));
        assertTrue(CloverInstrArgProcessors.TestSourceIncludes.matches(parametersArray, 3));
        assertTrue(CloverInstrArgProcessors.TestSourceExcludes.matches(parametersArray, 5));
        assertTrue(CloverInstrArgProcessors.TestSourceClass.matches(parametersArray, 7));
        assertTrue(CloverInstrArgProcessors.TestSourceMethod.matches(parametersArray, 9));
        assertTrue(CloverInstrArgProcessors.TestSourceMethod.matches(parametersArray, 11));
        assertTrue(CloverInstrArgProcessors.TestSourceClass.matches(parametersArray, 13));
        assertTrue(CloverInstrArgProcessors.TestSourceMethod.matches(parametersArray, 15));

        // - value for argument is parsed
        final JavaInstrumentationConfig config = new JavaInstrumentationConfig();
        CloverInstrArgProcessors.TestSourceRoot.process(parametersArray, 1, config);
        CloverInstrArgProcessors.TestSourceIncludes.process(parametersArray, 3, config);
        CloverInstrArgProcessors.TestSourceExcludes.process(parametersArray, 5, config);
        CloverInstrArgProcessors.TestSourceClass.process(parametersArray, 7, config);
        CloverInstrArgProcessors.TestSourceMethod.process(parametersArray, 9, config);
        CloverInstrArgProcessors.TestSourceMethod.process(parametersArray, 11, config);
        CloverInstrArgProcessors.TestSourceClass.process(parametersArray, 13, config);
        CloverInstrArgProcessors.TestSourceMethod.process(parametersArray, 15, config);
    }

}
