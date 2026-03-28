package com.atlassian.maven.plugin.clover;

import com.atlassian.maven.plugin.clover.internal.AbstractCloverMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.openclover.core.CloverBytecodeInstr;

import java.io.File;

/**
 * Phase 2 of hybrid instrumentation: scans compiled .class files for generated
 * methods (Lombok, annotation processors, compiler-generated) and instruments
 * them with coverage recording calls.
 *
 * <p>Runs after compilation (process-classes phase), complementing Phase 1
 * source instrumentation (setup goal, process-sources phase).</p>
 *
 * <p>Usage: bind to process-classes phase in pom.xml, or run directly:</p>
 * <pre>{@code
 * <plugin>
 *   <groupId>org.openclover</groupId>
 *   <artifactId>clover-maven-plugin</artifactId>
 *   <executions>
 *     <execution>
 *       <id>clover-bytecode</id>
 *       <phase>process-classes</phase>
 *       <goals><goal>bytecode-instr</goal></goals>
 *     </execution>
 *   </executions>
 * </plugin>
 * }</pre>
 */
@Mojo(name = "bytecode-instr", defaultPhase = LifecyclePhase.PROCESS_CLASSES)
public class CloverBytecodeInstrMojo extends AbstractCloverMojo {

    /**
     * Whether to enable hybrid bytecode instrumentation.
     * When false, this goal is a no-op.
     */
    @Parameter(property = "maven.clover.hybridInstrumentation", defaultValue = "false")
    private boolean hybridInstrumentation;

    /**
     * The compiled classes directory to scan for generated methods.
     */
    @Parameter(defaultValue = "${project.build.outputDirectory}", readonly = true)
    private File classesDirectory;

    /**
     * The compiled test classes directory to scan for generated methods in test code.
     */
    @Parameter(defaultValue = "${project.build.testOutputDirectory}", readonly = true)
    private File testClassesDirectory;

    /**
     * Whether to also instrument test classes.
     */
    @Parameter(property = "maven.clover.hybridInstrumentTests", defaultValue = "true")
    private boolean instrumentTestClasses;

    @Override
    public void execute() throws MojoExecutionException {
        if (!hybridInstrumentation) {
            getLog().debug("Hybrid bytecode instrumentation is disabled (hybridInstrumentation=false)");
            return;
        }

        String dbPath = resolveCloverDatabase();
        if (dbPath == null || !new File(dbPath).exists()) {
            getLog().warn("Clover database not found — skipping Phase 2 bytecode instrumentation. "
                    + "Ensure clover:setup ran before compilation.");
            return;
        }

        getLog().info("Running Phase 2 bytecode instrumentation on " + classesDirectory);

        String testDir = instrumentTestClasses && testClassesDirectory.isDirectory()
                ? testClassesDirectory.getAbsolutePath()
                : null;

        int result = CloverBytecodeInstr.run(
                dbPath,
                classesDirectory.getAbsolutePath(),
                testDir,
                0L,
                0L
        );

        if (result != 0) {
            throw new MojoExecutionException("Phase 2 bytecode instrumentation failed");
        }
    }
}
