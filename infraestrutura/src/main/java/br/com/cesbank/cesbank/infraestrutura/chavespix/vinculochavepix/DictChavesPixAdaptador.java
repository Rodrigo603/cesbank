package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IDictChavesPix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Provedor local do DICT baseado nos vínculos persistidos. */
@Component
public final class DictChavesPixAdaptador implements IDictChavesPix {
  private final IVinculoChavePixRepositorioJpa vinculos;
  private final IContaBancariaRepositorio contas;

  public DictChavesPixAdaptador(
      IVinculoChavePixRepositorioJpa vinculos, IContaBancariaRepositorio contas) {
    this.vinculos = Objects.requireNonNull(vinculos);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public boolean disponivel(ChavePix chave) {
    var identidade = Objects.requireNonNull(chave).identidadeCanonica();
    return !vinculos.existsByIdentidadeVigente(identidade);
  }

  @Override
  public void cadastrar(String requestId, ChavePix chave, TitularContaChavePix titular) {
    Objects.requireNonNull(requestId);
    Objects.requireNonNull(chave);
    Objects.requireNonNull(titular);
    var identidade = chave.identidadeCanonica();
    vinculos.findByIdentidadeVigente(identidade).ifPresent(vinculo -> {
      if (!SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO.name().equals(vinculo.getSituacao())
          || !titular.cliente().equals(vinculo.getCliente())
          || !titular.conta().equals(vinculo.getConta())) {
        throw new ChaveJaExisteExcecao();
      }
    });
    // A transação do serviço grava a chave ativa no próprio repositório consultado pelo DICT.
  }

  @Override
  public void excluir(String requestId, ChavePix chave) {
    Objects.requireNonNull(chave);
    // O serviço exclui o vínculo na mesma transação.
  }

  @Override
  public DadosChaveDict consultar(ChavePix chave) {
    var identidade = Objects.requireNonNull(chave).identidadeCanonica();
    var vinculo = vinculos.findByIdentidadeVigente(identidade)
        .filter(registro -> SituacaoVinculoChavePix.ATIVA.name().equals(registro.getSituacao()))
        .orElseThrow();
    var conta = contas.buscarPorIdentificador(new ContaBancariaIdentificador(vinculo.getConta()));
    return new DadosChaveDict(
        conta.getTitular().nome(),
        conta.getTitular().documento(),
        "CESBANK",
        conta.getTipoConta().name(),
        vinculo.getConta());
  }
}
