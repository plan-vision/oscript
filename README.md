Original project

http://objectscript.sourceforge.net/

Patched and simplified for embedding in visionr-engine

## Checking the embedded runtime

Build with `mvn clean package` using JDK 21 or later. Run the standalone
regression against the packaged classes with
`java --class-path target/oscript-3.0.0.jar src/test/java/oscript/StackFrameRegression.java`.
The same command accepts the engine's JAR in place of the local build.

The caller that allocates a member table must free it in a `finally` block
covering both argument preparation and invocation. A nested evaluator can
only restore the stack to the position it saw on entry. Test repeated
failures in one process to catch leaks across calls.

When updating VisionR, copy the same JAR to `components/host/lib` and
`components/engine.js/worker-teavm/lib` in visionr-engine. Run
`npm run build:java`, `node src/js/test/oscript-stack.test.js` and
`npm run build:engine.js` there. Rebuild native applications to include
the new runtime.
