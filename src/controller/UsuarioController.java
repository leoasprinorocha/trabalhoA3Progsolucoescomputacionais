package controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import db.Conexao;
import model.Usuario;
import util.Json;

public class UsuarioController implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String metodo = exchange.getRequestMethod();
        String caminho = exchange.getRequestURI().getPath();
        Long id = extrairId(caminho);

        try {
            if (metodo.equals("GET") && id == null) {
                listar(exchange);
            } else if (metodo.equals("GET")) {
                buscarPorId(exchange, id);
            } else if (metodo.equals("POST")) {
                criar(exchange);
            } else if (metodo.equals("PUT") && id != null) {
                atualizar(exchange, id);
            } else if (metodo.equals("DELETE") && id != null) {
                deletar(exchange, id);
            } else {
                responder(exchange, 405, "{\"erro\":\"método não permitido\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            responder(exchange, 500, "{\"erro\":\"" + Json.escape(e.getMessage()) + "\"}");
        }
    }

    private void listar(HttpExchange exchange) throws Exception {
        List<Usuario> usuarios = new ArrayList<>();
        String sql = "SELECT id, nome, cpf, email, cargo, login, perfil FROM usuarios ORDER BY id";

        try (Connection con = Conexao.abrir();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                usuarios.add(mapear(rs));
            }
        }
        responder(exchange, 200, Json.deListaUsuarios(usuarios));
    }

    private void buscarPorId(HttpExchange exchange, Long id) throws Exception {
        String sql = "SELECT id, nome, cpf, email, cargo, login, perfil FROM usuarios WHERE id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    responder(exchange, 200, Json.deUsuario(mapear(rs)));
                } else {
                    responder(exchange, 404, "{\"erro\":\"usuário não encontrado\"}");
                }
            }
        }
    }

    private void criar(HttpExchange exchange) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        String sql = "INSERT INTO usuarios (nome, cpf, email, cargo, login, senha, perfil) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql, new String[] { "id" })) {

            ps.setString(1, dados.get("nome"));
            ps.setString(2, dados.get("cpf"));
            ps.setString(3, dados.get("email"));
            ps.setString(4, dados.get("cargo"));
            ps.setString(5, dados.get("login"));
            ps.setString(6, dados.get("senha"));
            ps.setString(7, dados.getOrDefault("perfil", "colaborador"));
            ps.executeUpdate();

            try (ResultSet chaves = ps.getGeneratedKeys()) {
                Long novoId = chaves.next() ? chaves.getLong(1) : null;
                responder(exchange, 201, "{\"id\":" + novoId + "}");
            }
        }
    }

    private void atualizar(HttpExchange exchange, Long id) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        String sql = "UPDATE usuarios SET nome = ?, cpf = ?, email = ?, "
                   + "cargo = ?, login = ?, senha = ?, perfil = ? WHERE id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dados.get("nome"));
            ps.setString(2, dados.get("cpf"));
            ps.setString(3, dados.get("email"));
            ps.setString(4, dados.get("cargo"));
            ps.setString(5, dados.get("login"));
            ps.setString(6, dados.get("senha"));
            ps.setString(7, dados.getOrDefault("perfil", "colaborador"));
            ps.setLong(8, id);

            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"atualizado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"usuário não encontrado\"}");
            }
        }
    }

    private void deletar(HttpExchange exchange, Long id) throws Exception {
        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement("DELETE FROM usuarios WHERE id = ?")) {

            ps.setLong(1, id);
            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"deletado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"usuário não encontrado\"}");
            }
        }
    }

    private Usuario mapear(ResultSet rs) throws Exception {
        Usuario u = new Usuario();
        u.setId(rs.getLong("id"));
        u.setNome(rs.getString("nome"));
        u.setCpf(rs.getString("cpf"));
        u.setEmail(rs.getString("email"));
        u.setCargo(rs.getString("cargo"));
        u.setLogin(rs.getString("login"));
        u.setPerfil(rs.getString("perfil"));
        return u;
    }

    private Long extrairId(String caminho) {
        String[] partes = caminho.split("/");
        if (partes.length >= 3) {
            try {
                return Long.parseLong(partes[2]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private String lerCorpo(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private void responder(HttpExchange exchange, int status, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
