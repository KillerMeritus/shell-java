import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        while(true){
        System.out.print("$ ");
        Scanner sc = new Scanner(System.in);
        String input = sc.nextLine();
        if(input.equals("exit")){
            break;
        }else if(input.startsWith("echo ")){
            System.out.println(input.substring(5));
        }else if(input.startsWith("type ")){
            String rem = input.substring(5);
            if(rem.equals("echo") || rem.equals("exit") || rem.equals("type")){
                System.out.println(rem +" is a shell builtin");
            }else{
                System.out.println(rem+ ": not found");
            }
        }
        else{
            System.out.println(input +": command not found");
        }
        }
    }
}
