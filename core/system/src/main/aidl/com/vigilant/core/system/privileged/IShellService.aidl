package com.vigilant.core.system.privileged;

/** Runs inside Shizuku's process with ADB (shell uid) privileges. */
interface IShellService {
    /** Reserved by Shizuku to stop the user service. */
    void destroy() = 16777114;

    /** Returns "<exit code>\n<stdout+stderr>". */
    String exec(String command) = 1;
}
