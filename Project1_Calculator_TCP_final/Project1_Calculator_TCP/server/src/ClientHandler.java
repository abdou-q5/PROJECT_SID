import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ClientHandler extends Thread {

    private Socket socket;
    private String currentUser = "UNKNOWN";

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {

        String clientIP = socket.getInetAddress().getHostAddress();

        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(
                    socket.getOutputStream(), true);

            // ===== Lire USER =====
            String userLine = in.readLine();
            if (userLine == null || !userLine.startsWith("USER:")) {
                out.println("ERROR:Missing user");
                logError(clientIP, "Missing user");
                return;
            }

            currentUser = userLine.substring(5).trim();

            // ===== Lire le reste =====
            String line1 = in.readLine();
            String line2 = in.readLine();
            String line3 = in.readLine();

            if (line1 == null || line2 == null || line3 == null) {
                out.println("ERROR:Incomplete request");
                logError(currentUser, "Incomplete request");
                return;
            }

            if (!line1.startsWith("NUMBER:")
                    || !line2.startsWith("NUMBER:")
                    || !line3.startsWith("OPERATOR:")) {
                out.println("ERROR:Invalid format");
                logError(currentUser, "Invalid format");
                return;
            }

            // ===== Parsing =====
            double a, b;
            try {
                a = Double.parseDouble(line1.substring(7).trim());
                b = Double.parseDouble(line2.substring(7).trim());
            } catch (NumberFormatException e) {
                out.println("ERROR:Non-numeric value");
                logError(currentUser, "Non-numeric value");
                return;
            }

            String opStr = line3.substring(9).trim();
            if (opStr.isEmpty()) {
                out.println("ERROR:Missing operator");
                logError(currentUser, "Missing operator");
                return;
            }

            char op = opStr.charAt(0);
            double result;

            // ===== Calcul =====
            switch (op) {
                case '+': result = a + b; break;
                case '-': result = a - b; break;
                case '*': result = a * b; break;
                case '/':
                    if (b == 0) {
                        out.println("ERROR:Division by zero");
                        logError(currentUser, "Division by zero");
                        return;
                    }
                    result = a / b;
                    break;
                default:
                    out.println("ERROR:Unknown operator");
                    logError(currentUser, "Unknown operator: " + op);
                    return;
            }

            // ===== Résultat =====
            out.println("RESULT:" + result);
            logCalc(currentUser, a, b, op, result);

        }
        catch (SocketException e) {
            // client ferme brutalement
            logError(currentUser.equals("UNKNOWN") ? clientIP : currentUser,
                     "Client disconnected abruptly");
        }
        catch (Exception e) {
            logError(currentUser, "Exception: " + e.getMessage());
        }
        finally {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    // ================= LOGGING =================

    private void logCalc(String user, double a, double b, char op, double result) {
        String msg = user + " [CALC] " +
                a + " " + op + " " + b + " = " + result;
        writeLog(msg);
    }

    private void logError(String user, String error) {
        String msg = user + " [ERROR] " + error;
        writeLog(msg);
    }

    private void writeLog(String message) {
        try {
            File dir = new File("server/logs");
            if (!dir.exists()) dir.mkdirs();

            FileWriter fw = new FileWriter("server/logs/server.log", true);
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                    .format(new Date());

            fw.write("[" + time + "] " + message + "\n");
            fw.close();

        } catch (IOException e) {
            System.out.println("Logging error: " + e.getMessage());
        }
    }
}
