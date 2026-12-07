-dontobfuscate

-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

-keep class com.termux.app.TermuxApplication { *; }
-keep class com.termux.app.TermuxActivity { *; }
-keep class com.termux.app.TermuxService { *; }
-keep class com.termux.app.TermuxInstaller { *; }
-keep class com.termux.terminal.** { *; }
-keep class com.termux.view.** { *; }
