package org.densy.scriptify.declaration;

import org.densy.scriptify.api.script.module.ScriptInternalModule;
import org.densy.scriptify.api.script.module.export.ScriptValueExport;
import org.densy.scriptify.common.script.module.StandardScriptModule;
import org.densy.scriptify.core.script.module.SimpleScriptInternalModule;
import org.densy.scriptify.js.graalvm.script.JsScript;

import java.nio.file.Path;

public class Test {

    public static void main(String[] args) {
        JsScript script = new JsScript();
        script.getModuleManager().addModule(new StandardScriptModule());


        ScriptInternalModule in = new SimpleScriptInternalModule("internal");
        in.export(new ScriptValueExport("Value", Value.class));
        in.export(new ScriptValueExport("Type", Type.class));
        in.export(new ScriptValueExport("value", new Value("Test")));
        in.export(new ScriptValueExport("Inf", Inf.class));
        in.export(new ScriptValueExport("JsScript", JsScript.class));
        script.getModuleManager().addModule(in);

        ScriptTsProjectGenerator g = new ScriptTsProjectGenerator(script);
        g.generate(Path.of("./proj"));
    }

    public record Value(String val) {

    }

    public enum Type {
        VALUE,
        NUMBER,
        STRING
    }

    public interface Inf {
        String DATA = "Data1231231";

        String test();

        default String doTest() {
            return test();
        }
    }
}
