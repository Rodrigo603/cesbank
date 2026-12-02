package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;

public interface IDictChavesPix {
  boolean disponivel(ChavePix chave);

  /** O provedor deduplica pelo requestId e garante unicidade global atomicamente. */
  void cadastrar(String requestId, ChavePix chave, TitularContaChavePix titular);

  /** O provedor deduplica pelo requestId; falhas técnicas usam IntegracaoChavesPixExcecao. */
  void excluir(String requestId, ChavePix chave);
  DadosChaveDict consultar(ChavePix chave);
}