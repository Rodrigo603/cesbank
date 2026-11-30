package br.com.cesbank.cesbank.dominio.favoritos.favorito.spi;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.ResultadoUsoFavorito;

/**
 * Consulta confiável ao resultado mais recente do uso informado. Não aceita resultado do navegador.
 * O módulo de transferências chama registrarResultadoUso após persistir seu resultado, na mesma
 * transação local, ou em nova transação após a confirmação da operação.
 */
public interface IResultadoUsoFavoritoConsulta {
  ResultadoUsoFavorito ultimoResultado(String transacao);
}
