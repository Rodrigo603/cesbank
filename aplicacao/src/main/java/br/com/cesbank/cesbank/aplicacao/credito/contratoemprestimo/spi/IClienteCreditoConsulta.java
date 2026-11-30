package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi;

/**
 * Associação usuário/cliente mantida pelo responsável por identidade; nunca confiar no ID enviado
 * pelo navegador.
 */
public interface IClienteCreditoConsulta {
  String clienteAutenticado();
}
