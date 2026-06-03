import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpServer;

import controller.DocsController;
import controller.EquipeController;
import controller.ProjetoController;
import controller.UsuarioController;

public class App {

    private static final int PORTA = 8080;

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORTA), 0);

        server.createContext("/usuarios", new UsuarioController());
        server.createContext("/projetos", new ProjetoController());
        server.createContext("/equipes", new EquipeController());

        DocsController docs = new DocsController();
        server.createContext("/docs", docs);
        server.createContext("/openapi.json", docs);

        server.setExecutor(null);
        server.start();

        System.out.println("API rodando em http://localhost:" + PORTA);
        System.out.println("Endpoints:");
        System.out.println("  GET    /usuarios");
        System.out.println("  GET    /usuarios/{id}");
        System.out.println("  POST   /usuarios");
        System.out.println("  PUT    /usuarios/{id}");
        System.out.println("  DELETE /usuarios/{id}");
        System.out.println("  GET    /projetos");
        System.out.println("  GET    /projetos/{id}");
        System.out.println("  POST   /projetos");
        System.out.println("  PUT    /projetos/{id}");
        System.out.println("  DELETE /projetos/{id}");
        System.out.println("  GET    /equipes");
        System.out.println("  GET    /equipes/{id}");
        System.out.println("  POST   /equipes");
        System.out.println("  PUT    /equipes/{id}");
        System.out.println("  DELETE /equipes/{id}");
        System.out.println("  GET    /equipes/{id}/membros");
        System.out.println("  POST   /equipes/{id}/membros");
        System.out.println("  DELETE /equipes/{id}/membros/{usuarioId}");
        System.out.println("  GET    /equipes/{id}/projetos");
        System.out.println("  POST   /equipes/{id}/projetos");
        System.out.println("  DELETE /equipes/{id}/projetos/{projetoId}");
        System.out.println("  GET    /docs            (Swagger UI)");
        System.out.println("  GET    /openapi.json    (OpenAPI spec)");
    }
}
