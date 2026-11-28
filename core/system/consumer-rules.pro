# Shizuku instantiates the user service by class name in its own process.
-keep class com.vigilant.core.system.privileged.ShellService { <init>(...); *; }
-keep class com.vigilant.core.system.privileged.IShellService** { *; }
