# cesbank

## PostgreSQL local

Cada integrante usa seu próprio PostgreSQL 18 e sua própria senha.
O banco e os dados de cada computador são independentes.

1. Instale o PostgreSQL com o servidor na porta `5432`. No Windows, o [instalador oficial](https://www.postgresql.org/download/windows/) também oferece o pgAdmin e o SQL Shell.
2. Abra o SQL Shell (`psql`), conecte ao banco `postgres` com o usuário administrador `postgres` e execute as linhas abaixo uma por vez. O comando `\password` solicita e confirma a senha do usuário da aplicação.

   ```text
   CREATE ROLE cesbank_app LOGIN;
   \password cesbank_app
   CREATE DATABASE cesbank OWNER cesbank_app;
   ```

3. Teste o acesso ao banco com `psql -h 127.0.0.1 -p 5432 -U cesbank_app -d cesbank -W`. No Windows, se o comando `psql` estiver fora do PATH, abra o SQL Shell pelo menu Iniciar ou use `C:\Program Files\PostgreSQL\18\bin\psql.exe`.

O perfil `local` usa `jdbc:postgresql://127.0.0.1:5432/cesbank` e o usuário
`cesbank_app` por padrão. Para outro endereço ou usuário, configure
`CESBANK_DB_URL` e `CESBANK_DB_USER`. O Hibernate atualiza o esquema local à
medida que as entidades JPA são adicionadas.

Na raiz do projeto, com **JDK 25** e **Maven**, informe a senha de `cesbank_app`
e inicie o backend no mesmo PowerShell. A variável de senha vale apenas para
essa sessão.

```powershell
$senha = Read-Host 'Senha de cesbank_app' -AsSecureString
$env:CESBANK_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $senha).Password
mvn -pl ui-backend -am install -DskipTests
mvn -pl ui-backend spring-boot:run '-Dspring-boot.run.profiles=local'
```
