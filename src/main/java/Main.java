import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Scanner;


public class Main {

    // Helper: Check if command is a shell builtin
    static boolean isBuiltin(String cmd) {
        return cmd.equals("echo") ||
               cmd.equals("pwd") ||
               cmd.equals("type") ||
               cmd.equals("cd") ||
               cmd.equals("exit") ||
               cmd.equals("jobs");
    }

    // Helper: Run pipeline-safe builtins (echo, pwd, type)
    static void runBuiltin(ArrayList<String> parts, java.io.InputStream in, java.io.OutputStream out) throws Exception {
        if (parts.isEmpty()) return;
        String command = parts.get(0);
        if (command.equals("echo")) {
            String s = String.join(" ", parts.subList(1, parts.size()));
            out.write(s.getBytes());
            out.write('\n');
            out.flush();
        } else if (command.equals("pwd")) {
            out.write((cwd.getAbsolutePath() + "\n").getBytes());
            out.flush();
        } else if (command.equals("type")) {
            if (parts.size() < 2) return;
            String target = parts.get(1);
            String[] builtins = {"echo", "type", "exit", "pwd", "cd", "jobs"};
            for (String builtin : builtins) {
                if (builtin.equals(target)) {
                    out.write((target + " is a shell builtin\n").getBytes());
                    out.flush();
                    return;
                }
            }
            File executable = findExecutable(target);
            if (executable != null) {
                out.write((target + " is " + executable.getAbsolutePath() + "\n").getBytes());
            } else {
                out.write((target + ": not found\n").getBytes());
            }
            out.flush();
        }
        // Ignore InputStream; do not read from it.
    }

    static File cwd = new File(System.getProperty("user.dir"));
    static int nextJobNumber = 1;

    static class Job {
        int jobNumber;
        Process process;
        String command;

        Job(int jobNumber, Process process, String command) {
            this.jobNumber = jobNumber;
            this.process = process;
            this.command = command;
        }
    }

