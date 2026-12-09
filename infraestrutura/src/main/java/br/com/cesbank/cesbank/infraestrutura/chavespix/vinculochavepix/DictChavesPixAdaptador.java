package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IDictChavesPix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

/** Provedor local do DICT, persistido junto aos vínculos e com suporte à operação em andamento. */
@Component
public final class DictChavesPixAdaptador implements IDictChavesPix {
  private final IVinculoChavePixRepositorioJpa vinculos;
  private final IContaBancariaRepositorio contas;
  private final ConcurrentMap<String, DadosChaveDict> registrosEmProcessamento = new ConcurrentHashMap<>();

  public DictChavesPixAdaptador(
      IVinculoChavePixRepositorioJpa vinculos, IContaBancariaRepositorio contas) {
    this.vinculos = Objects.requireNonNull(vinculos);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public boolean disponivel(ChavePix chave) {
    var identidade = Objects.requireNonNull(chave).identidadeCanonica();
    return !registrosEmProcessamento.containsKey(identidade)
        && !vinculos.existsByIdentidadeVigente(identidade);
  }

  @Override
  public void cadastrar(String requestId, ChavePix chave, TitularContaChavePix titular) {
    Objects.requireNonNull(requestId);
    Objects.requireNonNull(chave);
    Objects.requireNonNull(titular);
    var identidade = chave.identidadeCanonica();
    if (!disponivel(chave)) throw new ChaveJaExisteExcecao();
    registrosEmProcessamento.putIfAbsent(
        identidade,
        new DadosChaveDict(
            titular.nome(),
            titular.documento(),
            "CESBANK",
            titular.tipoPessoa() == TipoPessoa.PF ? "CONTA_CORRENTE" : "CONTA_PJ",
            titular.conta()));
  }

  @Override
  public void excluir(String requestId, ChavePix chave) {
    registrosEmProcessamento.remove(Objects.requireNonNull(chave).identidadeCanonica());
  }

  @Override
  public DadosChaveDict consultar(ChavePix chave) {
    var identidade = Objects.requireNonNull(chave).identidadeCanonica();
    var pendente = registrosEmProcessamento.get(identidade);
    if (pendente != null) return pendente;
    var vinculo = vinculos.findByIdentidadeVigente(identidade).orElseThrow();
    var conta = contas.buscarPorIdentificador(new ContaBancariaIdentificador(vinculo.getConta()));
    return new DadosChaveDict(
        conta.getTitular().nome(),
        conta.getTitular().documento(),
        "CESBANK",
        conta.getTipoConta().name(),
        vinculo.getConta());
  }
}
