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
import model.Equipe;
import model.Projeto;
import model.Usuario;
import util.Json;

public class EquipeController implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String metodo = exchange.getRequestMethod();
        String caminho = exchange.getRequestURI().getPath();
        String[] partes = caminho.split("/");

        try {
            // /equipes
            if (partes.length == 2) {
                if (metodo.equals("GET")) {
                    listar(exchange);
                } else if (metodo.equals("POST")) {
                    criar(exchange);
                } else {
                    responder(exchange, 405, "{\"erro\":\"método não permitido\"}");
                }
                return;
            }

            // /equipes/{id}
            if (partes.length == 3) {
                Long id = parseLong(partes[2]);
                if (id == null) {
                    responder(exchange, 400, "{\"erro\":\"id inválido\"}");
                    return;
                }
                if (metodo.equals("GET")) {
                    buscarPorId(exchange, id);
                } else if (metodo.equals("PUT")) {
                    atualizar(exchange, id);
                } else if (metodo.equals("DELETE")) {
                    deletar(exchange, id);
                } else {
                    responder(exchange, 405, "{\"erro\":\"método não permitido\"}");
                }
                return;
            }

            // /equipes/{id}/membros  ou  /equipes/{id}/projetos
            if (partes.length == 4) {
                Long id = parseLong(partes[2]);
                if (id == null) {
                    responder(exchange, 400, "{\"erro\":\"id inválido\"}");
                    return;
                }
                if (partes[3].equals("membros")) {
                    if (metodo.equals("GET")) {
                        listarMembros(exchange, id);
                    } else if (metodo.equals("POST")) {
                        adicionarMembro(exchange, id);
                    } else {
                        responder(exchange, 405, "{\"erro\":\"método não permitido\"}");
                    }
                    return;
                }
                if (partes[3].equals("projetos")) {
                    if (metodo.equals("GET")) {
                        listarProjetos(exchange, id);
                    } else if (metodo.equals("POST")) {
                        vincularProjeto(exchange, id);
                    } else {
                        responder(exchange, 405, "{\"erro\":\"método não permitido\"}");
                    }
                    return;
                }
            }

            // /equipes/{id}/membros/{usuarioId}  ou  /equipes/{id}/projetos/{projetoId}
            if (partes.length == 5 && metodo.equals("DELETE")) {
                Long id = parseLong(partes[2]);
                Long subId = parseLong(partes[4]);
                if (id == null || subId == null) {
                    responder(exchange, 400, "{\"erro\":\"id inválido\"}");
                    return;
                }
                if (partes[3].equals("membros")) {
                    removerMembro(exchange, id, subId);
                    return;
                }
                if (partes[3].equals("projetos")) {
                    desvincularProjeto(exchange, id, subId);
                    return;
                }
            }

            responder(exchange, 404, "{\"erro\":\"rota não encontrada\"}");
        } catch (Exception e) {
            e.printStackTrace();
            responder(exchange, 500, "{\"erro\":\"" + Json.escape(e.getMessage()) + "\"}");
        }
    }

    private void listar(HttpExchange exchange) throws Exception {
        List<Equipe> equipes = new ArrayList<>();
        String sql = "SELECT id, nome, descricao FROM equipes ORDER BY id";

        try (Connection con = Conexao.abrir();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                equipes.add(mapear(rs));
            }
        }
        responder(exchange, 200, Json.deListaEquipes(equipes));
    }

    private void buscarPorId(HttpExchange exchange, Long id) throws Exception {
        String sql = "SELECT id, nome, descricao FROM equipes WHERE id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    responder(exchange, 200, Json.deEquipe(mapear(rs)));
                } else {
                    responder(exchange, 404, "{\"erro\":\"equipe não encontrada\"}");
                }
            }
        }
    }

    private void criar(HttpExchange exchange) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        String sql = "INSERT INTO equipes (nome, descricao) VALUES (?, ?)";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql, new String[] { "id" })) {

            ps.setString(1, dados.get("nome"));
            ps.setString(2, dados.get("descricao"));
            ps.executeUpdate();

            try (ResultSet chaves = ps.getGeneratedKeys()) {
                Long novoId = chaves.next() ? chaves.getLong(1) : null;
                responder(exchange, 201, "{\"id\":" + novoId + "}");
            }
        }
    }

    private void atualizar(HttpExchange exchange, Long id) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        String sql = "UPDATE equipes SET nome = ?, descricao = ? WHERE id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dados.get("nome"));
            ps.setString(2, dados.get("descricao"));
            ps.setLong(3, id);

            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"atualizado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"equipe não encontrada\"}");
            }
        }
    }

    private void deletar(HttpExchange exchange, Long id) throws Exception {
        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement("DELETE FROM equipes WHERE id = ?")) {

            ps.setLong(1, id);
            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"deletado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"equipe não encontrada\"}");
            }
        }
    }

    private void listarMembros(HttpExchange exchange, Long equipeId) throws Exception {
        List<Usuario> usuarios = new ArrayList<>();
        String sql = "SELECT u.id, u.nome, u.cpf, u.email, u.cargo, u.login, u.perfil "
                   + "FROM usuarios u "
                   + "JOIN equipe_membros em ON em.usuario_id = u.id "
                   + "WHERE em.equipe_id = ? ORDER BY u.id";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, equipeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Usuario u = new Usuario();
                    u.setId(rs.getLong("id"));
                    u.setNome(rs.getString("nome"));
                    u.setCpf(rs.getString("cpf"));
                    u.setEmail(rs.getString("email"));
                    u.setCargo(rs.getString("cargo"));
                    u.setLogin(rs.getString("login"));
                    u.setPerfil(rs.getString("perfil"));
                    usuarios.add(u);
                }
            }
        }
        responder(exchange, 200, Json.deListaUsuarios(usuarios));
    }

    private void adicionarMembro(HttpExchange exchange, Long equipeId) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        Long usuarioId = Long.parseLong(dados.get("usuarioId"));

        String sql = "INSERT INTO equipe_membros (equipe_id, usuario_id) VALUES (?, ?)";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, equipeId);
            ps.setLong(2, usuarioId);
            ps.executeUpdate();
            responder(exchange, 201, "{\"vinculado\":true}");
        }
    }

    private void removerMembro(HttpExchange exchange, Long equipeId, Long usuarioId) throws Exception {
        String sql = "DELETE FROM equipe_membros WHERE equipe_id = ? AND usuario_id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, equipeId);
            ps.setLong(2, usuarioId);
            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"removido\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"vínculo não encontrado\"}");
            }
        }
    }

    private void listarProjetos(HttpExchange exchange, Long equipeId) throws Exception {
        List<Projeto> projetos = new ArrayList<>();
        String sql = "SELECT p.id, p.nome, p.descricao, p.data_inicio, "
                   + "p.data_termino_prevista, p.status, p.gerente_id "
                   + "FROM projetos p "
                   + "JOIN equipe_projetos ep ON ep.projeto_id = p.id "
                   + "WHERE ep.equipe_id = ? ORDER BY p.id";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, equipeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Projeto p = new Projeto();
                    p.setId(rs.getLong("id"));
                    p.setNome(rs.getString("nome"));
                    p.setDescricao(rs.getString("descricao"));
                    p.setDataInicio(rs.getDate("data_inicio"));
                    p.setDataTerminoPrevista(rs.getDate("data_termino_prevista"));
                    p.setStatus(rs.getString("status"));
                    p.setGerenteId(rs.getLong("gerente_id"));
                    projetos.add(p);
                }
            }
        }
        responder(exchange, 200, Json.deListaProjetos(projetos));
    }

    private void vincularProjeto(HttpExchange exchange, Long equipeId) throws Exception {
        Map<String, String> dados = Json.paraMapa(lerCorpo(exchange));
        Long projetoId = Long.parseLong(dados.get("projetoId"));

        String sql = "INSERT INTO equipe_projetos (equipe_id, projeto_id) VALUES (?, ?)";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, equipeId);
            ps.setLong(2, projetoId);
            ps.executeUpdate();
            responder(exchange, 201, "{\"vinculado\":true}");
        }
    }

    private void desvincularProjeto(HttpExchange exchange, Long equipeId, Long projetoId) throws Exception {
        String sql = "DELETE FROM equipe_projetos WHERE equipe_id = ? AND projeto_id = ?";

        try (Connection con = Conexao.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, equipeId);
            ps.setLong(2, projetoId);
            int linhas = ps.executeUpdate();
            if (linhas > 0) {
                responder(exchange, 200, "{\"desvinculado\":true}");
            } else {
                responder(exchange, 404, "{\"erro\":\"vínculo não encontrado\"}");
            }
        }
    }

    private Equipe mapear(ResultSet rs) throws Exception {
        Equipe e = new Equipe();
        e.setId(rs.getLong("id"));
        e.setNome(rs.getString("nome"));
        e.setDescricao(rs.getString("descricao"));
        return e;
    }

    private Long parseLong(String texto) {
        try {
            return Long.parseLong(texto);
        } catch (NumberFormatException e) {
            return null;
        }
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
