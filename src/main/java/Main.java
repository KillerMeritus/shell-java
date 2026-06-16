import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        while(true){
            System.out.print("$ ");
            Scanner sc = new Scanner(System.in);
            String input = sc.nextLine();

            String firstCommand = input.split(" ")[0];
            
            if(input.equals("exit")){
                break;
            }else if(input.startsWith("echo ")){
                System.out.println(input.substring(5));
            }else if(input.startsWith("type ")){
                String typearg = input.substring(5);
                System.out.println(type(typearg));

            } else if (getExecutable(firstCommand) != null) {
                    // System.out.println("check");
                    Process process = Runtime.getRuntime().exec(input.split(" "));
                    process.getInputStream().transferTo(System.out);
                
            }else{
                System.out.println(input +": command not found");
            }
        }


    }
    public static String type(String command){
        String[] commands = {"echo","type","exit"};
        String path = System.getenv("PATH");
        String[] pathDirs = path.split(":");

        for(int i = 0; i< commands.length; i++){
            if (commands[i].equals(command)){
                return command + " is a shell builtin";
            }
        }

        for(int i = 0; i < pathDirs.length; i++) {
            File file = new File(pathDirs[i], command);
            if (file.exists() && file.canExecute()) {
                return command + " is " + file.getAbsolutePath();
            }
        }

        return command + ": not found";
    }

    public static String getExecutable(String command) {
        String path_commands = System.getenv("PATH");
        String[] path_command = path_commands.split(":");
        for (String path : path_command) {
            File file = new File(path, command);
            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }

}
