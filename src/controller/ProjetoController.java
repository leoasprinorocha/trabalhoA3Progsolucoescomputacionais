package controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import db.Conexao;
import model.Projeto;
import util.Json;

public class ProjetoController implements HttpHandler {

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
        List<Projeto> projetos = new ArrayList<>();
        String sql = "SELECT id, nome, descricao, data_inicio, data_termino_prevista, "
                   + "status, gerente_id FROM projetos ORDER BY id";

        try (Connection con = Conexao.abrir();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                projetos.add(mapear(rs));
            }
        }
        responder(exchange, 200, Json.deListaProjetos(projetos));
    }

    private void buscarPorId(HttpExchange exchange, Long id) throws Exception {
        String sql = "SELECT id, nome, descricao, data_inicio, data_termino_prevista, "
                   + "status, gerente_id FROM projetos WHERE id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    responder(exchange, 200, Json.deProjeto(mapear(rs)));
                } else {
                    responder(exchange, 404, "{\"erro\":\"projeto não encontrado\"}");
                }
            }
        }
    }

    private void criar(HttpExchange exchange) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        String sql = "INSERT INTO projetos (nome, descricao, data_inicio, "
                   + "data_termino_prevista, status, gerente_id) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql, new String[] { "id" })) {

            ps.setString(1, dados.get("nome"));
            ps.setString(2, dados.get("descricao"));
            ps.setDate(3, paraData(dados.get("dataInicio")));
            ps.setDate(4, paraData(dados.get("dataTerminoPrevista")));
            ps.setString(5, dados.getOrDefault("status", "planejado"));
            ps.setLong(6, Long.parseLong(dados.get("gerenteId")));
            ps.executeUpdate();

            try (ResultSet chaves = ps.getGeneratedKeys()) {
                Long novoId = chaves.next() ? chaves.getLong(1) : null;
                responder(exchange, 201, "{\"id\":" + novoId + "}");
            }
        }
    }

    private void atualizar(HttpExchange exchange, Long id) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        String sql = "UPDATE projetos SET nome = ?, descricao = ?, data_inicio = ?, "
                   + "data_termino_prevista = ?, status = ?, gerente_id = ? WHERE id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dados.get("nome"));
            ps.setString(2, dados.get("descricao"));
            ps.setDate(3, paraData(dados.get("dataInicio")));
            ps.setDate(4, paraData(dados.get("dataTerminoPrevista")));
            ps.setString(5, dados.getOrDefault("status", "planejado"));
            ps.setLong(6, Long.parseLong(dados.get("gerenteId")));
            ps.setLong(7, id);

            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"atualizado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"projeto não encontrado\"}");
            }
        }
    }

    private void deletar(HttpExchange exchange, Long id) throws Exception {
        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement("DELETE FROM projetos WHERE id = ?")) {

            ps.setLong(1, id);
            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"deletado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"projeto não encontrado\"}");
            }
        }
    }

    private Projeto mapear(ResultSet rs) throws Exception {
        Projeto p = new Projeto();
        p.setId(rs.getLong("id"));
        p.setNome(rs.getString("nome"));
        p.setDescricao(rs.getString("descricao"));
        p.setDataInicio(rs.getDate("data_inicio"));
        p.setDataTerminoPrevista(rs.getDate("data_termino_prevista"));
        p.setStatus(rs.getString("status"));
        p.setGerenteId(rs.getLong("gerente_id"));
        return p;
    }

    private Date paraData(String texto) {
        if (texto == null || texto.isEmpty()) {
            return null;
        }
        return Date.valueOf(texto);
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
