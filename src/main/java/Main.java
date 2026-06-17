import java.io.File;
import java.util.Arrays;
import java.util.Scanner;

public class Main {


    static File cwd = new File(System.getProperty("user.dir"));
    public static void main(String[] args) throws Exception {
        runShell();
    }

    public static void runShell() throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = sc.nextLine().trim();

            if (!handleCommand(input)) {
                break;
            }
        }

        sc.close();
    }

    public static boolean handleCommand(String input) throws Exception {

        if (input.isEmpty()) {
            return true;
        }

        String[] parts = input.split("\\s+");
        String command = parts[0];
        String rest = String.join(" ",Arrays.copyOfRange(parts, 1, parts.length));
    
        if (command.equals("exit")) {
            return false;
        }

        if (command.equals("echo")) {
            System.out.println(input.substring(5));
            return true;
        }

        if (command.equals("type")) {
            if (parts.length > 1) {
                System.out.println(type(parts[1]));
            }
            return true;
        }

        
        if (findExecutable(command) != null) {
            executeExternal(input);
            return true;
        }
        
        if (command.equals("pwd")){
            System.out.println(System.getProperty("user.dir"));
            return true;
        }

        // else if (Objects.equals(command, "cd")) {
        //         File file = new File(result);
        //         if (file.isDirectory() && file.isAbsolute()) cwd = file.getAbsolutePath();
        //         else System.out.println("cd: " + result + ": No such file or directory");
        if (command.equals("cd")) {
            if( parts.length < 2){
                return true;
            }

            File target;
            
            if (rest.equals("~")){
                target = new File(System.getProperty("user.home"));
            }else{
                target = new File(rest);

                if(!target.isAbsolute()){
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


        System.out.println(command + ": command not found");
        return true;
    }

    public static void executeExternal(String input) throws Exception {
        Process process = Runtime.getRuntime().exec(input.split("\\s+"));

        process.getInputStream().transferTo(System.out);
        process.getErrorStream().transferTo(System.err);

        process.waitFor();
    }

    public static String type(String command) {

        String[] builtins = {"echo", "type", "exit", "pwd","cd"};

        for (String builtin : builtins) {
            if (builtin.equals(command)) {
                return command + " is a shell builtin";
            }
        }

        File executable = findExecutable(command);

        if (executable != null) {
            return command + " is " + executable.getAbsolutePath();
        }

        return command + ": not found";
    }

    public static File findExecutable(String command) {

        String path = System.getenv("PATH");

        if (path == null) {
            return null;
        }

        String[] directories = path.split(":");

        for (String dir : directories) {
            File file = new File(dir, command);

            if (file.exists() && file.canExecute()) {
                return file;
            }
        }

        return null;
    }
}