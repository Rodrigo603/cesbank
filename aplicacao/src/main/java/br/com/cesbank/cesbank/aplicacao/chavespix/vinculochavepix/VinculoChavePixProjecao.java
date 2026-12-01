package br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record VinculoChavePixProjecao(
    String identificador,
    TipoChavePix tipo,
    String valor,
    SituacaoVinculoChavePix situacao,
    Instant criadoEm,
    Optional<Instant> ativadoEm,
    Optional<Instant> excluidoEm,
    MotivoOperacaoChavePix motivoCadastro,
    Optional<MotivoOperacaoChavePix> motivoExclusao)
    implements IProjecao<VinculoChavePix> {
  public VinculoChavePixProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(criadoEm);
    Objects.requireNonNull(ativadoEm);
    Objects.requireNonNull(excluidoEm);
    Objects.requireNonNull(motivoCadastro);
    Objects.requireNonNull(motivoExclusao);
  }

  public VinculoChavePixProjecao(
      Long id,
      String tipo,
      String valor,
      String situacao,
      Instant criadoEm,
      @Nullable Instant ativadoEm,
      @Nullable Instant excluidoEm,
      String motivoCadastro,
      @Nullable String motivoExclusao) {
    this(
        Objects.requireNonNull(id).toString(),
        TipoChavePix.valueOf(tipo),
        valor,
        SituacaoVinculoChavePix.valueOf(situacao),
        criadoEm,
        Optional.ofNullable(ativadoEm),
        Optional.ofNullable(excluidoEm),
        MotivoOperacaoChavePix.valueOf(motivoCadastro),
        Optional.ofNullable(motivoExclusao).map(MotivoOperacaoChavePix::valueOf));
  }

  public String valorExibicao() {
    if (tipo != TipoChavePix.CPF && tipo != TipoChavePix.CNPJ) return valor;
    int visiveis = Math.min(2, valor.length());
    return "*".repeat(valor.length() - visiveis) + valor.substring(valor.length() - visiveis);
  }
}