package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;

public interface IAcessoCadastro {
  void criar(ClienteIdentificador cliente, String login, String senha);
}
