package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi;

import java.util.UUID;

public interface IArquivosRecursoBoleto {
    record Arquivo(String nome, byte[] conteudo) {}

    UUID incluir(Arquivo arquivo);

    Arquivo buscar(UUID identificador);
}
