package util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Equipe;
import model.Projeto;
import model.Usuario;

public class Json {

    public static String escape(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String deUsuario(Usuario u) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(u.getId()).append(",");
        sb.append("\"nome\":\"").append(escape(u.getNome())).append("\",");
        sb.append("\"cpf\":\"").append(escape(u.getCpf())).append("\",");
        sb.append("\"email\":\"").append(escape(u.getEmail())).append("\",");
        sb.append("\"cargo\":\"").append(escape(u.getCargo())).append("\",");
        sb.append("\"login\":\"").append(escape(u.getLogin())).append("\",");
        sb.append("\"perfil\":\"").append(escape(u.getPerfil())).append("\"");
        sb.append("}");
        return sb.toString();
    }

    public static String deListaUsuarios(List<Usuario> lista) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(deUsuario(lista.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String deProjeto(Projeto p) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(p.getId()).append(",");
        sb.append("\"nome\":\"").append(escape(p.getNome())).append("\",");
        sb.append("\"descricao\":\"").append(escape(p.getDescricao())).append("\",");
        sb.append("\"dataInicio\":");
        if (p.getDataInicio() == null) {
            sb.append("null");
        } else {
            sb.append("\"").append(p.getDataInicio().toString()).append("\"");
        }
        sb.append(",");
        sb.append("\"dataTerminoPrevista\":");
        if (p.getDataTerminoPrevista() == null) {
            sb.append("null");
        } else {
            sb.append("\"").append(p.getDataTerminoPrevista().toString()).append("\"");
        }
        sb.append(",");
        sb.append("\"status\":\"").append(escape(p.getStatus())).append("\",");
        sb.append("\"gerenteId\":").append(p.getGerenteId());
        sb.append("}");
        return sb.toString();
    }

    public static String deListaProjetos(List<Projeto> lista) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(deProjeto(lista.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String deEquipe(Equipe e) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(e.getId()).append(",");
        sb.append("\"nome\":\"").append(escape(e.getNome())).append("\",");
        sb.append("\"descricao\":\"").append(escape(e.getDescricao())).append("\"");
        sb.append("}");
        return sb.toString();
    }

    public static String deListaEquipes(List<Equipe> lista) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(deEquipe(lista.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static Map<String, String> paraMapa(String corpo) {
        Map<String, String> mapa = new HashMap<>();
        if (corpo == null) {
            return mapa;
        }
        String texto = corpo.trim();
        if (texto.startsWith("{")) texto = texto.substring(1);
        if (texto.endsWith("}"))   texto = texto.substring(0, texto.length() - 1);

        int i = 0;
        while (i < texto.length()) {
            while (i < texto.length() && texto.charAt(i) != '"') i++;
            if (i >= texto.length()) break;
            int chaveInicio = ++i;
            while (i < texto.length() && texto.charAt(i) != '"') i++;
            String chave = texto.substring(chaveInicio, i);
            i++;

            while (i < texto.length() && texto.charAt(i) != ':') i++;
            i++;
            while (i < texto.length() && Character.isWhitespace(texto.charAt(i))) i++;

            String valor;
            if (i < texto.length() && texto.charAt(i) == '"') {
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < texto.length() && texto.charAt(i) != '"') {
                    if (texto.charAt(i) == '\\' && i + 1 < texto.length()) {
                        sb.append(texto.charAt(i + 1));
                        i += 2;
                    } else {
                        sb.append(texto.charAt(i));
                        i++;
                    }
                }
                valor = sb.toString();
                i++;
            } else {
                int valorInicio = i;
                while (i < texto.length() && texto.charAt(i) != ',' && texto.charAt(i) != '}') i++;
                valor = texto.substring(valorInicio, i).trim();
            }
            mapa.put(chave, valor);
            while (i < texto.length() && texto.charAt(i) != ',') i++;
            i++;
        }
        return mapa;
    }
}
