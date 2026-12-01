package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.ISolicitacaoEmissaoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado.IArquivoGeradoRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.data.domain.PageRequest;

public final class SolicitacaoEmissaoRepositorio
    extends AgregadoRepositorioAbstrato<
        SolicitacaoEmissaoIdentificador, SolicitacaoEmissao, Long, SolicitacaoEmissaoJpa>
    implements ISolicitacaoEmissaoRepositorio {
  private final ISolicitacaoEmissaoRepositorioJpa jpa;
  private final IArquivoGeradoRepositorioJpa arquivos;
  private final EntityManager em;

  public SolicitacaoEmissaoRepositorio(
      ISolicitacaoEmissaoRepositorioJpa jpa,
      IArquivoGeradoRepositorioJpa arquivos,
      EntityManager em) {
    super(jpa, SolicitacaoEmissaoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.arquivos = Objects.requireNonNull(arquivos);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected SolicitacaoEmissaoJpa paraJpa(SolicitacaoEmissao s) {
    Objects.requireNonNull(s);
    var j =
        SolicitacaoEmissaoJpa.de(
            s,
            s.getArquivo()
                .map(a -> arquivos.getReferenceById(Long.valueOf(a.toString())))
                .orElse(null));
    s.getIdentificador()
        .ifPresent(
            id ->
                j.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return j;
  }

  @Override
  protected SolicitacaoEmissao paraAgregado(SolicitacaoEmissaoJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(SolicitacaoEmissaoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException e) {
      throw new AgregadoInexistenteExcecao("Solicitação inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(SolicitacaoEmissaoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao e) {
      return false;
    }
  }

  @Override
  public void bloquear(SolicitacaoEmissaoIdentificador id) {
    em.refresh(
        jpa.findById(paraIdentificadorJpa(id)).orElseThrow(), LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public List<SolicitacaoEmissaoIdentificador> vencidas(Instant instante, int limite) {
    Objects.requireNonNull(instante);
    Validate.isTrue(limite > 0 && limite <= 100, "Lote entre 1 e 100");
    return jpa.vencidas(instante, PageRequest.of(0, limite)).stream()
        .map(i -> new SolicitacaoEmissaoIdentificador(i.toString()))
        .toList();
  }
}
