package br.com.cesbank.cesbank.dominio.favoritos.favorito.spi;

/**
 * Adaptador da sessão autenticada para o identificador do cliente, nunca recebido do formulário.
 */
public interface IClienteFavoritoConsulta {
  String clienteAutenticado();
}
