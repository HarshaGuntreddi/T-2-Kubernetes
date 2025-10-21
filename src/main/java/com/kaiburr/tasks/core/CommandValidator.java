package com.kaiburr.tasks.core;

import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class CommandValidator {

    private static final Pattern META = Pattern.compile("[;&|`$><*{}\\]");

    private static final Set<String> ALLOW = new HashSet<>(Arrays.asList(
            "echo", "printf", "date", "whoami", "uname", "ls", "pwd", "cat"
    ));

    private static final Set<String> DENY = new HashSet<>(Arrays.asList(
            "rm", "sudo", "su", "reboot", "poweroff", "shutdown", "kill",
            "mkfs", "dd", "chmod", "chown", "useradd", "userdel",
            "curl", "wget", "nc", "netcat", "python", "perl", "ruby", "java",
            "kubectl", "docker", "podman", "bash", "sh"
    ));

    public void validate(String command) {
        if (command == null || command.isBlank()) {
            throw new CommandValidationException("command must not be blank");
        }
        if (META.matcher(command).find()) {
            throw new CommandValidationException("command contains forbidden shell metacharacters");
        }
        String first = firstToken(command);
        if (first.isEmpty()) {
            throw new CommandValidationException("command must start with an executable");
        }
        String f = first.toLowerCase(Locale.ROOT);
        if (DENY.contains(f)) {
            throw new CommandValidationException("command is not allowed: " + f);
        }
        if (!ALLOW.contains(f)) {
            throw new CommandValidationException("only safe commands are allowed: " + ALLOW);
        }
    }

    private static String firstToken(String s) {
        String t = s.trim();
        int i = 0;
        while (i < t.length() && !Character.isWhitespace(t.charAt(i))) i++;
        return t.substring(0, i);
    }
}
