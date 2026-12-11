package oscript;

import oscript.data.Value;
import oscript.util.MemberTable;
import oscript.util.StackFrame;

/** Standalone so the same checks can run against the actual embedded runtime JAR. */
public final class StackFrameRegression {
    static {
        OscriptHost.me = new OscriptHost() {
            public Class<?> getClassByName(String name) throws ClassNotFoundException { return Class.forName(name); }
            public Value callValueAsFunction(Value v, StackFrame sf, MemberTable args) { return v.callAsFunction(sf, args); }
            public void warn(String message) { throw new AssertionError(message); }
            public void error(String message) { throw new AssertionError(message); }
            public void onInit() {}
            public void publishJavaApis(String name, String[] classes) {}
            public Object wrapJavaMethodCallResult(Object result) { return result; }
            public String getVirtualFile(String path) { throw new UnsupportedOperationException(); }
            public NodeEvaluatorFactory newCompiledNodeEvaluatorFactory() { throw new UnsupportedOperationException(); }
        };
    }

    private static final RuntimeException FAILURE = new RuntimeException("expected script failure");
    private static final Value[] ARGS = {Value.NULL, Value.NULL, Value.NULL};
    private static final Value CALLEE = new Value() {
        protected Value getTypeImpl() { return Value.TYPE; }

        public Value callAsFunction(StackFrame sf, MemberTable args) {
            // A no-argument VSP function creates locals in its argument table.
            if (args.length() == 0) {
                args.ensureCapacity(7);
                args.referenceAt(7).reset(Value.NULL);
            }
            throw FAILURE;
        }

        public Value callAsConstructor(StackFrame sf, MemberTable args) {
            throw FAILURE;
        }
    };

    private static void expectFailure(Runnable call) {
        try {
            call.run();
            throw new AssertionError("missing script failure");
        } catch (RuntimeException e) {
            if (e != FAILURE) throw e;
        }
    }

    public static void main(String[] args) {
        if (args.length == 0 || args[0].equals("calls")) {
            Value badArgument = new Value() {
                protected Value getTypeImpl() { return Value.TYPE; }
                public Value unhand() { throw FAILURE; }
            };
            for (int i = 0; i < 4096; i++) {
                expectFailure(() -> CALLEE.callAsFunction(ARGS));
                expectFailure(() -> CALLEE.callAsFunction());
                expectFailure(() -> CALLEE.callAsConstructor(ARGS));
                expectFailure(() -> CALLEE.callAsConstructor(Value.NULL));
                expectFailure(() -> CALLEE.callAsFunction(badArgument));
            }
        }
        if (args.length == 0 || args[0].equals("growth")) {
            // Slot zero is reserved. Fill the stack, then grow the top table by one.
            StackFrame sf = StackFrame.currentStackFrame;
            MemberTable outer = sf.allocateMemberTable(8188);
            try {
                outer.push1(CALLEE);
                MemberTable top = sf.allocateMemberTable(3);
                try {
                    top.push3(CALLEE, Value.NULL, Value.NULL);
                    top.push1(CALLEE);
                    if (top.referenceAt(0).unhand() != CALLEE || top.referenceAt(3).unhand() != CALLEE)
                        throw new AssertionError("lost values during stack spill");
                    expectFailure(() -> CALLEE.callAsFunction(ARGS));
                } finally {
                    top.free();
                }
                if (outer.referenceAt(0).unhand() != CALLEE)
                    throw new AssertionError("overwrote live outer scope");
            } finally {
                outer.free();
            }
        }
        StackFrame.currentStackFrame.allocateMemberTable(8191).free();
        System.out.println("StackFrame regression passed");
    }
}
