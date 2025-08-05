package com.compunet.webserver;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;



public class Main {

    //MiME type for mapping for different file extensions 

    private static final Map<String, String> MiME_TYPE_MAP = new HashMap<>();

    static {
        MiME_TYPE_MAP.put("html", "text/html");
        MiME_TYPE_MAP.put("htm", "text/html");
        MiME_TYPE_MAP.put("css", "text/css");
        MiME_TYPE_MAP.put("js", "application/javascript");
        MiME_TYPE_MAP.put("png", "image/png");
        MiME_TYPE_MAP.put("jpg", "image/jpeg");
        MiME_TYPE_MAP.put("jpeg", "image/jpeg");
        MiME_TYPE_MAP.put("gif", "image/gif");
        MiME_TYPE_MAP.put("txt", "text/plain");
        MiME_TYPE_MAP.put("json", "application/json");

    }

    public void dispatchWork(Socket Socket){
        new Thread(()->{
            try{
                handleRequest(Socket);
            } catch (IOException e){
                System.out.println("Error in the process of handling request: " + e.getMessage());
            } finally{
                try{
                    Socket.close();
                } catch (IOException e){
                    System.out.println("Error in the process of closing socket: " + e.getMessage());
                }
            }
        }).start();
    }

    public void handleRequest(Socket socket) throws IOException {
        try(var reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))){

            String lines;
            String resources = "/index.html"; // Default resource

            while ((lines = reader.readLine())!= null && !lines.isEmpty()){
                if (lines.startsWith("GET")){
                    resources = lines.split("")[1];
                    //handle root path
                    if (resources.equals("/")) {
                        resources = "/index.html"; // Default resource for root path
                    }
                    break;
                }
            }

            //We remove leading slash for file path
            String filesName = resources.startsWith("/") ? resources.substring(1) : resources;
            System.out.println("Client requested for: " + filesName);

            //send response to the client
            sendResponse(socket, filesName);
        }
    }

    public void sendResponse(Socket socket, String fileName) throws IOException {
        String resourcePath = "src/main/resources/";
        File file = new File(resourcePath + fileName);

        System.out.println("Looking for file: " + file.getAbsolutePath());

        try (var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))) {
            if (file.exists() && file.isFile()) {
                String extension = getFileExtension(fileName);
                String contentType = MiME_TYPE_MAP.getOrDefault(extension.toLowerCase(), "application/octet-stream");

                byte[] fileContent = Files.readAllBytes(file.toPath());
                int contentLength = fileContent.length;

                StringBuilder response = new StringBuilder();
                response.append("HTTP/1.0 200 OK\r\n");
                response.append("Content-Type: ").append(contentType).append("\r\n");
                response.append("Content-Length: ").append(contentLength).append("\r\n");
                response.append("Connection: close\r\n");
                response.append("\r\n");

                writer.write(response.toString());
                writer.flush();

                if (isTextFile(contentType)) {
                    String textContent = new String(fileContent);
                    writer.write(textContent);
                    writer.flush();
                } else {
                    var outputStream = socket.getOutputStream();
                    outputStream.write(fileContent);
                    outputStream.flush();
                }

                System.out.println("File served successfully: " + fileName + " (Content-Type: " + contentType + ")");
            } else {
                send404Response(writer);
                System.out.println("404 Not Found: " + fileName);
            }
        }
    }

    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return (lastDot != -1 && lastDot < fileName.length() - 1) ? fileName.substring(lastDot + 1) : "";
    }

    private boolean isTextFile(String contentType) {
        return contentType.startsWith("text/") || contentType.equals("application/json") || contentType.equals("application/javascript");
    }

    // HTML 404 personalizado
    private void send404Response(BufferedWriter writer) throws IOException {
        String html404 = """
            <!DOCTYPE html>
            <html>
            <head>
                <title>404 - File Not Found</title>
                <style>
                    body { font-family: Arial, sans-serif; text-align: center; margin-top: 50px; }
                    h1 { color: #d32f2f; }
                    .error-code { font-size: 72px; color: #d32f2f; margin-bottom: 20px; }
                    .message { font-size: 18px; color: #666; }
                    .home-link { margin-top: 30px; }
                    .home-link a { color: #2196f3; text-decoration: none; }
                    .home-link a:hover { text-decoration: underline; }
                </style>
            </head>
            <body>
                <div class="error-code">404</div>
                <h1>File Not Found</h1>
                <div class="message">The requested resource could not be found on this server.</div>
                <div class="home-link">
                    <a href="/">Go to Home Page</a>
                </div>
            </body>
            </html>
            """;

        StringBuilder responses = new StringBuilder();
        responses.append("HTTP/1.0 404 Not Found\r\n");
        responses.append("Content-Type: text/html\r\n");
        responses.append("Content-Length: ").append(html404.length()).append("\r\n");
        responses.append("Connection: close\r\n");
        responses.append("\r\n");
        responses.append(html404);

        writer.write(responses.toString());
        writer.flush();
    }

    public void init() throws IOException {
        try (ServerSocket server = new ServerSocket(8082)) {
            System.out.println("Server started on port 8082");
            System.out.println("Access the server at: http://localhost:8082");
            System.out.println("Supported file types: HTML, JPG, GIF, PNG, CSS, JS, TXT");

            while (true) {
                System.out.println("Waiting for a client...");
                Socket socket = server.accept();
                System.out.println("Client connected from: " + socket.getInetAddress().getHostAddress());
                dispatchWork(socket); // Usa el nombre correcto según tu función original
            }
        }
    }


    public static void main(String[] args) throws IOException {
        Main main = new Main();
        main.init();
    }
    
}