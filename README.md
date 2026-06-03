# Projeto A3 — API REST CRUD de Usuários

Trabalho da disciplina **Programação de Soluções Computacionais** (Anhembi Morumbi, 2026-1).

API REST em Java puro (sem frameworks), usando `com.sun.net.httpserver.HttpServer` da JDK e Oracle Database via JDBC.

---

## Pré-requisitos

- **JDK 11+**
- **Docker** (para subir o Oracle Database)
- A JAR do driver Oracle já está em `lib/ojdbc11.jar`

---

## 1. Subindo o banco Oracle via Docker

O projeto se conecta em `localhost:1521`, no service `FREEPDB1`, usando o usuário `system` com a senha `SuaSenha123`. Essas credenciais estão fixadas em `src/db/Conexao.java`:

```java
private static final String URL = "jdbc:oracle:thin:@localhost:1521/FREEPDB1";
private static final String USUARIO = "system";
private static final String SENHA = "SuaSenha123";
```

Para que a aplicação rode, suba um container Oracle Free com **exatamente** essas credenciais:

```bash
docker run -d \
  --name oracle-db \
  -p 1521:1521 \
  -e ORACLE_PWD=SuaSenha123 \
  container-registry.oracle.com/database/free:latest
```

> A primeira inicialização demora alguns minutos (o container precisa criar o banco). Acompanhe com:
>
> ```bash
> docker logs -f oracle-db
> ```
>
> O banco está pronto quando aparecer a mensagem **`DATABASE IS READY TO USE!`**.

Para verificar se o container está saudável:

```bash
docker ps --filter "name=oracle-db"
```

Deve aparecer `Up X minutes (healthy)` no status.

### Parar e religar o container

```bash
docker stop oracle-db     # para
docker start oracle-db    # religa (mantém os dados)
docker rm -f oracle-db    # remove (perde os dados)
```

---

## 2. Criando a tabela `usuarios`

Com o container já saudável, execute o DDL que está em `sql/create_usuarios.sql`:

```bash
docker exec -i oracle-db sqlplus system/SuaSenha123@FREEPDB1 < sql/create_usuarios.sql
```

Para conferir se a tabela foi criada:

```bash
docker exec -it oracle-db sqlplus system/SuaSenha123@FREEPDB1
SQL> DESC usuarios;
SQL> EXIT;
```

---

## 3. Compilando e rodando a aplicação

A partir da raiz do projeto:

```bash
# Compila para a pasta bin/
javac -cp "lib/ojdbc11.jar" -d bin $(find src -name '*.java')

# Roda a aplicação (sobe o servidor na porta 8080)
java -cp "bin:lib/ojdbc11.jar" App
```

A API ficará disponível em `http://localhost:8080`.

> No Eclipse, basta rodar `App.java` como Java Application — o `.classpath` já referencia `lib/ojdbc11.jar`.

---

## 4. Endpoints

| Método | Rota              | Descrição                  |
|--------|-------------------|----------------------------|
| GET    | `/usuarios`       | Lista todos os usuários    |
| GET    | `/usuarios/{id}`  | Busca um usuário por id    |
| POST   | `/usuarios`       | Cria um novo usuário       |
| PUT    | `/usuarios/{id}`  | Atualiza um usuário        |
| DELETE | `/usuarios/{id}`  | Remove um usuário          |

Exemplo de payload para `POST /usuarios`:

```json
{
  "nome": "Leonardo",
  "cpf": "123.456.789-00",
  "email": "leonardo@exemplo.com",
  "cargo": "Estudante",
  "login": "leonardo",
  "senha": "minhasenha"
}
```

A documentação completa em OpenAPI está em `docs/openapi.json` e pode ser visualizada abrindo `docs/swagger-ui.html` no navegador.

---

## Estrutura do projeto

```
A3/
├── lib/                       # ojdbc11.jar (driver JDBC)
├── sql/
│   └── create_usuarios.sql    # DDL da tabela
├── src/
│   ├── App.java               # bootstrap do HttpServer (porta 8080)
│   ├── controller/            # handlers HTTP + SQL via JDBC
│   ├── model/                 # POJO Usuario
│   ├── db/Conexao.java        # configuração da conexão JDBC
│   └── util/Json.java         # serializador JSON manual
├── docs/                      # OpenAPI + Swagger UI
└── README.md
```