    static ArrayList<Job> jobs = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        runShell();
    }

    public static void runShell() throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            reapJobs();
            System.out.print("$ ");
            String input = sc.nextLine().trim();

            if (!handleCommand(input)) {
                break;
            }
        }

        sc.close();
    }

    static ArrayList<String> parseArguments(String input) {
        ArrayList<String> parts = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        boolean inSingle = false;
        boolean inDouble = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            // Backslash escaping (only outside quotes)
            if (!inSingle && !inDouble && c == '\\') {
                if (i + 1 < input.length()) {
                    cur.append(input.charAt(++i));
                }
                continue;
            }

            // Backslash escaping inside double quotes
            if (inDouble && c == '\\') {
                if (i + 1 < input.length()) {
                    char next = input.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        // \" -> "
                        // \\ -> \
                        cur.append(next);
                        i++;
                    } else {
                        // Keep the backslash literally
                        cur.append('\\');
                    }
                } else {
                    cur.append('\\');
                }
                continue;
            }

            // Single quotes
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                continue;
            }

            // Double quotes
            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                continue;
            }

            // Argument separator
            if (c == ' ' && !inSingle && !inDouble) {
                if (cur.length() > 0) {
                    parts.add(cur.toString());
                    cur.setLength(0);
                }

                // Skip consecutive separator spaces
                while (i + 1 < input.length()
                        && input.charAt(i + 1) == ' '
                        && !inSingle
                        && !inDouble) {
                    i++;
                }
            } else {
                cur.append(c);
            }
        }

        if (cur.length() > 0) {
            parts.add(cur.toString());
        }
        return parts;
    }

    public static boolean handleCommand(String input) throws Exception {

        if (input.isEmpty()) {
            return true;
        }

        // Detect unquoted pipe and handle pipeline
        boolean inSingle = false;
        boolean inDouble = false;
        int pipeIndex = -1;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
            } else if (c == '"' && !inSingle) {
                inDouble = !inDouble;
            } else if (c == '|' && !inSingle && !inDouble) {
                pipeIndex = i;
                break;
            }
        }
        if (pipeIndex != -1) {
            executePipeline(input);
            return true;
        }

        ArrayList<String> parts = parseArguments(input);

        String outputFile = null;
        String errorFile = null;
        boolean appendOutput = false;
        boolean appendError = false;


        for (int i = 0; i < parts.size(); i++) {
            if ( parts.get(i).equals(">>") || parts.get(i).equals("1>>")){
                outputFile = parts.get(i+1);
                appendOutput = true;

                parts.remove(i+1);
                parts.remove(i);
                i--;
                continue;
            }



            if (parts.get(i).equals(">") || parts.get(i).equals("1>")) {
                outputFile = parts.get(i + 1);

                parts.remove(i + 1);
                parts.remove(i);
                i--;
                continue;
            }

            if (parts.get(i).equals("2>>")) {
                errorFile = parts.get(i+1);
                appendError = true;

                parts.remove(i+1);
                parts.remove(i);
                i--;
                continue;
            }
            
            if (parts.get(i).equals("2>")) {
                errorFile = parts.get(i+1);

                parts.remove(i+1);
                parts.remove(i);
                i--;
                continue;
            }
        }

        boolean background = false;
        if (!parts.isEmpty() && parts.get(parts.size() - 1).equals("&")) {
            background = true;
            parts.remove(parts.size() - 1);
        }
        String originalCommand = String.join(" ", parts);

        String command = parts.get(0);
        String rest = String.join(" ", parts.subList(1, parts.size()));
        // Builtins
        if (command.equals("exit")) {
            return false;
        }


        if (command.equals("echo")) {

            if (outputFile == null) {
                System.out.println(rest);
            } else {
                File file = new File(outputFile);

                if (!file.isAbsolute()) {
                    file = new File(cwd, outputFile);
                }

                try (PrintWriter pw = new PrintWriter(new FileWriter(file, appendOutput))) {
                    pw.println(rest);
                }
            }

            if (errorFile != null ){
                File err = new File(errorFile);

                if (!err.isAbsolute()) {
                    err = new File(cwd, errorFile);
                }

                err.createNewFile();
            }


            return true;
        }

        if (command.equals("pwd")) {
            System.out.println(cwd.getAbsolutePath());
            return true;
        }

        if (command.equals("cd")) {
            if (parts.size() < 2) {
                return true;
            }

            File target;

            if (rest.equals("~")) {
                String home = System.getenv("HOME");

                if (home == null || home.isEmpty()) {
                    home = System.getProperty("user.home");
                }
                
                target = new File(home);
            
            } else {
                target = new File(rest);

                if (!target.isAbsolute()) {
                    target = new File(cwd, rest);
                }
            }

            target = target.getCanonicalFile();

            if (target.isDirectory()) {
                cwd = target;
            } else {
                System.out.println("cd: " + rest + ": No such file or directory");
            }

            return true;
        }

        if (command.equals("type")) {
            if (parts.size() < 2) {
                return true;
            }

            String[] builtins = {"echo", "type", "exit", "pwd", "cd","jobs"};

            for (String builtin : builtins) {
                if (builtin.equals(parts.get(1))) {
                    System.out.println(parts.get(1) + " is a shell builtin");
                    return true;
                }
            }

            File executable = findExecutable(parts.get(1));

            if (executable != null) {
                System.out.println(parts.get(1) + " is " + executable.getAbsolutePath());
            } else {
                System.out.println(parts.get(1) + ": not found");
            }

            return true;
        }

        // Jobs 
        if (command.equals("jobs")) {
            int lastJob = jobs.isEmpty() ? -1 : jobs.size() - 1;
            int secondLastJob = jobs.size() >= 2 ? jobs.size() - 2 : -1;

            ArrayList<Job> finished = new ArrayList<>();
            for (int i = 0; i < jobs.size(); i++) {
                Job job = jobs.get(i);

                char marker = ' ';
                if (i == lastJob) {
                    marker = '+';
                } else if (i == secondLastJob) {
                    marker = '-';
                }

                if (job.process.isAlive()) {
                    System.out.printf("[%d]%c  %-24s%s &%n",
                            job.jobNumber,
                            marker,
                            "Running",
                            job.command);
                } else {
                    job.process.waitFor();
                    System.out.printf("[%d]%c  %-24s%s%n",
                            job.jobNumber,
                            marker,
                            "Done",
                            job.command);
                    finished.add(job);
                }
            }
            jobs.removeAll(finished);
            return true;
        }
        
        // External commands
        try {
            executeExternal(parts.toArray(new String[0]), outputFile, appendOutput, errorFile, appendError, background, originalCommand);
        } catch (IOException e) {
            System.out.println(command + ": command not found");
        }

        return true;



    }
    public static void executeExternal(String[] args, String outputFile, boolean appendOutput, String errorFile, boolean appendError, boolean background, String originalCommand) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(args);
        pb.directory(cwd);

        if (outputFile != null) {
            File out = new File(outputFile);

            if (!out.isAbsolute()) {
                out = new File(cwd, outputFile);
            }

            if (appendOutput){
                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(out));
            }else{
                pb.redirectOutput(out);
            }
        }

        if (errorFile != null ){
            File err = new File(errorFile);

            if(!err.isAbsolute()){
                err = new File(cwd, errorFile);
            }
            if(appendError){
                pb.redirectError(ProcessBuilder.Redirect.appendTo(err));
            }else{
                pb.redirectError(err);
            }
        }




        if (background) {
            if (outputFile == null) {
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }
            
            if (errorFile == null) {
                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
            }
        }
        Process process = pb.start();

        if (background) {
            int jobNumber;
            if (jobs.isEmpty()) {
                jobNumber = 1;
            } else {
                jobNumber = jobs.get(jobs.size() - 1).jobNumber + 1;
            }

            System.out.println("[" + jobNumber + "] " + process.pid());
            jobs.add(new Job(jobNumber, process, originalCommand));
            nextJobNumber = jobNumber + 1;
            return;
        }

        if (outputFile == null) {
            process.getInputStream().transferTo(System.out);
        }

        if (errorFile == null) {
            process.getErrorStream().transferTo(System.err);
        }

        process.waitFor();
    }

    public static File findExecutable(String command) {

        String path = System.getenv("PATH");
        if (path == null) {
            return null;
        }

        for (String dir : path.split(File.pathSeparator)) {
            File file = new File(dir, command);
            if (file.isFile() && file.canExecute()) {
                return file;
            }
        }

        return null;
    }
    static void reapJobs() throws Exception {
        int lastJob = jobs.isEmpty() ? -1 : jobs.size() - 1;
        int secondLastJob = jobs.size() >= 2 ? jobs.size() - 2 : -1;

        ArrayList<Job> finished = new ArrayList<>();

        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            if (!job.process.isAlive()) {
                job.process.waitFor();

                char marker = ' ';
                if (i == lastJob) marker = '+';
                else if (i == secondLastJob) marker = '-';

                System.out.printf("[%d]%c  %-24s%s%n",
                        job.jobNumber,
                        marker,
                        "Done",
                        job.command);

                finished.add(job);
            }
        }

        jobs.removeAll(finished);
    }

    public static void executePipeline(String input) throws Exception {
        // 1. Split input into pipeline segments by scanning for unquoted |
        ArrayList<String> segments = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inSingle = false;
        boolean inDouble = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                cur.append(c);
            } else if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                cur.append(c);
            } else if (c == '|' && !inSingle && !inDouble) {
                segments.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) {
            segments.add(cur.toString().trim());
        }
        if (segments.size() < 2) {
            // Not a valid pipeline, just return
            return;
        }

        // 2. Parse each segment using parseArguments(...)
        ArrayList<ArrayList<String>> commands = new ArrayList<>();
        for (String seg : segments) {
            commands.add(parseArguments(seg));
        }

        // 3. Build a List<Object> where each element is either a Process or ByteArrayInputStream
        ArrayList<Object> stages = new ArrayList<>();
        for (int i = 0; i < commands.size(); i++) {
            ArrayList<String> args = commands.get(i);
            if (args.isEmpty()) {
                // skip empty stage
                stages.add(new java.io.ByteArrayInputStream(new byte[0]));
                continue;
            }
            if (isBuiltin(args.get(0))) {
                // Run builtin into a ByteArrayOutputStream
                java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                // For all but the first stage, pass null as input (builtins ignore input), except for the first stage, also null.
                // Actually, for builtins we do not pipe input, so always null.
                runBuiltin(args, null, buf);
                stages.add(new java.io.ByteArrayInputStream(buf.toByteArray()));
            } else {
                ProcessBuilder pb = new ProcessBuilder(args);
                pb.directory(cwd);
                Process proc = pb.start();
                stages.add(proc);
            }
        }

        // 4. Connect consecutive stages by creating a forwarding thread for every adjacent pair
        ArrayList<Thread> forwardThreads = new ArrayList<>();
        for (int i = 0; i < stages.size() - 1; i++) {
            Object src = stages.get(i);
            Object dst = stages.get(i + 1);
            java.io.InputStream srcStream = null;
            java.io.OutputStream dstStream = null;
            if (src instanceof Process) {
                srcStream = ((Process) src).getInputStream();
            } else if (src instanceof java.io.ByteArrayInputStream) {
                srcStream = (java.io.ByteArrayInputStream) src;
            }
            if (dst instanceof Process) {
                dstStream = ((Process) dst).getOutputStream();
            } else {
                // If destination is builtin (ByteArrayInputStream), do not create a forwarding thread
                continue;
            }
            // Fix lambda capture by using final variables
            final java.io.InputStream inputStream = srcStream;
            final java.io.OutputStream outputStream = dstStream;
            // Create forwarding thread
            Thread t = new Thread(() -> {
                try {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = inputStream.read(buf)) != -1) {
                        outputStream.write(buf, 0, n);
                        outputStream.flush();
                    }
                    outputStream.close();
                } catch (IOException e) {
                    // Ignore
                }
            });
            t.start();
            forwardThreads.add(t);
        }

        // 5. For every external process, start a thread to forward stderr to System.err
        ArrayList<Thread> errorThreads = new ArrayList<>();
        for (Object obj : stages) {
            if (obj instanceof Process) {
                Process proc = (Process) obj;
                Thread errThread = new Thread(() -> {
                    try {
                        proc.getErrorStream().transferTo(System.err);
                    } catch (IOException e) {
                        // Ignore
                    }
                });
                errThread.start();
                errorThreads.add(errThread);
            }
        }

        // 6. For the final stage: transfer its output to System.out
        Object last = stages.get(stages.size() - 1);
        if (last instanceof Process) {
            ((Process) last).getInputStream().transferTo(System.out);
        } else if (last instanceof java.io.ByteArrayInputStream) {
            ((java.io.ByteArrayInputStream) last).transferTo(System.out);
        }
        System.out.flush();

        // 7. Wait for every process and join every forwarding/error thread before returning
        for (Object obj : stages) {
            if (obj instanceof Process) {
                ((Process) obj).waitFor();
            }
        }
        for (Thread t : forwardThreads) {
            t.join();
        }
        for (Thread t : errorThreads) {
            t.join();
        }
    }
}