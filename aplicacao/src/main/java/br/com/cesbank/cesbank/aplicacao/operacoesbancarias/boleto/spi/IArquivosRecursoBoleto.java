package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi;

import java.util.UUID;

public interface IArquivosRecursoBoleto {
    int LIMITE_BYTES_POR_ANEXO = 1024 * 1024;

    record Arquivo(String nome, byte[] conteudo) {}

    UUID incluir(Arquivo arquivo);

    Arquivo buscar(UUID identificador);
}
